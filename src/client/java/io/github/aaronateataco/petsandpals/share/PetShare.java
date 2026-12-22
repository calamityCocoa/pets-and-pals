package io.github.aaronateataco.petsandpals.share;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.Utils;
import io.github.aaronateataco.petsandpals.api.EntityPets;
import io.github.aaronateataco.petsandpals.api.PetSpecies;
import io.github.aaronateataco.petsandpals.api.PetsAndPalsApi;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import io.github.aaronateataco.petsandpals.petpack.PackPetDef;
import io.github.aaronateataco.petsandpals.petpack.PetPackParser;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * "Share my pet" (off by default): players on the same server who both turned it on see each
 * other's pets. Only data goes through the relay: which species, its name, and for pet-pack
 * pets the {@code .pet} file, which arrives as untrusted bytes and is opened with the same
 * data-only reader as the {@code pets} folder. The relay checks sign-ins with Mojang and only
 * ever learns a hash of the server address.
 *
 * @since 0.55.0
 */
public final class PetShare {
    private PetShare() {}

    /** The public relay. A different one can be set as {@code relayUrl} in the config. */
    public static final String DEFAULT_RELAY = "https://pets-and-pals-relay.zeraoralegendary.workers.dev";
    static final int MAX_PACK_BYTES = 1024 * 1024;
    static final int MAX_DOWNLOADS = 32;
    static final int MAX_MESSAGE_CHARS = 8192;

    /** What another player has out, as the relay last told us. */
    static final class Remote {
        final String species, name, pack, skin;
        final Outfit outfit;

        Remote(String species, String name, String pack, String skin, Outfit outfit) {
            this.species = species;
            this.name = name;
            this.pack = pack;
            this.skin = skin;
            this.outfit = outfit;
        }

        boolean sameAs(Remote other) {
            return other != null && this.species.equals(other.species) && java.util.Objects.equals(this.pack, other.pack)
                    && java.util.Objects.equals(this.skin, other.skin)
                    && this.outfit.equals(other.outfit);
        }
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final Map<UUID, Remote> REMOTES = new ConcurrentHashMap<>();
    /** Client thread only: friends' pets we spawned, and what they were spawned as. */
    private static final Map<UUID, AbstractPet> SPAWNED = new HashMap<>();
    private static final Map<UUID, Remote> SPAWNED_AS = new HashMap<>();
    private static final Set<String> DOWNLOADED = ConcurrentHashMap.newKeySet();
    /** Hash to the earliest time a failed download may be tried again. */
    private static final Map<String, Long> RETRY_AFTER = new ConcurrentHashMap<>();
    private static final Set<String> UPLOADED = new HashSet<>();
    private static volatile WebSocket socket;
    private static volatile boolean connecting;
    private static volatile String room;
    private static volatile UUID self;
    private static long nextAttempt;
    private static long backoff = 30_000L;
    private static String lastSent;
    private static Map<String, Field> builtInFields;

    public static boolean enabled() {
        return Boolean.TRUE.equals(CONFIG.sharePet) && !relay().isEmpty();
    }

    static String relay() {
        String url = CONFIG.relayUrl != null && !CONFIG.relayUrl.isBlank() ? CONFIG.relayUrl.trim() : DEFAULT_RELAY;
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return url.startsWith("https://") ? url : "";
    }

    /** Called every client tick. Does its work once a second. */
    public static void tick(Minecraft minecraft, int tick) {
        end();
        SKINS.keySet().removeIf(Entity::isRemoved);
        if (tick % 20 != 0) return;
        boolean wanted = enabled() && minecraft.level != null && minecraft.player != null && minecraft.getCurrentServer() != null;
        String wantedRoom = wanted ? roomFor(minecraft.getCurrentServer().ip) : null;
        if (!wanted || !wantedRoom.equals(room)) {
            if (socket != null || room != null) disconnect();
        }
        if (wanted && socket == null && !connecting && System.currentTimeMillis() >= nextAttempt) connect(minecraft, wantedRoom);
        if (socket != null) sendPet();
        syncFriendPets(minecraft);
    }

