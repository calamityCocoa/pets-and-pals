package io.github.aaronateataco.petsandpals.rendering;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.petpack.BakedModel;
import io.github.aaronateataco.petsandpals.petpack.PackLimits;
import io.github.aaronateataco.petsandpals.petpack.PetPackParser;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import io.github.aaronateataco.petsandpals.petpack.PngInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * {@code /petpacks bake <mob>}: records what a mob's own renderer draws (its model's cubes,
 * its texture and a loop of idle and walk poses) into a data-only {@code .pet} file. The
 * mob's mod runs here, on the player's own game, exactly as it does when the mob walks by;
 * the file it produces is only numbers and a PNG, so it can be kept, shared and loaded on
 * any Minecraft version without that mod or any of its code.
 *
 * @since 0.54.0
 */
public final class MobBaker {
    private MobBaker() {}

    static final int FRAMES = 16;
    static final float IDLE_TICKS_PER_FRAME = 5.0F;

    /** Result of a bake: the file written, or why it failed. */
    public static final class Result {
        public final Path file;
        public final String error;

        Result(Path file, String error) {
            this.file = file;
            this.error = error;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Result bake(EntityType<?> type, String mobId) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return new Result(null, "join a world first");
        Entity entity;
        try {
            entity = type.create(minecraft.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
        } catch (RuntimeException e) {
            entity = null;
        }
        if (entity == null) return new Result(null, "that mob can't be created here");
        entity.setId(BAKE_ENTITY_ID); // never added to the world; renderers read the id for item models
        entity.setPos(minecraft.player != null ? minecraft.player.position() : net.minecraft.world.phys.Vec3.ZERO);
        try {
            return record(minecraft, entity, mobId);
        } catch (RuntimeException | LinkageError e) {
            return new Result(null, "its renderer refused (" + e.getClass().getSimpleName() + ")");
        }
    }

    /** An id no real entity gets, high above anything the server hands out. */
    private static final int BAKE_ENTITY_ID = Integer.MAX_VALUE - 4242;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Result record(Minecraft minecraft, Entity entity, String mobId) {
        EntityRenderer renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer)) return new Result(null, "that mob isn't drawn with a model");
        LivingEntityRenderer living = (LivingEntityRenderer) renderer;
        EntityModel model = (EntityModel) living.getModel();
        EntityRenderState rawState = renderer.createRenderState(entity, 1.0F);
        if (!(rawState instanceof LivingEntityRenderState)) return new Result(null, "that mob has no living render state");
        LivingEntityRenderState state = (LivingEntityRenderState) rawState;
        state.yRot = 0;
        state.xRot = 0;
        state.bodyRot = 0;

        byte[] png;
        try {
            Identifier texture = living.getTextureLocation(state);
            png = readTexture(minecraft, texture);
        } catch (RuntimeException e) {
            png = null;
        }
        if (png == null || PngInfo.check(png) == null) return new Result(null, "its texture can't be read (or is over "
                + PackLimits.MAX_TEXTURE_SIZE + " pixels)");

        Map<String, Integer> partIndex = new LinkedHashMap<>();
        List<List<Float>> partQuads = new ArrayList<>();
        float[][] idle = new float[FRAMES][];
        float[][] walk = new float[FRAMES][];
        try {
            for (int pass = 0; pass < 2; pass++) {
                for (int frame = 0; frame < FRAMES; frame++) {
                    state.ageInTicks = frame * IDLE_TICKS_PER_FRAME;
                    state.walkAnimationSpeed = pass == 0 ? 0.0F : 1.0F;
                    state.walkAnimationPos = pass == 0 ? 0.0F : frame * BakedModel.WALK_PERIOD / FRAMES;
                    model.setupAnim(state);
                    Map<Integer, float[]> poses = capture(model.root(), partIndex, partQuads, pass == 0 && frame == 0);
                    if (pass == 0) idle[frame] = flatten(poses, partIndex.size());
                    else walk[frame] = flatten(poses, partIndex.size());
                }
            }
            model.root().resetPose();
        } catch (RuntimeException e) {
            return new Result(null, "its model couldn't be posed (" + e.getClass().getSimpleName() + ")");
        }
        if (partIndex.isEmpty()) return new Result(null, "its model has no cubes");
        if (partIndex.size() > PackLimits.MAX_BONES) return new Result(null, "its model has too many parts");

        JsonObject root = new JsonObject();
        root.addProperty(BakedModel.KEY, 1);
        root.addProperty("source", mobId);
        JsonArray parts = new JsonArray();
        int p = 0;
        for (String name : partIndex.keySet()) {
            JsonObject part = new JsonObject();
            part.addProperty("name", name);
            JsonArray quads = new JsonArray();
            for (Float f : partQuads.get(p)) quads.add(round(f));
            part.add("quads", quads);
            parts.add(part);
            p++;
        }
        root.add("parts", parts);
        JsonObject animations = new JsonObject();
        animations.add("idle", clip(idle, IDLE_TICKS_PER_FRAME));
        animations.add("walk", clip(walk, IDLE_TICKS_PER_FRAME));
        root.add("animations", animations);

