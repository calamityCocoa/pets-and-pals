package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.mob.PetHabit;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import io.github.aaronateataco.petsandpals.rendering.BodyPose;
import io.github.aaronateataco.petsandpals.rendering.PackPetRenderer;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import io.github.aaronateataco.petsandpals.rendering.SitBlend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AxolotlRenderState;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.entity.state.FoxRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PandaRenderState;
import net.minecraft.client.renderer.entity.state.RabbitRenderState;
import net.minecraft.client.renderer.entity.state.ParrotRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Your pet in <a href="https://modrinth.com/mod/dreams-menu">Dreams Menu</a>'s title screen,
 * next to your player.
 *
 * <p>One scene has a wolf and a fox of its own. If your pet is one of those, that animal gets your
 * pet's looks (see {@link TitleStandIn}). Any other pet takes the wolf's place there: Dreams Menu
 * still decides what it does, from strolls to being petted or hit by a snowball, and the fox is
 * left out.
 *
 * <p>There is no world on a title screen, so there is no pet entity either: the pet's own
 * renderer is given a render state filled in here, and what it submits is written straight into
 * the buffers Dreams Menu draws its animals with. That way it gets the scene's light and shadows.
 *
 * <p>Nothing of Dreams Menu is included or needed to build; its fields are looked up by name. If
 * a future version changes them, the pet stays away and says so once in the log.
 */
public final class TitlePet {

    private TitlePet() {}

    /** Pets that float: on a floor they would look stranded. */
    private static final Set<String> FLOATERS = Set.of("allay", "bat", "bee", "blaze", "cod", "dolphin", "elderguardian",
            "ghast", "guardian", "happyghast", "nautilus", "phantom", "pufferfish", "salmon", "squid", "tadpole",
            "tropicalfish", "vex", "wither");

    /** The scene layout the pet lives in; Dreams Menu builds a new one for every scene. */
    private static WeakReference<Object> room = new WeakReference<>(null);
    private static TitlePetBrain brain;
    private static long lastNanos;
    /** The light around the pet, eased so it doesn't jump when it walks into the next block. */
    private static float blockLight, skyLight;
    private static boolean lit;
    private static float petHeight = 0.6F;
    /** The widest a pet can be here; there isn't much room between you and the menu. */
    private static final float ROOM = 0.9F;
    /** Drawn into this frame's shadow map already, or in the middle of it. */
    private static boolean shadowDrawn;
    /** Solid all over, so it leaves a solid shadow. */
    private static final Identifier SHADOW_TEXTURE = Identifier.withDefaultNamespace("textures/block/stone.png");
    /** The pet that couldn't be drawn, so it isn't tried again every frame. */
    private static String failed;
    private static boolean unhooked, noShadow;

    private static final TitlePetBrain.Lead LEAD = new TitlePetBrain.Lead();
    private static boolean shaking;
    /** Where the fox really is while it's hidden. */
    private static Vector3f foxSpot;
    private static final Random RANDOM = new Random();

    static boolean wanted() {
        return !unhooked && Central.CONFIG != null && Boolean.TRUE.equals(Central.CONFIG.petOn)
                && !Boolean.FALSE.equals(Central.CONFIG.titlePet)
                && Central.CONFIG.activePet != null && !Central.CONFIG.activePet.equals(failed);
    }

    /** What the pet is doing, for the in-game tests; null while there's none in the scene. */
    public static TitlePetBrain brain() {
        return wanted() && brain != null && brain.placed() && room.get() != null ? brain : null;
    }

    /** How your pet is in the scene, for the in-game tests: "own", "instead" of the menu's animals or "dressed" as one of them. */
    public static String role(Object scene) {
        try {
            if (!wanted() || get(scene, "room") == null) return "none";
            if (get(scene, "animals") == null) return "own";
            return TitleStandIn.kind() != null ? "dressed" : "instead";
        } catch (ReflectiveOperationException e) {
            return "none";
        }
    }

    /** The scene's own animals, if your pet takes their place. */
    private static boolean replaces(Object animals) {
        return animals != null && wanted() && TitleStandIn.kind() == null;
    }