    /** Leaves the room and removes every friend's pet. */
    public static void disconnect() {
        WebSocket current = socket;
        socket = null;
        room = null;
        lastSent = null;
        REMOTES.clear();
        if (current != null) {
            try {
                current.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
            } catch (RuntimeException ignored) {
                // already closed
            }
        }
        for (AbstractPet pet : SPAWNED.values()) pet.discard();
        SPAWNED.clear();
        SPAWNED_AS.clear();
    }

    static String roomFor(String address) {
        return sha256(address.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
    }

    private static void connect(Minecraft minecraft, String wantedRoom) {
        connecting = true;
        String name = minecraft.getUser().getName();
        UUID profile = minecraft.getUser().getProfileId();
        String token = minecraft.getUser().getAccessToken();
        String base = relay();
        Thread thread = new Thread(() -> {
            try {
                byte[] random = new byte[16];
                new SecureRandom().nextBytes(random);
                String serverId = hex(random);
                // the same sign-in step an online-mode server asks for; the relay checks it with Mojang
                minecraft.services().sessionService().joinServer(profile, token, serverId);
                URI uri = URI.create(base.replaceFirst("^https://", "wss://") + "/room/" + wantedRoom
                        + "?user=" + URLEncoder.encode(name, StandardCharsets.UTF_8) + "&sid=" + serverId);
                WebSocket opened = HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10))
                        .buildAsync(uri, new Listener()).join();
                self = profile;
                room = wantedRoom;
                socket = opened;
                backoff = 30_000L;
            } catch (Exception e) {
                PetsInitializer.LOGGER.info("[Pet sharing] Couldn't reach the relay ({}); trying again in {}s",
                        e.getClass().getSimpleName(), backoff / 1000);
                nextAttempt = System.currentTimeMillis() + backoff;
                backoff = Math.min(backoff * 2, 600_000L);
            } finally {
                connecting = false;
            }
        }, "Pets&Pals sharing");
        thread.setDaemon(true);
        thread.start();
    }

    private static AbstractPet ownPet() {
        for (Entity entity : Central.summonedEntity) {
            if (entity instanceof AbstractPet pet && !entity.isRemoved()) return pet;
        }
        return null;
    }

    /** Tells the room which pet is out, when that changes (and uploads a small pack once). */
    private static void sendPet() {
        WebSocket current = socket;
        AbstractPet pet = Boolean.TRUE.equals(CONFIG.petOn) ? ownPet() : null;
        String species = pet != null ? CONFIG.activePet : null;
        String name = pet != null && pet.getCustomName() != null ? pet.getCustomName().getString() : "";
        String pack = null;
        if (species != null && species.startsWith("petpack:")) {
            PackPetDef def = PetPacks.get(species);
            pack = def != null ? uploadPack(current, def.file) : null;
            if (pack == null) species = null; // too big to share (a whole mod jar), so friends see nothing
        }
        JsonObject message = new JsonObject();
        message.addProperty("t", "pet");
        if (species != null) {
            JsonObject petJson = new JsonObject();
            petJson.addProperty("species", species);
            petJson.addProperty("name", name);
            String skin = ownSkin(species);
            if (skin != null && skin.matches("[a-z0-9_-]{1,32}")) petJson.addProperty("skin", skin);
            if (pack != null) petJson.addProperty("pack", pack);
            Outfit outfit = Wardrobe.get(species);
            if (HeadFit.of(species) != null && !outfit.isEmpty()) petJson.addProperty("outfit", outfit.toString());
            message.add("pet", petJson);
        }
        String json = message.toString();
        if (json.equals(lastSent)) return;
        lastSent = json;
        current.sendText(json, true);
    }

