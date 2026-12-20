package io.github.aaronateataco.petsandpals.petpack;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.api.PetSpecies;
import io.github.aaronateataco.petsandpals.api.PetsAndPalsApi;
import io.github.aaronateataco.petsandpals.compat.PalsCommands;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pet packs: pets loaded as data from {@code .minecraft/pets/}. Any {@code .pet}, {@code .jar}
 * or {@code .zip} file there is opened with {@link SafePackReader}, which only ever reads
 * models, textures and a manifest out of it. Nothing in a pack is run, so a pet from a mod
 * made for another Minecraft version works on this one.
 *
 * @since 0.53.0
 */
public final class PetPacks {
    private PetPacks() {}

    public static final String FOLDER = "pets";
    private static final Map<String, PackPetDef> PETS = new ConcurrentHashMap<>();
    private static final List<String> WARNINGS = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> PACKS = Collections.synchronizedList(new ArrayList<String>());

    public static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(FOLDER);
    }

    /** The loaded pack pet with this species id, or null. */
    public static PackPetDef get(String id) {
        return id == null ? null : PETS.get(id);
    }

    /** The pet's data and texture in the player's chosen skin, or null if it can't be drawn. Render thread. */
    public static PackPetDef.Loaded data(PackPetDef pet) {
        return pet == null ? null : pet.load();
    }

    /** The texture to draw {@code pet} with, honouring the skin picked with /petskin or the Menagerie. */
    public static net.minecraft.resources.Identifier texture(PackPetDef pet, PackPetDef.Loaded data) {
        return texture(pet, data, null);
    }

    /** As {@link #texture(PackPetDef, PackPetDef.Loaded)}, but with a friend's skin choice when it isn't null. */
    public static net.minecraft.resources.Identifier texture(PackPetDef pet, PackPetDef.Loaded data, String skinOverride) {
        String skin = skinOverride;
        if (skin == null || !pet.skins.containsKey(skin)) {
            PetSpecies species = PetsAndPalsApi.getSpecies(pet.id);
            skin = species != null ? PetsAndPalsApi.selectedSkin(species) : null;
        }
        return PackTextures.get(pet, data, skin);
    }

    /** The pack a pack pet came from, for the Menagerie's origin line. */
    public static String packName(String id) {
        PackPetDef pet = get(id);
        return pet == null ? null : pet.packName;
    }

    /** Reads every pack and registers its pets as species. Safe to call again to reload. */
    public static synchronized int loadAll() {
        Path folder = folder();
        WARNINGS.clear();
        PACKS.clear();
        try {
            Files.createDirectories(folder);
            writeReadme(folder);
        } catch (IOException e) {
            PetsInitializer.LOGGER.warn("Couldn't create the pets folder {}", folder, e);
            return 0;
        }
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path file : stream) {
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if ((name.endsWith(".pet") || name.endsWith(".jar") || name.endsWith(".zip"))
                        && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    files.add(file);
                }
            }
        } catch (IOException e) {
            PetsInitializer.LOGGER.warn("Couldn't list the pets folder {}", folder, e);
        }
        Collections.sort(files);
        if (files.size() > PackLimits.MAX_PACKS) {
            WARNINGS.add("Only the first " + PackLimits.MAX_PACKS + " packs are read");
            files = files.subList(0, PackLimits.MAX_PACKS);
        }
        int loaded = 0;
        for (Path file : files) {
            String fileName = file.getFileName().toString();
            try (SafePackReader pack = SafePackReader.open(file)) {
                List<PackPetDef> pets = PetPackParser.parse(pack, fileName, WARNINGS);
                if (pets.size() > 3 && !fileName.toLowerCase(Locale.ROOT).endsWith(".pet")) {
                    PetsInitializer.LOGGER.info("[Pet packs] {}: {} pets found", fileName, pets.size());
                }
                if (pets.isEmpty()) {
                    WARNINGS.add(fileName + ": no pets found (it needs Bedrock/GeckoLib models or a pet.json)");
                    continue;
                }
                PACKS.add(fileName + " (" + pets.size() + ")");
                for (PackPetDef pet : pets) {
                    if (register(pet)) loaded++;
                }
            } catch (IOException | RuntimeException e) {
                WARNINGS.add(fileName + ": can't be opened as a pack (" + e.getClass().getSimpleName() + ")");
            }
        }
        for (String warning : WARNINGS) PetsInitializer.LOGGER.warn("[Pet packs] {}", warning);
        PetsInitializer.LOGGER.info("[Pet packs] {} pets from {} packs", loaded, PACKS.size());
        PackTextures.clear();
        return loaded;
    }

    /**
     * Reads one pack a friend shared (from {@code pets/shared/}) so their pet can be drawn. Its
     * pets aren't added to the Menagerie: they're the friend's, not yours.
     */
    public static synchronized void loadShared(Path file) {
        List<String> warnings = new ArrayList<>();
        try (SafePackReader pack = SafePackReader.open(file)) {
            for (PackPetDef pet : PetPackParser.parse(pack, file.getFileName().toString(), warnings)) PETS.put(pet.id, pet);
        } catch (IOException | RuntimeException e) {
            PetsInitializer.LOGGER.info("[Pet packs] A shared pet can't be read ({})", e.getClass().getSimpleName());
        }
    }

    private static boolean register(PackPetDef pet) {
        PETS.put(pet.id, pet); // a reload replaces the model and texture in place
        if (PetsAndPalsApi.getSpecies(pet.id) != null) return true;
        PetSpecies.Habitat habitat = "sky".equals(pet.habitat) ? PetSpecies.Habitat.SKY
                : "sea".equals(pet.habitat) ? PetSpecies.Habitat.SEA : PetSpecies.Habitat.LAND;
        final String id = pet.id;
        try {
            PetsAndPalsApi.registerSpecies(PetSpecies.builder(id)
                    .displayName(Component.literal(pet.displayName))
                    .skins(pet.skinNames())
                    .habitat(habitat)
                    .factory(level -> {
                        PackPetDef current = PETS.get(id);
                        if (current != null && current.load() == null && current.failure() != null) {
                            PetsInitializer.LOGGER.warn("[Pet packs] {}: {}", id, current.failure());
                        }
                        float w = current != null ? current.hitboxWidth() : 0.6F;
                        float h = current != null ? current.hitboxHeight() : 0.8F;
                        return MimicPet.createPack(PetsInitializer.MIMIC_PET, level, id, w, h);
                    })
                    .build());
        } catch (RuntimeException e) {
            WARNINGS.add(pet.packName + ": " + pet.displayName + " can't be registered (" + e.getMessage() + ")");
            return false;
        }
        PetSpecies species = PetsAndPalsApi.getSpecies(id);
        if (species != null) {
            String suggestion = Central.PETS_LIST.contains(species.commandName()) ? species.id() : species.commandName();
            if (!Central.PETS_LIST.contains(suggestion)) Central.PETS_LIST.add(suggestion);
        }
        return true;
    }

    private static void writeReadme(Path folder) throws IOException {
        Path readme = folder.resolve("README.txt");
        if (Files.exists(readme)) return;
        String text = "Pets&Pals pet packs\n\n"
                + "Put .pet, .jar or .zip files here. Pets&Pals reads only models (Bedrock/GeckoLib .geo.json),\n"
                + "textures (.png) and an optional pet.json out of them. It never runs any code from these files,\n"
                + "so a pet from a mod made for another Minecraft version works on this one.\n\n"
                + "Renaming a mod's .jar to .pet is optional: both work the same.\n"
                + "Run /petpacks reload after adding a pack, or restart the game.\n";
        try (OutputStream out = Files.newOutputStream(readme)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Registers {@code /petpacks} (list) and {@code /petpacks reload}. */
    public static void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> command = ClientCommands.literal("petpacks")
                    .executes(context -> {
                        list(context.getSource());
                        return 1;
                    })
                    .then(ClientCommands.literal("reload").executes(context -> {
                        int count = loadAll();
                        Central.updateSuggestions(Minecraft.getInstance());
                        context.getSource().sendFeedback(Component.literal("\u00a7b[Pets&Pals] \u00a7aLoaded " + count
                                + " pets from " + PACKS.size() + " packs."));
                        if (!WARNINGS.isEmpty()) {
                            context.getSource().sendFeedback(Component.literal("\u00a7e" + WARNINGS.size()
                                    + " problem(s), see /petpacks"));
                        }
                        return 1;
                    }));
            //? if >=1.21.2 {
            command.then(ClientCommands.literal("bake").then(ClientCommands.argument("mob", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                    .suggests((context, builder) -> io.github.aaronateataco.petsandpals.ClientCompat.suggest(
                            io.github.aaronateataco.petsandpals.api.EntityPets.candidateIds(), builder))
                    .executes(context -> {
                        bake(context.getSource(), io.github.aaronateataco.petsandpals.PetIds.normalizeEntityId(
                                com.mojang.brigadier.arguments.StringArgumentType.getString(context, "mob")));
                        return 1;
                    })));
            //?}
            PalsCommands.register(dispatcher, "packs", command);
        });
    }

    //? if >=1.21.2 {
    /** {@code /petpacks bake <mob>}: saves the mob as a data-only pet pack and loads it. */
    private static void bake(FabricClientCommandSource source, String mobId) {
        source.sendFeedback(Component.literal("\u00a7b[Pets&Pals] \u00a7f" + bakeAndLoad(mobId)));
    }

    /** Bakes {@code mobId} into {@code pets/}, reloads the packs and returns a message for the player. */
    public static String bakeAndLoad(String mobId) {
        net.minecraft.world.entity.EntityType<?> type = io.github.aaronateataco.petsandpals.api.EntityPets.lookup(mobId);
        if (type == null) return "\u00a7cThat isn't a mob that can be baked (\"" + PetPackParser.cleanName(mobId, "?") + "\").";
        io.github.aaronateataco.petsandpals.rendering.MobBaker.Result result = io.github.aaronateataco.petsandpals.rendering.MobBaker.bake(type, mobId);
        if (result.error != null) return "\u00a7cCouldn't bake it: " + result.error + ".";
        loadAll();
        Central.updateSuggestions(Minecraft.getInstance());
        String id = bakedId(result.file);
        return "\u00a7aBaked into " + result.file.getFileName() + (id != null ? ". It's in the Menagerie as \u00a7e" + id
                + "\u00a7a, and the file works on every version, no mod needed." : ".");
    }
    //?}

    /** The species id of the first pet loaded from {@code file}, or null. */
    public static String bakedId(Path file) {
        for (PackPetDef pet : PETS.values()) {
            if (pet.file.equals(file)) return pet.id;
        }
        return null;
    }

    private static void list(FabricClientCommandSource source) {
        source.sendFeedback(Component.literal("\u00a7b[Pets&Pals] \u00a7fPet packs folder: \u00a77" + folder()));
        synchronized (PACKS) {
            if (PACKS.isEmpty()) source.sendFeedback(Component.literal("\u00a77No packs loaded."));
            for (String pack : PACKS) source.sendFeedback(Component.literal("\u00a7a- " + pack));
        }
        List<String> problems = new ArrayList<>();
        synchronized (WARNINGS) {
            problems.addAll(WARNINGS);
        }
        for (PackPetDef pet : PETS.values()) {
            if (pet.failure() != null) problems.add(pet.packName + ": " + pet.displayName + ": " + pet.failure());
        }
        for (int i = 0; i < Math.min(8, problems.size()); i++) {
            source.sendFeedback(Component.literal("\u00a7e! " + PetPackParser.cleanName(problems.get(i), "?")));
        }
    }
}