    /** Draws the pet and none of the scene's own animals. False to leave them alone. */
    public static boolean renderInstead(Object animals, PoseStack stack, Object buffers, Object world, Vector3f eye) {
        if (!replaces(animals)) return false;
        String pet = Central.CONFIG.activePet;
        try {
            follow(animals);
            if (TitlePetBrain.flat(brain.pos, eye) < 0.9F) return true;
            Buffers target = buffers(buffers);
            int light = light(world, 1.0F); // like the scene lights its own animals
            stack.pushPose();
            try {
                draw(pet, stack, light, target);
            } finally {
                stack.popPose();
            }
        } catch (ReflectiveOperationException e) {
            unhook(e);
            return false;
        } catch (RuntimeException | LinkageError e) {
            failed = pet;
            PetsInitializer.LOGGER.warn("[Pets&Pals] Can't show {} on the Dreams Menu title screen", pet, e);
            return false;
        }
        return !pet.equals(failed);
    }

    /** Moves the pet to where the scene's wolf is, in the same mood. */
    private static void follow(Object animals) throws ReflectiveOperationException {
        float dt = enter(animals);
        Object wolf = get(animals, "wolf");
        TitlePetBrain.Lead lead = LEAD;
        lead.pos.set((Vector3f) get(wolf, "pos"));
        lead.yaw = number(wolf, "yaw") + number(wolf, "fxYaw");
        lead.headTurn = number(wolf, "headYaw");
        lead.headPitch = number(wolf, "headPitch");
        lead.legs = number(wolf, "swing");
        lead.stride = number(wolf, "swingAmount");
        lead.lift = Math.max(0.0F, number(wolf, "hop") + number(wolf, "fxHop"));
        lead.pitch = number(wolf, "pitch") + number(wolf, "fxPitch");
        lead.roll = number(wolf, "fxRoll");
        float blend = number(wolf, "poseBlend");
        lead.sit = down(get(wolf, "fromPose")) * (1.0F - blend) + down(get(wolf, "pose")) * blend;
        String scene = ((Enum<?>) get(animals, "scene")).name();
        boolean mine = get(animals, "petted") == wolf;
        lead.petted = mine && scene.equals("PET");
        lead.close = mine && (lead.petted || scene.equals("PET_APPROACH"));
        boolean shakes = ((Enum<?>) get(get(wolf, "alert"), "state")).name().equals("SHAKING");
        if (shakes && !shaking) brain.shake();
        shaking = shakes;
        brain.follow(dt, lead);
    }

    private static float number(Object owner, String name) throws ReflectiveOperationException {
        return (float) get(owner, name);
    }

    private static float down(Object pose) {
        return ((Enum<?>) pose).name().equals("STAND") ? 0.0F : 1.0F;
    }

