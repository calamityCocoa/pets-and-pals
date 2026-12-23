package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import io.github.aaronateataco.petsandpals.rendering.BodyPose;
import io.github.aaronateataco.petsandpals.rendering.PackPetRenderer;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AxolotlRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.entity.state.FoxRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PandaRenderState;
import net.minecraft.client.renderer.entity.state.ParrotRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.joml.Vector3f;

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

/**
 * Your pet in <a href="https://modrinth.com/mod/dreams-menu">Dreams Menu</a>'s title screen,
 * next to your player and that mod's own wolf and fox.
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

    private static WeakReference<Object> scene = new WeakReference<>(null);
    private static TitlePetBrain brain;
    private static final Vector3f lastEye = new Vector3f();
    private static boolean eyeKnown;
    private static long lastNanos;
    /** The pet that couldn't be drawn, so it isn't tried again every frame. */
    private static String failed;
    private static boolean unhooked;

    private static boolean wanted() {
        return !unhooked && Central.CONFIG != null && Boolean.TRUE.equals(Central.CONFIG.petOn)
                && !Boolean.FALSE.equals(Central.CONFIG.titlePet)
                && Central.CONFIG.activePet != null && !Central.CONFIG.activePet.equals(failed);
    }

    /** What the pet is doing, for the in-game tests; null while there's none in the scene. */
    public static TitlePetBrain brain() {
        return wanted() && brain != null && brain.placed() ? brain : null;
    }

    public static Vector3f eye() {
        return new Vector3f(lastEye);
    }

    /** Once a frame, after Dreams Menu moved its own animals. */
    public static void update(Object animals) {
        if (!wanted() || !eyeKnown) return;
        try {
            if (scene.get() != animals) {
                scene = new WeakReference<>(animals);
                brain = new TitlePetBrain(new Random());
                lastNanos = System.nanoTime();
            }
            long now = System.nanoTime();
            float dt = Math.min(0.1F, (now - lastNanos) / 1.0e9F);
            lastNanos = now;
            List<Vector3f> others = new ArrayList<>();
            for (String name : new String[]{"wolf", "fox"}) {
                Object animal = get(animals, name);
                if (animal != null) others.add((Vector3f) get(animal, "pos"));
            }
            Method walkable = method(animals.getClass(), "walkableCell", int.class, int.class);
            brain.update(dt, (x, z) -> (boolean) call(walkable, animals, x, z),
                    (Vector3f) get(animals, "playerFeet"), lastEye, others);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unhook(e);
        }
    }

    public static void render(Object animals, PoseStack poseStack, Object buffers, Object world, Vector3f eye) {
        lastEye.set(eye);
        eyeKnown = true;
        if (scene.get() != animals || brain() == null) return;
        int light;
        Method getBuffer;
        try {
            // the skin and face editors zoom in on the player; animals only get in the way there
            if ((boolean) get(animals, "closeUp")) return;
            Vector3f at = brain.pos;
            light = (int) call(method(world.getClass(), "packedLight", BlockPos.class), world,
                    BlockPos.containing(at.x, at.y + 0.5F, at.z));
            getBuffer = bufferGetter(buffers.getClass());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unhook(e);
            return;
        }
        if (TitlePetBrain.flat(brain.pos, eye) < 0.9F) return;
        String pet = Central.CONFIG.activePet;
        try {
            // a stack of its own, so a renderer that fails halfway can't upset Dreams Menu's
            PoseStack stack = new PoseStack();
            stack.last().pose().set(poseStack.last().pose());
            stack.last().normal().set(poseStack.last().normal());
            draw(pet, stack, light, type -> (VertexConsumer) call(getBuffer, buffers, type));
        } catch (RuntimeException | LinkageError e) {
            failed = pet;
            PetsInitializer.LOGGER.warn("[Pets&Pals] Can't show {} on the Dreams Menu title screen", pet, e);
        }
    }

    /** A click in the scene, as a ray from the camera. True if it petted the pet. */
    public static boolean click(Object animals, Vector3f from, Vector3f towards) {
        if (scene.get() != animals || brain() == null) return false;
        Vector3f ray = new Vector3f(towards);
        if (Math.abs(ray.length() - 1.0F) > 0.01F) ray.sub(from); // a point on the ray, not its direction
        if (ray.lengthSquared() < 1.0e-6F) return false;
        ray.normalize();
        Vector3f middle = new Vector3f(brain.pos).add(0.0F, 0.35F + hover(), 0.0F).sub(from);
        float along = middle.dot(ray);
        if (along <= 0.0F || middle.sub(ray.mul(along)).length() > 0.42F) return false;
        brain.pet();
        return true;
    }

    /** "fox" for the fox pet; pack pets and mobs from other mods keep their full id. */
    private static String shortName() {
        return Central.CONFIG.activePet.replace("_", "");
    }

    private static float hover() {
        return FLOATERS.contains(shortName()) ? 0.45F + 0.07F * (float) Math.sin(brain.age * 2.0F) : 0.0F;
    }

    private interface Buffers {
        VertexConsumer get(RenderType type);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(String pet, PoseStack stack, int light, Buffers buffers) {
        EntityType<?> type = typeOf(pet);
        if (type == null) {
            failed = pet;
            return;
        }
        EntityRenderState asking = new EntityRenderState();
        asking.entityType = type;
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(asking);
        if (renderer == null) return;
        EntityRenderState state = renderer.createRenderState();
        state.entityType = type;
        state.lightCoords = light;
        state.ageInTicks = brain.age * 20.0F;

        float joy = brain.joy();
        float bounce = joy > 0.0F ? Math.abs((float) Math.sin(brain.age * 11.0F)) * joy : 0.0F;
        float lift = hover() + bounce * 0.3F;
        float breath = 1.0F + 0.012F * (float) Math.sin(brain.age * 2.2F) + bounce * 0.05F;
        float headTurn = TitlePetBrain.wrap(brain.headYaw - brain.yaw);
        BodyPose pose = BodyPose.still(breath, 2.0F - breath, bounce * 7.0F * (float) Math.sin(brain.age * 17.0F));

        if (renderer instanceof PackPetRenderer) {
            PackPetRenderer.stand((PackPetRenderer.State) state, pet, brain.yaw, headTurn, brain.limbPos, brain.limbSpeed, pose);
        } else if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = brain.yaw;
            living.yRot = headTurn;
            living.xRot = brain.headPitch;
            living.walkAnimationPos = brain.limbPos;
            living.walkAnimationSpeed = brain.limbSpeed;
            settle(living);
            if (renderer instanceof PetRenderer petRenderer) petRenderer.dress(living, pet, pose);
        }
        stack.translate(brain.pos.x, brain.pos.y + lift, brain.pos.z);
        renderer.submit(state, stack, collector(buffers), new CameraRenderState());
    }

    /** Puts the pets whose pose isn't just their walk on the floor, sitting when the brain says so. */
    private static void settle(LivingEntityRenderState state) {
        boolean sitting = brain.sitting();
        if (state instanceof FoxRenderState fox) {
            fox.isSitting = sitting;
        } else if (state instanceof CatRenderState cat) {
            cat.isSitting = sitting;
        } else if (state instanceof WolfRenderState wolf) {
            wolf.isSitting = sitting;
            wolf.tailAngle = 0.55F * (float) Math.PI;
        } else if (state instanceof PandaRenderState panda) {
            panda.isSitting = sitting;
            panda.sitAmount = sitting ? 1.0F : 0.0F;
        } else if (state instanceof ParrotRenderState parrot) {
            parrot.pose = net.minecraft.client.model.animal.parrot.ParrotModel.Pose.STANDING;
        } else if (state instanceof AxolotlRenderState axolotl) {
            axolotl.onGroundFactor = 1.0F;
            axolotl.inWaterFactor = 0.0F;
            axolotl.movingFactor = Math.min(1.0F, brain.limbSpeed * 2.0F);
        }
    }

    private static EntityType<?> typeOf(String pet) {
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

    private static Object get(Object owner, String name) throws ReflectiveOperationException {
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

    private static Method bufferGetter(Class<?> type) throws NoSuchMethodException {
        Method getter = BUFFER_GETTERS.get(type);
        if (getter == null) throw new NoSuchMethodException("no buffer getter in " + type.getName());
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