    /** Sends a pack file to the relay once; returns its SHA-256, or null if it's too large. */
    private static String uploadPack(WebSocket current, Path file) {
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > MAX_PACK_BYTES) return null;
            byte[] bytes = Files.readAllBytes(file);
            String hash = sha256(bytes);
            if (UPLOADED.add(hash)) current.sendBinary(ByteBuffer.wrap(bytes), true);
            return hash;
        } catch (IOException e) {
            return null;
        }
    }

    /** Spawns, swaps and removes friends' pets to match what the room says. Client thread. */
    private static void syncFriendPets(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        Iterator<Map.Entry<UUID, AbstractPet>> it = SPAWNED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, AbstractPet> entry = it.next();
            UUID uuid = entry.getKey();
            Player owner = level != null ? level.getPlayerByUUID(uuid) : null;
            Remote wanted = REMOTES.get(uuid);
            if (owner == null || owner.isRemoved() || entry.getValue().isRemoved() || entry.getValue().level() != level
                    || wanted == null || !wanted.sameAs(SPAWNED_AS.get(uuid))) {
                entry.getValue().discard();
                SPAWNED_AS.remove(uuid);
                it.remove();
            }
        }
        if (level == null) return;
        for (Map.Entry<UUID, Remote> entry : REMOTES.entrySet()) {
            UUID uuid = entry.getKey();
            if (SPAWNED.containsKey(uuid) || uuid.equals(self)) continue;
            Player owner = level.getPlayerByUUID(uuid);
            if (owner == null || owner == minecraft.player) continue;
            AbstractPet pet = build(level, entry.getValue());
            if (pet == null) continue;
            if (!entry.getValue().name.isEmpty()) pet.setCustomName(Component.literal(entry.getValue().name));
            pet.setPos(owner.getX(), owner.getY(), owner.getZ());
            Utils.spawnClientEntity(level, pet);
            pet.tame(owner);
            SPAWNED.put(uuid, pet);
            SPAWNED_AS.put(uuid, entry.getValue());
            Wardrobe.markFriend(pet, entry.getValue().outfit);
            if (entry.getValue().skin != null) {
                markFriendSkin(pet, entry.getValue().species, entry.getValue().skin);
            }
        }
    }

    /** A new pet for what a friend has out, or null if this game can't show it (yet). */
    private static AbstractPet build(ClientLevel level, Remote remote) {
        try {
            if (remote.pack != null) {
                PackPetDef def = sharedPack(remote);
                if (def == null) return null;
                return MimicPet.createPack(PetsInitializer.MIMIC_PET, level, def.id, def.hitboxWidth(), def.hitboxHeight());
            }
            if (remote.species.startsWith("petpack:")) return null;
            PetSpecies species = PetsAndPalsApi.getSpecies(remote.species);
            if (species != null) return species.create(level);
            if (remote.species.contains(":")) {
                EntityType<?> type = EntityPets.lookup(remote.species);
                return type != null ? MimicPet.create(PetsInitializer.MIMIC_PET, level, type) : null;
            }
            return builtIn(level, remote.species);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** A fresh built-in pet (fox, cat, ...), made like the ones Central keeps for each species. */
    private static AbstractPet builtIn(ClientLevel level, String species) {
        if (builtInFields == null) {
            Map<String, Field> fields = new HashMap<>();
            for (Field field : Central.class.getFields()) {
                if (AbstractPet.class.isAssignableFrom(field.getType())) {
                    fields.put(field.getName().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT), field);
                }
            }
            builtInFields = fields;
        }
        Field field = builtInFields.get(species);
        if (field == null) return null;
        try {
            AbstractPet template = (AbstractPet) field.get(null);
            if (template == null) return null;
            for (Constructor<?> constructor : template.getClass().getConstructors()) {
                Class<?>[] params = constructor.getParameterTypes();
                if (params.length == 2 && params[0] == EntityType.class && params[1].isAssignableFrom(ClientLevel.class)) {
                    return (AbstractPet) constructor.newInstance(template.getType(), level);
                }
            }
        } catch (ReflectiveOperationException e) {
            return null;
        }
        return null;
    }

    /** The friend's pack pet, loaded from pets/shared once its file is here; starts the download otherwise. */
    private static PackPetDef sharedPack(Remote remote) {
        String hash = remote.pack;
        String fileName = "shared-" + hash.substring(0, 16) + ".pet";
        String petPart = remote.species.substring(remote.species.indexOf('/') + 1);
        String id = "petpack:" + PetPackParser.slug("shared-" + hash.substring(0, 16)) + "/" + petPart;
        PackPetDef known = PetPacks.get(id);
        if (known != null) return known;
        Path file = PetPacks.folder().resolve("shared").resolve(fileName);
        if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            PetPacks.loadShared(file);
            return PetPacks.get(id);
        }
        if (System.currentTimeMillis() < RETRY_AFTER.getOrDefault(hash, 0L)) return null;
        if (DOWNLOADED.size() < MAX_DOWNLOADS && DOWNLOADED.add(hash)) download(hash, file);
        return null;
    }

    private static void download(String hash, Path file) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(relay() + "/blob/" + hash))
                .timeout(Duration.ofSeconds(30)).GET().build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream()).whenComplete((response, error) -> {
            if (error != null || response.statusCode() != 200) {
                // network trouble or the relay's daily free limit: try again in two minutes
                RETRY_AFTER.put(hash, System.currentTimeMillis() + 120_000L);
                DOWNLOADED.remove(hash);
                return;
            }
            try (InputStream in = response.body()) {
                byte[] bytes = in.readNBytes(MAX_PACK_BYTES + 1);
                // only keep exactly the file the friend shared: right size, right hash
                if (bytes.length > MAX_PACK_BYTES || !hash.equals(sha256(bytes))) return; // wrong file: never retried
                Files.createDirectories(file.getParent());
                Path partial = file.resolveSibling(file.getFileName() + ".part");
                Files.write(partial, bytes);
                Files.move(partial, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                RETRY_AFTER.put(hash, System.currentTimeMillis() + 120_000L);
                DOWNLOADED.remove(hash);
                PetsInitializer.LOGGER.info("[Pet sharing] Couldn't save a shared pet ({})", e.getClass().getSimpleName());
            }
        });
    }

    /** Reads the relay's messages. Runs on the HTTP client's threads. */
    private static final class Listener implements WebSocket.Listener {
        private final StringBuilder text = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            if (this.text.length() + data.length() <= MAX_MESSAGE_CHARS) this.text.append(data);
            else this.text.setLength(MAX_MESSAGE_CHARS + 1);
            if (last) {
                if (this.text.length() <= MAX_MESSAGE_CHARS) handle(this.text.toString());
                this.text.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            webSocket.request(1); // the relay never sends binary
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            closed(webSocket);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            closed(webSocket);
        }

        private static void closed(WebSocket webSocket) {
            if (socket == webSocket) {
                socket = null;
                lastSent = null;
                REMOTES.clear();
                nextAttempt = System.currentTimeMillis() + backoff;
            }
        }
    }

    // --- friends' skins -------------------------------------------------------------------
    // Built-in renderers read the skin from this player's own config (CONFIG.foxSkin, ...).
    // While a friend's pet is turned into a render state, and again while that state is drawn,
    // the config field briefly holds the friend's choice instead. Client thread only.

    /**
     * Friend's pet -> {config field name or null, skin, "true"/"false" for its own age or null}. By identity: Entity's equals and
     * hashCode follow its id, which changes when the pet is added to the level. Removed pets
     * are dropped every tick.
     */
    private static final Map<Entity, String[]> SKINS = new java.util.IdentityHashMap<>();
    /** Render state -> the same, for the draw step. */
    private static final Map<Object, String[]> STATE_SKINS = new java.util.WeakHashMap<>();
    /** {field, the player's own value} while a swap is in effect, else null. */
    private static Object[] swapped;
    /** The player's own baby setting while a preview's is in effect, else null. */
    private static Boolean swappedBaby;

    /** Marks {@code pet} as a friend's {@code species} wearing {@code skin} (used by the game test). */
    public static void markFriendSkin(Entity pet, String species, String skin) {
        SKINS.put(pet, new String[]{skinField(species), skin, null});
    }

    /** Marks a locker preview: a pet that isn't in the world, with a skin and age of its own. */
    public static void markPreview(Entity pet, String species, String skin, boolean baby) {
        SKINS.put(pet, new String[]{skin == null ? null : skinField(species), skin, String.valueOf(baby)});
    }

    /** Whether to draw this state as a baby, for models that are posed after {@link #end}. */
    public static boolean isBaby(Object state) {
        String[] look = STATE_SKINS.get(state);
        return look != null && look[2] != null ? Boolean.parseBoolean(look[2]) : CONFIG.isBaby;
    }

    /** The skin a friend picked for this pet, or null (also for your own pet). */
    public static String skinOf(Entity entity) {
        String[] skin = SKINS.get(entity);
        return skin == null ? null : skin[1];
    }

    /** Called before a renderer reads an entity (EntityRenderer.createRenderState). */
    public static void beginEntity(Entity entity) {
        begin(SKINS.get(entity));
    }

    /** Remembers which state belongs to a friend's pet, so {@link #beginState} can find it. */
    public static void rememberState(Entity entity, Object state) {
        String[] skin = SKINS.get(entity);
        if (skin != null) STATE_SKINS.put(state, skin);
    }

    /** Called before a friend's pet state is drawn. */
    public static void beginState(Object state) {
        begin(STATE_SKINS.get(state));
    }

    private static void begin(String[] skin) {
        end(); // a renderer that threw last time never reached its end call
        if (skin == null) return;
        if (skin[2] != null) {
            swappedBaby = CONFIG.isBaby;
            CONFIG.isBaby = Boolean.parseBoolean(skin[2]);
        }
        if (skin[0] == null) return;
        try {
            Field field = io.github.aaronateataco.petsandpals.PetsConfig.class.getField(skin[0]);
            swapped = new Object[]{field, field.get(CONFIG)};
            field.set(CONFIG, skin[1]);
        } catch (ReflectiveOperationException e) {
            swapped = null;
        }
    }

    /** Puts the player's own skin back, if a friend's is in place. */
    public static void end() {
        if (swappedBaby != null) {
            CONFIG.isBaby = swappedBaby;
            swappedBaby = null;
        }
        Object[] current = swapped;
        if (current == null) return;
        swapped = null;
        try {
            ((Field) current[0]).set(CONFIG, current[1]);
        } catch (ReflectiveOperationException ignored) {
            // can't happen: the same field was just written
        }
    }

    /** "copper_golem" -> "copperGolemSkin", if the config has such a field; null otherwise. */
    static String skinField(String species) {
        if (species == null || species.contains(":")) return null;
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (char c : species.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        String name = out + "Skin";
        try {
            Field field = io.github.aaronateataco.petsandpals.PetsConfig.class.getField(name);
            return field.getType() == String.class ? name : null;
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    /** The skin this player picked for their own pet, to send along. */
    private static String ownSkin(String species) {
        PetSpecies addon = PetsAndPalsApi.getSpecies(species);
        if (addon != null) return PetsAndPalsApi.selectedSkin(addon);
        String field = skinField(species);
        if (field == null) return null;
        try {
            Object value = io.github.aaronateataco.petsandpals.PetsConfig.class.getField(field).get(CONFIG);
            return value instanceof String text ? text.toLowerCase(Locale.ROOT) : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    static void handle(String json) {
        JsonObject message;
        try {
            JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) return;
            message = element.getAsJsonObject();
        } catch (RuntimeException e) {
            return;
        }
        String type = string(message, "t");
        UUID uuid = uuid(string(message, "uuid"));
        if ("pet".equals(type) && uuid != null) {
            JsonElement pet = message.get("pet");
            if (pet == null || !pet.isJsonObject()) {
                REMOTES.remove(uuid);
                return;
            }
            JsonObject petJson = pet.getAsJsonObject();
            String species = string(petJson, "species");
            if (species == null || !species.matches("[a-z0-9_.:/-]{1,96}") || species.contains("..")) return;
            String pack = string(petJson, "pack");
            if (pack != null && !pack.matches("[0-9a-f]{64}")) pack = null;
            String name = PetPackParser.cleanName(string(petJson, "name"), "");
            if (name.length() > 32) name = name.substring(0, 32);
            String skin = string(petJson, "skin");
            if (skin != null && !skin.matches("[a-z0-9_-]{1,32}")) skin = null;
            REMOTES.put(uuid, new Remote(species, name, pack, skin, Outfit.parse(string(petJson, "outfit"))));
        } else if ("gone".equals(type) && uuid != null) {
            REMOTES.remove(uuid);
        }
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    private static UUID uuid(String compact) {
        if (compact == null || !compact.matches("[0-9a-f]{32}")) return null;
        return UUID.fromString(compact.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
    }

    static String sha256(byte[] bytes) {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }
}