    /** The scene wants its animals to do something that takes a wolf and a fox. True if the pet does its own thing instead. */
    public static boolean ownIdea(Object animals) {
        if (!replaces(animals)) return false;
        try {
            if (RANDOM.nextInt(3) == 0) {
                // a run around the camp, just for fun
                Object wolf = get(animals, "wolf");
                call(method(animals.getClass(), "startChase", wolf.getClass(), wolf.getClass()), animals, wolf, get(animals, "fox"));
            } else if (brain != null) {
                brain.showOff();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            unhook(e);
        }
        return true;
    }

    /** True if the hidden fox was about to be petted; the pet is petted instead. */
    public static boolean petInstead(Object animals, Object animal) {
        if (!replaces(animals)) return false;
        try {
            Object wolf = get(animals, "wolf");
            if (animal == wolf) return false;
            call(method(animals.getClass(), "startPet", wolf.getClass()), animals, wolf);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            unhook(e);
            return false;
        }
    }

    /** Puts the fox out of reach of clicks and snowballs while it isn't shown, and back. */
    public static void hideFox(Object animals, boolean hide) {
        if (hide ? !replaces(animals) || foxSpot != null : foxSpot == null) return;
        try {
            Vector3f pos = (Vector3f) get(get(animals, "fox"), "pos");
            if (hide) {
                foxSpot = new Vector3f(pos);
                pos.y -= 500.0F;
            } else {
                pos.set(foxSpot);
                foxSpot = null;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            foxSpot = null;
            unhook(e);
        }
    }

    /** The sound a kind of pet makes, or null if it's a quiet one. */
    public static SoundEvent voiceOf(String pet, boolean ouch) {
        Identifier own = pet.contains(":") ? Identifier.tryParse(pet) : Identifier.withDefaultNamespace(pet);
        if (own == null) return null;
        // most have an ambient sound; axolotls idle and bees buzz
        for (String kind : ouch ? new String[]{"hurt"} : new String[]{"ambient", "idle_air", "loop"}) {
            SoundEvent voice = BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.fromNamespaceAndPath(own.getNamespace(),
                    "entity." + own.getPath() + "." + kind)).orElse(null);
            if (voice != null) return voice;
        }
        return null;
    }

    /** Plays the pet's own voice for a wolf's or fox's. Null to leave the sound alone, or whether it was played. */
    public static Boolean voice(SoundEvent sound, String name, float volume, float pitch, double x, double y, double z) {
        try {
            Class<?> menu = Class.forName("dreamsmenu.scene.MenuScene", false, TitlePet.class.getClassLoader());
            if (!replaces(get(call(method(menu, "get"), null), "animals"))) return null;
            Identifier id = BuiltInRegistries.SOUND_EVENT.getKey(sound);
            if (id == null || !id.getPath().startsWith("entity.wolf") && !id.getPath().startsWith("entity.fox")) return null;
            if (id.getPath().endsWith("shake")) return null; // snow coming off sounds the same on anyone
            boolean ouch = id.getPath().contains("hurt") || id.getPath().contains("whine") || id.getPath().contains("death");
            SoundEvent voice = voiceOf(Central.CONFIG.activePet, ouch);
            if (voice == null) return false; // better silent than barking
            Class<?> sounds = Class.forName("dreamsmenu.audio.MenuSfx", false, TitlePet.class.getClassLoader());
            return (Boolean) call(method(sounds, "event", SoundEvent.class, String.class, float.class, float.class, double.class, double.class, double.class),
                    null, voice, name, volume, pitch, x, y, z);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Draws the pet with the scene's animals. */
    public static void render(Object scene, Object buffers) {
        shadowDrawn = false;
        if (!wanted()) return;
        int light;
        PoseStack stack;
        Buffers getBuffer;
        try {
            // not in the skin and face editors, in space or while a kick cutscene plays
            if (!onTitle(scene) || get(scene, "animals") != null) return; // see renderInstead
            live(scene);
            if (!brain.placed() || TitlePetBrain.flat(brain.pos, eye(scene)) < 0.9F) return;
            Object world = get(scene, "world");
            light = light(world, 0.12F);
            getBuffer = buffers(buffers);
            // the same view the scene draws its player and animals with
            Object camera = get(scene, "camera");
            stack = (PoseStack) call(method(camera.getClass(), "viewPoseStack"), camera);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unhook(e);
            return;
        }
        String pet = Central.CONFIG.activePet;
        try {
            draw(pet, stack, light, getBuffer);
        } catch (RuntimeException | LinkageError e) {
            failed = pet;
            PetsInitializer.LOGGER.warn("[Pets&Pals] Can't show {} on the Dreams Menu title screen", pet, e);
        }
    }

    /**
     * Adds the pet to the scene's shadow map, right after something of the scene's own (its
     * player) was drawn into it, so the moon and the lamps cast its shadow too.
     */
    public static void shadow(Object effects) {
        if (noShadow || shadowDrawn || !wanted() || brain == null) return;
        shadowDrawn = true; // before drawing: that comes through here again
        try {
            Object scene = call(method(Class.forName("dreamsmenu.scene.MenuScene", false, effects.getClass().getClassLoader()), "get"), null);
            if (scene == null || !onTitle(scene) || stage(scene) == null || room.get() != stage(scene) || !brain.placed()) return;
            String pet = Central.CONFIG.activePet;
            Consumer<VertexConsumer> shape = out -> {
                VertexConsumer solid = solid(out);
                draw(pet, new PoseStack(), 0, type -> solid);
            };
            call(method(effects.getClass(), "drawShadowCaster", Identifier.class, Consumer.class), effects, SHADOW_TEXTURE, shape);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // it looks fine without one
            noShadow = true;
            PetsInitializer.LOGGER.warn("[Pets&Pals] Your pet has no shadow on this version of Dreams Menu's title screen", e);
        }
    }

    /** A consumer for one texture that ignores where on it a vertex wants to be. */
    private static VertexConsumer solid(VertexConsumer out) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            // the only method with two decimals is the texture position (its name differs per version)
            Class<?>[] takes = method.getParameterTypes();
            if (takes.length == 2 && takes[0] == float.class && takes[1] == float.class) args = new Object[]{0.5F, 0.5F};
            Object result = method.invoke(out, args);
            return method.getReturnType().isInstance(proxy) ? proxy : result;
        };
        return (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[]{VertexConsumer.class}, handler);
    }

    private static int light(Object world, float speed) throws ReflectiveOperationException {
        int here = (int) call(method(world.getClass(), "packedLight", BlockPos.class), world,
                BlockPos.containing(brain.pos.x, brain.pos.y + 0.5F, brain.pos.z));
        float ease = lit ? speed : 1.0F;
        lit = true;
        blockLight += ((here & 0xFFFF) - blockLight) * ease;
        skyLight += ((here >>> 16) - skyLight) * ease;
        return Math.round(blockLight) | Math.round(skyLight) << 16;
    }

    private static boolean onTitle(Object scene) throws ReflectiveOperationException {
        String mode = ((Enum<?>) get(scene, "mode")).name();
        return (mode.equals("TITLE") || mode.equals("MONITOR")) && get(scene, "thrown") == null
                && get(scene, "room") != null && get(scene, "world") != null && get(scene, "player") != null;
    }

    private static Vector3f eye(Object scene) throws ReflectiveOperationException {
        Object camera = get(scene, "camera");
        return (Vector3f) call(method(camera.getClass(), "position"), camera);
    }

    /** Moves the pet on by the time since the last frame. */
    private static void live(Object scene) throws ReflectiveOperationException {
        Object layout = get(scene, "room");
        float dt = enter(layout);
        float width = width();
        Object player = get(scene, "player");
        Vector3f feet = (Vector3f) call(method(player.getClass(), "feet"), player);
        brain.update(dt, floor(scene, layout, feet.y), view(scene, width), feet, eye(scene), List.of());
    }

    /** What the pet's brain belongs to: the scene's animals, if it has any, or its layout. */
    private static Object stage(Object scene) throws ReflectiveOperationException {
        Object animals = get(scene, "animals");
        if (animals == null) return get(scene, "room");
        return replaces(animals) ? animals : null;
    }

    /** Gets the brain ready for the pet and the scene of now. Returns the seconds since the last frame. */
    private static float enter(Object stage) {
        if (room.get() != stage) {
            room = new WeakReference<>(stage);
            brain = new TitlePetBrain(new Random());
            lit = false;
            lastNanos = System.nanoTime();
        }
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastNanos) / 1.0e9F);
        lastNanos = now;
        EntityType<?> type = typeOf(Central.CONFIG.activePet);
        petHeight = type == null ? 0.6F : type.getHeight() * size() * fit(type);
        brain.become(PetHabit.of(shortName()), width(), shortName().equals("rabbit"));
        brain.lively = AbstractPet.lifelike.getAsBoolean();
        return dt;
    }

    private static float width() {
        EntityType<?> type = typeOf(Central.CONFIG.activePet);
        return type == null ? 0.6F : Math.max(0.3F, type.getWidth() * size() * fit(type));
    }

    /** Which spots the camera shows, with some space left to the edges of the window and none of the menu in front. */
    private static TitlePetBrain.View view(Object scene, float width) throws ReflectiveOperationException {
        Object camera = get(scene, "camera");
        Minecraft client = Minecraft.getInstance();
        float aspect = client.getWindow().getWidth() / (float) Math.max(1, client.getWindow().getHeight());
        Matrix4f picture = new Matrix4f((Matrix4f) call(method(camera.getClass(), "projection", float.class), camera, aspect))
                .mul((Matrix4f) call(method(camera.getClass(), "view"), camera));
        Screen screen = ClientCompat.screen(client);
        List<AbstractWidget> buttons = new ArrayList<>();
        if (screen != null) {
            for (Object child : screen.children()) {
                if (child instanceof AbstractWidget button && button.isActive()) buttons.add(button);
            }
        }
        float reach = Math.max(0.3F, width * 0.65F);
        return spot -> {
            int seen = 0;
            for (int i = 0; i < 4; i++) {
                Vector4f at = picture.transform(new Vector4f(spot.x + (i % 2 == 0 ? -reach : reach), spot.y + 0.05F,
                        spot.z + (i < 2 ? -reach : reach), 1.0F));
                if (at.w <= 0.0F || Math.abs(at.x) > at.w * 0.94F || Math.abs(at.y) > at.w * 0.9F) continue;
                if (screen == null || !covered(buttons, screen, new Vector2f(at.x / at.w, at.y / at.w))) seen++;
            }
            return seen / 4.0F;
        };
    }

    private static boolean covered(List<AbstractWidget> buttons, Screen screen, Vector2f at) {
        float x = (at.x * 0.5F + 0.5F) * screen.width, y = (0.5F - at.y * 0.5F) * screen.height;
        for (AbstractWidget button : buttons) {
            // the gaps between buttons are no place for a pet either
            if (x > button.getX() - 6 && x < button.getX() + button.getWidth() + 6
                    && y > button.getY() - 6 && y < button.getY() + button.getHeight() + 6) return true;
        }
        return false;
    }

    /** Pandas, ravagers and other big ones are drawn smaller, or they'd hide you and the scene. */
    private static float fit(EntityType<?> type) {
        return Math.min(1.0F, ROOM / Math.max(0.1F, type.getWidth() * size()));
    }

    /** Babies are half the size. */
    private static float size() {
        return Central.CONFIG.isBaby ? 0.5F : 1.0F;
    }

    /** How high the ground is at a spot of the scene: its blocks, and the furniture built from loose boxes. */
    private static TitlePetBrain.Floor floor(Object scene, Object layout, float level) throws ReflectiveOperationException {
        BlockGetter world = (BlockGetter) get(scene, "world");
        List<?> boxes = (List<?>) get(layout, "boxes");
        return (x, z) -> {
            int cellX = (int) Math.floor(x), cellZ = (int) Math.floor(z), cellY = (int) Math.floor(level);
            BlockPos at = new BlockPos(cellX, cellY, cellZ);
            double height = top(world, at);
            if (height <= 0.0 && top(world, at.below()) < 1.0) return Float.NaN; // nothing to stand on
            if (top(world, at.above()) > 0.0) return Float.NaN;
            float ground = cellY + (float) height;
            for (Object box : boxes) {
                if (x < side(box, "x0") || x > side(box, "x1") || z < side(box, "z0") || z > side(box, "z1")) continue;
                if (side(box, "y0") < level + 1.0F) ground = Math.max(ground, side(box, "y1"));
            }
            return ground;
        };
    }

    private static double top(BlockGetter world, BlockPos at) {
        VoxelShape shape = world.getBlockState(at).getShape(world, at);
        return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
    }

    private static float side(Object box, String name) {
        try {
            return (float) get(box, name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A click on the title screen that no button took. True if it petted the pet. */
    public static boolean click(Object scene, double mouseX, double mouseY, int width, int height) {
        try {
            if (get(scene, "animals") != null) return false; // the scene pets it like its own
        } catch (ReflectiveOperationException e) {
            return false;
        }
        if (!hits(scene, mouseX, mouseY, width, height)) return false;
        brain.pet();
        return true;
    }

    /** Whether the mouse is over the pet. */
    public static boolean hits(Object scene, double mouseX, double mouseY, int width, int height) {
        if (brain() == null || width <= 0 || height <= 0) return false;
        try {
            if (!onTitle(scene) || stage(scene) == null || room.get() != stage(scene)) return false;
            Object camera = get(scene, "camera");
            Vector3f[] ray = (Vector3f[]) call(method(camera.getClass(), "ray", float.class, float.class, float.class), camera,
                    (float) (mouseX / width * 2.0 - 1.0), (float) (1.0 - mouseY / height * 2.0), width / (float) height);
            Vector3f towards = new Vector3f(ray[1]);
            if (Math.abs(towards.length() - 1.0F) > 0.01F) towards.sub(ray[0]); // a point on the ray, not its direction
            towards.normalize();
            Vector3f middle = new Vector3f(brain.pos).add(0.0F, petHeight * 0.5F + hover(), 0.0F).sub(ray[0]);
            float along = middle.dot(towards);
            return along > 0.0F && middle.sub(towards.mul(along)).length() < Math.max(0.42F, petHeight * 0.55F);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unhook(e);
            return false;
        }
    }

    /** "fox" for the fox pet; pack pets and mobs from other mods keep their full id. */
    private static String shortName() {
        return Central.CONFIG.activePet.replace("_", "");
    }

    private static float hover() {
        return FLOATERS.contains(shortName()) ? 0.45F + 0.07F * (float) Math.sin(brain.age * 2.0F) : 0.0F;
    }

    interface Buffers {
        VertexConsumer get(RenderType type);
    }

    static Buffers buffers(Object buffers) {
        Method getBuffer = bufferGetter(buffers.getClass());
        return type -> (VertexConsumer) call(getBuffer, buffers, type);
    }

    @SuppressWarnings("rawtypes")
    static EntityRenderer rendererOf(EntityType<?> type) {
        if (type == null) return null;
        EntityRenderState asking = new EntityRenderState();
        asking.entityType = type;
        return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(asking);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(String pet, PoseStack stack, int light, Buffers buffers) {
        EntityType<?> type = typeOf(pet);
        if (type == null) {
            failed = pet;
            return;
        }
        EntityRenderer renderer = rendererOf(type);
        if (renderer == null) return;
        EntityRenderState state = renderer.createRenderState();
        state.entityType = type;
        state.lightCoords = light;
        state.ageInTicks = brain.age * 20.0F;

        float lift = hover() + brain.lift();
        float headTurn = TitlePetBrain.wrap(brain.headYaw - brain.yaw);
        BodyPose pose = BodyPose.of(brain.body(), brain.partialTick(), type.getHeight() * size());

        if (renderer instanceof PackPetRenderer) {
            PackPetRenderer.stand((PackPetRenderer.State) state, pet, brain.yaw, headTurn, brain.limbPos, brain.limbSpeed, pose);
        } else if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = brain.yaw;
            living.yRot = headTurn;
            living.xRot = brain.headPitch;
            living.walkAnimationPos = brain.limbPos;
            living.walkAnimationSpeed = brain.limbSpeed;
            brain.hunkers = !settle(living);
            if (renderer instanceof PetRenderer petRenderer) petRenderer.dress(living, pet, pose);
        }
        stack.translate(brain.pos.x, brain.pos.y + lift, brain.pos.z);
        if (brain.tiltPitch != 0.0F || brain.tiltRoll != 0.0F) {
            ClientCompat.rotate(stack, com.mojang.math.Axis.YP.rotationDegrees(-brain.yaw));
            ClientCompat.rotate(stack, com.mojang.math.Axis.XP.rotationDegrees(brain.tiltPitch));
            ClientCompat.rotate(stack, com.mojang.math.Axis.ZP.rotationDegrees(brain.tiltRoll));
            ClientCompat.rotate(stack, com.mojang.math.Axis.YP.rotationDegrees(brain.yaw));
        }
        float fit = fit(type);
        if (fit < 1.0F) stack.scale(fit, fit, fit);
        SitBlend.amount = brain.sitAmount();
        try {
            renderer.submit(state, stack, collector(buffers), new CameraRenderState());
        } finally {
            SitBlend.amount = -1.0F;
        }
    }

    /** Fills in the poses that a world would. True if this pet has a way of sitting (see SitBlend). */
    private static boolean settle(LivingEntityRenderState state) {
        float sit = brain.sitAmount();
        if (state instanceof WolfRenderState wolf) {
            wolf.tailAngle = 0.55F * (float) Math.PI;
        } else if (state instanceof PandaRenderState panda) {
            panda.isSitting = sit > 0.0F;
            panda.sitAmount = sit;
        } else if (state instanceof ParrotRenderState parrot) {
            parrot.pose = net.minecraft.client.model.animal.parrot.ParrotModel.Pose.STANDING;
        } else if (state instanceof ChickenRenderState chicken) {
            // wings beat when it jumps
            chicken.flap = state.ageInTicks * 1.5F;
            chicken.flapSpeed = Math.min(1.0F, brain.lift() * 8.0F);
        } else if (state instanceof AxolotlRenderState axolotl) {
            axolotl.onGroundFactor = 1.0F;
            axolotl.inWaterFactor = 0.0F;
            axolotl.movingFactor = Math.min(1.0F, brain.limbSpeed * 2.0F);
        } else if (state instanceof RabbitRenderState rabbit) {
            //? if >=26.1 {
            if (brain.hop() > 0.0F) rabbit.hopAnimationState.start((int) (state.ageInTicks - brain.hop() * 8.0F));
            else rabbit.hopAnimationState.stop();
            //?} else {
            /*rabbit.jumpCompletion = brain.hop();
            *///?}
        }
        return state instanceof WolfRenderState || state instanceof PandaRenderState
                || state instanceof FoxRenderState || state instanceof CatRenderState;
    }

    static EntityType<?> typeOf(String pet) {
        if (PetPacks.get(pet) != null) return PetsInitializer.MIMIC_PET;
        Identifier id = pet.contains(":") ? Identifier.tryParse(pet)
                : Identifier.fromNamespaceAndPath(PetsInitializer.MOD_ID, pet.equals("sulfur_cube") ? "sulphur_cube" : "client" + pet.replace("_", ""));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    /**
     * A collector that draws at once instead of queueing for the world's render passes. It's a
     * proxy because the interface has other methods in every Minecraft version; a pet only ever
     * submits models and custom geometry, and the rest (name tags, shadows, fire) is left out.
     */
    private static SubmitNodeCollector collector(Buffers buffers) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "Pets&Pals title screen collector";
                };
            }
            // the shorter overloads all end in the full one
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            if (method.getReturnType().isInstance(proxy)) return proxy; // order(int)
            drawSubmitted(buffers, args);
            return null;
        };
        return (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[]{SubmitNodeCollector.class}, handler);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void drawSubmitted(Buffers buffers, Object[] args) {
        if (args == null) return;
        PoseStack stack = null;
        RenderType type = null;
        List<Integer> numbers = new ArrayList<>(); // light, overlay, tint, outline
        for (Object arg : args) {
            if (arg instanceof PoseStack s) stack = s;
            else if (arg instanceof RenderType t) type = t;
            else if (arg instanceof Integer i) numbers.add(i);
        }
        if (stack == null || type == null) return;
        if (args[args.length - 1] instanceof SubmitNodeCollector.CustomGeometryRenderer geometry) {
            geometry.render(stack.last(), buffers.get(type));
        } else if (args[0] instanceof Model model && numbers.size() >= 3) {
            model.setupAnim(args[1]);
            model.renderToBuffer(stack, buffers.get(type), numbers.get(0), numbers.get(1), numbers.get(2));
        } else if (args[0] instanceof ModelPart part && numbers.size() >= 3) {
            part.render(stack, buffers.get(type), numbers.get(0), numbers.get(1), numbers.get(2));
        }
    }

    // --- Dreams Menu's own fields and methods, by name ---

    private static void unhook(Throwable e) {
        unhooked = true;
        PetsInitializer.LOGGER.warn("[Pets&Pals] This Dreams Menu version works differently, so your pet won't show on its title screen", e);
    }

    static Object get(Object owner, String name) throws ReflectiveOperationException {
        Field field = FIELDS.get(owner.getClass()).get(name);
        if (field == null) throw new NoSuchFieldException(owner.getClass().getName() + "." + name);
        return field.get(owner);
    }

    private static final ClassValue<java.util.Map<String, Field>> FIELDS = new ClassValue<>() {
        @Override
        protected java.util.Map<String, Field> computeValue(Class<?> type) {
            java.util.Map<String, Field> fields = new java.util.HashMap<>();
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                fields.put(field.getName(), field);
            }
            return fields;
        }
    };

    private static final java.util.Map<String, Method> METHODS = new java.util.HashMap<>();

    private static Method method(Class<?> owner, String name, Class<?>... parameters) throws NoSuchMethodException {
        Method method = METHODS.get(owner.getName() + name);
        if (method == null) {
            method = owner.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            METHODS.put(owner.getName() + name, method);
        }
        return method;
    }

    private static final ClassValue<Method> BUFFER_GETTERS = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            // by shape, since the interface (vanilla's or Dreams Menu's) and its method name vary
            List<Class<?>> look = new ArrayList<>();
            for (Class<?> c = type; c != null; c = c.getSuperclass()) look.addAll(Arrays.asList(c.getInterfaces()));
            look.add(type);
            for (int i = 0; i < look.size(); i++) {
                Class<?> c = look.get(i);
                if (c != type) look.addAll(Arrays.asList(c.getInterfaces()));
                for (Method m : c.getMethods()) {
                    if (!Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == RenderType.class
                            && VertexConsumer.class.isAssignableFrom(m.getReturnType())) {
                        m.setAccessible(true);
                        return m;
                    }
                }
            }
            return null;
        }
    };

    private static Method bufferGetter(Class<?> type) {
        Method getter = BUFFER_GETTERS.get(type);
        if (getter == null) throw new IllegalStateException("no buffer getter in " + type.getName());
        return getter;
    }

    private static Object call(Method method, Object owner, Object... args) {
        try {
            return method.invoke(owner, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't call " + method, e);
        }
    }
}