        String name = entity.getType().getDescription().getString();
        String slug = PetPackParser.slug(mobId.replace(':', '_'));
        JsonObject manifest = new JsonObject();
        manifest.addProperty("name", "Baked " + name);
        JsonArray pets = new JsonArray();
        JsonObject pet = new JsonObject();
        pet.addProperty("id", slug);
        pet.addProperty("name", name);
        pet.addProperty("model", "model.baked.json");
        pet.addProperty("texture", "texture.png");
        pet.addProperty("scale", "fit");
        pets.add(pet);
        manifest.add("pets", pets);

        try {
            Path folder = PetPacks.folder();
            Files.createDirectories(folder);
            Path file = folder.resolve("baked-" + slug + ".pet");
            Path partial = folder.resolve("baked-" + slug + ".pet.part");
            try {
                try (OutputStream out = Files.newOutputStream(partial); ZipOutputStream zip = new ZipOutputStream(out)) {
                    put(zip, "pet.json", manifest.toString().getBytes(StandardCharsets.UTF_8));
                    put(zip, "model.baked.json", root.toString().getBytes(StandardCharsets.UTF_8));
                    put(zip, "texture.png", png);
                }
                Files.move(partial, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(partial); // only left over when writing failed
            }
            return new Result(file, null);
        } catch (IOException e) {
            return new Result(null, "the file couldn't be written (" + e.getMessage() + ")");
        }
    }

    /**
     * Visits every cube of the posed model. Each part's pose becomes the matrix that takes
     * its cubes (in pixels) into pet space: Minecraft draws models upside down and mirrored
     * ({@code scale(-1, -1, 1)}, then 1.5 blocks down), so x and y flip and y shifts by 24.
     */
    private static Map<Integer, float[]> capture(ModelPart root, Map<String, Integer> partIndex, List<List<Float>> partQuads, boolean firstFrame) {
        Map<Integer, float[]> poses = new LinkedHashMap<>();
        root.visit(new PoseStack(), (pose, path, cubeIndex, cube) -> {
            Integer index = partIndex.get(path);
            if (index == null) {
                if (!firstFrame) return; // a part that only appears later can't be placed in earlier frames
                index = partIndex.size();
                partIndex.put(path, index);
                partQuads.add(new ArrayList<Float>());
            }
            if (!poses.containsKey(index)) poses.put(index, toPetSpace(pose.pose()));
            if (firstFrame) {
                List<Float> quads = partQuads.get(index);
                for (ModelPart.Polygon polygon : cube.polygons) {
                    ModelPart.Vertex[] vertices = polygon.vertices();
                    if (vertices.length != 4) continue;
                    for (ModelPart.Vertex vertex : vertices) {
                        quads.add(vertex.x());
                        quads.add(vertex.y());
                        quads.add(vertex.z());
                        quads.add(vertex.u());
                        quads.add(vertex.v());
                    }
                    Vector3f normal = new Vector3f(polygon.normal());
                    quads.add(normal.x);
                    quads.add(normal.y);
                    quads.add(normal.z);
                }
            }
        });
        return poses;
    }

    private static float[] toPetSpace(Matrix4f m) {
        // pose maps block units; cubes are in pixels: p = M3 * (v / 16) + t, then (-16x, 24 - 16y, 16z)
        return new float[]{
                -m.m00(), -m.m10(), -m.m20(), -16 * m.m30(),
                -m.m01(), -m.m11(), -m.m21(), 24 - 16 * m.m31(),
                m.m02(), m.m12(), m.m22(), 16 * m.m32(),
        };
    }

    private static float[] flatten(Map<Integer, float[]> poses, int parts) {
        float[] out = new float[parts * 12];
        for (int i = 0; i < parts; i++) {
            float[] pose = poses.get(i);
            if (pose == null) pose = new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
            System.arraycopy(pose, 0, out, i * 12, 12);
        }
        return out;
    }

    private static JsonObject clip(float[][] frames, float ticksPerFrame) {
        JsonObject clip = new JsonObject();
        clip.addProperty("ticks_per_frame", ticksPerFrame);
        JsonArray array = new JsonArray();
        int parts = frames[frames.length - 1].length;
        for (float[] frame : frames) {
            JsonArray values = new JsonArray();
            for (int i = 0; i < parts; i++) values.add(round(i < frame.length ? frame[i] : 0));
            array.add(values);
        }
        clip.add("frames", array);
        return clip;
    }

    private static float round(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0;
        return Math.round(value * 10000.0F) / 10000.0F;
    }

    private static byte[] readTexture(Minecraft minecraft, Identifier id) {
        Optional<Resource> resource = minecraft.getResourceManager().getResource(id);
        if (!resource.isPresent()) return null;
        try (InputStream in = resource.get().open()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                if (out.size() > PackLimits.MAX_PNG_BYTES) return null;
            }
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private static void put(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }
}
