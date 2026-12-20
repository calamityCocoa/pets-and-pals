package io.github.aaronateataco.petsandpals.petpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * A "baked" pet: what a mob's own renderer drew, recorded as plain numbers by
 * {@code /petpacks bake}. Each part keeps its quads in its own space (pixels), and every
 * animation frame stores one 3x4 matrix per part that places it in the pet's model space
 * (the same space {@link GeoModel} uses: pixels, Y up, feet at 0). Playback only blends
 * matrices, so a baked pet needs no code from the mod it came from and draws the same on
 * every Minecraft version.
 *
 * <pre>
 * {
 *   "pets_and_pals_baked": 1,
 *   "parts": [ {"name": "body", "quads": [x,y,z,u,v, x,y,z,u,v, x,y,z,u,v, x,y,z,u,v, nx,ny,nz, ...]} ],
 *   "animations": {
 *     "idle": {"ticks_per_frame": 5, "frames": [[12 floats per part], ...]},
 *     "walk": {"frames": [[12 floats per part], ...]}
 *   }
 * }
 * </pre>
 * UVs are 0 to 1. Walk frames cover one stride ({@link #WALK_PERIOD} of limb swing).
 */
public final class BakedModel {
    public static final String KEY = "pets_and_pals_baked";
    /** Limb swing of one vanilla stride: legs swing with cos(swing * 0.6662). */
    public static final float WALK_PERIOD = (float) (Math.PI * 2 / 0.6662);
    public static final int MAX_FRAMES = 32;
    public static final int MAX_QUADS = PackLimits.MAX_CUBES * 6;

    /** One recorded animation: frames of 12 floats per part. */
    public static final class Clip {
        public final float[][] frames;
        public final float ticksPerFrame;

        Clip(float[][] frames, float ticksPerFrame) {
            this.frames = frames;
            this.ticksPerFrame = ticksPerFrame;
        }
    }

    /** Never null: a file with only a walk loop uses its walk frames here. */
    public final Clip idle;
    /** May be null. */
    public final Clip walk;

    BakedModel(Clip idle, Clip walk) {
        this.idle = idle;
        this.walk = walk;
    }

    static boolean isBaked(JsonObject root) {
        return root.has(KEY);
    }

    static GeoModel parse(JsonObject root) throws GeoParser.InvalidModelException {
        if (!root.has("parts") || !root.get("parts").isJsonArray()) throw new GeoParser.InvalidModelException("no parts");
        JsonArray partsJson = root.getAsJsonArray("parts");
        if (partsJson.size() == 0 || partsJson.size() > PackLimits.MAX_BONES) throw new GeoParser.InvalidModelException("bad part count");
        List<GeoModel.Bone> bones = new ArrayList<>();
        int totalQuads = 0;
        float[] zero = new float[3];
        for (JsonElement element : partsJson) {
            if (!element.isJsonObject()) throw new GeoParser.InvalidModelException("bad part");
            JsonObject part = element.getAsJsonObject();
            String name = PetPackParser.cleanName(GeoParser.stringOr(part, "name", "part"), "part");
            float[] quads = floats(part.get("quads"), PackLimits.MAX_COORD);
            if (quads.length % GeoModel.QUAD_FLOATS != 0) throw new GeoParser.InvalidModelException("bad quads");
            totalQuads += quads.length / GeoModel.QUAD_FLOATS;
            if (totalQuads > MAX_QUADS) throw new GeoParser.InvalidModelException("too many quads");
            bones.add(new GeoModel.Bone(name, -1, zero, zero, quads));
        }
        if (!root.has("animations") || !root.get("animations").isJsonObject()) throw new GeoParser.InvalidModelException("no animations");
        JsonObject animations = root.getAsJsonObject("animations");
        Clip idle = clip(animations.get("idle"), bones.size());
        Clip walk = clip(animations.get("walk"), bones.size());
        if (idle == null) idle = walk;
        if (idle == null) throw new GeoParser.InvalidModelException("no idle frames");
        // bounds from the first idle frame
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE, maxY = 0;
        float[] frame = idle.frames[0];
        for (int b = 0; b < bones.size(); b++) {
            float[] q = bones.get(b).quads;
            int m = b * 12;
            for (int k = 0; k < q.length; k += GeoModel.QUAD_FLOATS) {
                for (int c = 0; c < 4; c++) {
                    int v = k + c * 5;
                    float x = frame[m] * q[v] + frame[m + 1] * q[v + 1] + frame[m + 2] * q[v + 2] + frame[m + 3];
                    float y = frame[m + 4] * q[v] + frame[m + 5] * q[v + 1] + frame[m + 6] * q[v + 2] + frame[m + 7];
                    float z = frame[m + 8] * q[v] + frame[m + 9] * q[v + 1] + frame[m + 10] * q[v + 2] + frame[m + 11];
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        float width = totalQuads == 0 ? 8 : Math.max(maxX - minX, maxZ - minZ);
        return new GeoModel(1, 1, bones, Math.max(1, width), Math.max(1, maxY), new BakedModel(idle, walk));
    }

    private static Clip clip(JsonElement element, int parts) throws GeoParser.InvalidModelException {
        if (element == null || !element.isJsonObject()) return null;
        JsonObject json = element.getAsJsonObject();
        if (!json.has("frames") || !json.get("frames").isJsonArray()) return null;
        JsonArray framesJson = json.getAsJsonArray("frames");
        if (framesJson.size() == 0) return null;
        if (framesJson.size() > MAX_FRAMES) throw new GeoParser.InvalidModelException("too many frames");
        float[][] frames = new float[framesJson.size()][];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = floats(framesJson.get(i), PackLimits.MAX_COORD);
            if (frames[i].length != parts * 12) throw new GeoParser.InvalidModelException("frame size doesn't match parts");
        }
        float ticks = 5;
        if (json.has("ticks_per_frame") && json.get("ticks_per_frame").isJsonPrimitive()) {
            try {
                ticks = json.get("ticks_per_frame").getAsFloat();
            } catch (RuntimeException e) {
                throw new GeoParser.InvalidModelException("bad ticks_per_frame");
            }
            if (!(ticks >= 0.5F && ticks <= 100)) throw new GeoParser.InvalidModelException("bad ticks_per_frame");
        }
        return new Clip(frames, ticks);
    }

    private static float[] floats(JsonElement element, float limit) throws GeoParser.InvalidModelException {
        if (element == null || !element.isJsonArray()) throw new GeoParser.InvalidModelException("expected numbers");
        JsonArray array = element.getAsJsonArray();
        if (array.size() > MAX_QUADS * GeoModel.QUAD_FLOATS) throw new GeoParser.InvalidModelException("too many numbers");
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) {
            JsonElement value = array.get(i);
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw new GeoParser.InvalidModelException("expected numbers");
            float f = value.getAsFloat();
            if (Float.isNaN(f) || Float.isInfinite(f) || Math.abs(f) > limit) throw new GeoParser.InvalidModelException("number out of range");
            out[i] = f;
        }
        return out;
    }

    /** Writes the matrices for this moment into {@code out} (12 floats per part). */
    void sample(float limbSwing, float limbAmount, float age, float[] out) {
        float walkWeight = this.walk == null ? 0.0F : Math.max(0.0F, Math.min(1.0F, limbAmount * 2.5F));
        sampleClip(this.idle, age / this.idle.ticksPerFrame, out, 1.0F, false);
        if (walkWeight > 0) {
            float phase = limbSwing / WALK_PERIOD * this.walk.frames.length;
            sampleClip(this.walk, phase, out, walkWeight, true);
        }
    }

    private static void sampleClip(Clip clip, float position, float[] out, float weight, boolean blend) {
        int n = clip.frames.length;
        float wrapped = position % n;
        if (wrapped < 0) wrapped += n;
        if (Float.isNaN(wrapped)) wrapped = 0;
        int a = Math.min(n - 1, (int) wrapped);
        int b = (a + 1) % n;
        float t = wrapped - a;
        float[] fa = clip.frames[a], fb = clip.frames[b];
        for (int i = 0; i < out.length; i++) {
            float value = fa[i] + (fb[i] - fa[i]) * t;
            out[i] = blend ? out[i] + (value - out[i]) * weight : value;
        }
    }
}
