package io.github.aaronateataco.petsandpals.petpack;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

/**
 * Turns Bedrock / GeckoLib geometry JSON ({@code *.geo.json}, as Blockbench exports it) into a
 * {@link GeoModel}. Both the current {@code "minecraft:geometry"} layout and the old
 * {@code "geometry.name"} layout are read. Every number is checked: anything not finite or
 * past {@link PackLimits} makes the whole model invalid.
 */
public final class GeoParser {
    private GeoParser() {}

    /** Thrown for anything that isn't a model this parser accepts. */
    public static final class InvalidModelException extends Exception {
        public InvalidModelException(String message) {
            super(message);
        }
    }

    public static GeoModel parse(byte[] json) throws InvalidModelException {
        return parse(json, -1, -1);
    }

    /** @param fallbackWidth texture size to use if the model doesn't state one (or -1) */
    public static GeoModel parse(byte[] json, int fallbackWidth, int fallbackHeight) throws InvalidModelException {
        JsonObject root = parseJson(json);
        if (BakedModel.isBaked(root)) return BakedModel.parse(root);
        JsonObject geometry = null;
        int texW = fallbackWidth, texH = fallbackHeight;
        if (root.has("minecraft:geometry") && root.get("minecraft:geometry").isJsonArray()) {
            JsonArray all = root.getAsJsonArray("minecraft:geometry");
            if (all.size() == 0 || !all.get(0).isJsonObject()) throw new InvalidModelException("no geometry");
            geometry = all.get(0).getAsJsonObject();
            if (geometry.has("description") && geometry.get("description").isJsonObject()) {
                JsonObject description = geometry.getAsJsonObject("description");
                texW = intOr(description, "texture_width", texW);
                texH = intOr(description, "texture_height", texH);
            }
        } else {
            for (Entry<String, JsonElement> entry : root.entrySet()) {
                if (entry.getKey().startsWith("geometry.") && entry.getValue().isJsonObject()) {
                    geometry = entry.getValue().getAsJsonObject();
                    texW = intOr(geometry, "texturewidth", texW);
                    texH = intOr(geometry, "textureheight", texH);
                    break;
                }
            }
        }
        if (geometry == null) throw new InvalidModelException("not a geometry file");
        if (texW <= 0) texW = 64;
        if (texH <= 0) texH = 64;
        if (texW > 4096 || texH > 4096) throw new InvalidModelException("texture size out of range");
        if (!geometry.has("bones") || !geometry.get("bones").isJsonArray()) throw new InvalidModelException("no bones");
        return buildModel(geometry.getAsJsonArray("bones"), texW, texH);
    }

    static JsonObject parseJson(byte[] json) throws InvalidModelException {
        if (json == null || json.length > PackLimits.MAX_JSON_BYTES) throw new InvalidModelException("too large");
        if (!depthWithinLimit(json, PackLimits.MAX_JSON_DEPTH)) throw new InvalidModelException("nested too deeply");
        try {
            JsonElement element = new Gson().fromJson(new String(json, StandardCharsets.UTF_8), JsonElement.class);
            if (element == null || !element.isJsonObject()) throw new InvalidModelException("not a JSON object");
            return element.getAsJsonObject();
        } catch (RuntimeException e) {
            throw new InvalidModelException("bad JSON");
        }
    }

    /** Counts bracket nesting outside strings, so a hostile file can't overflow the parser's stack. */
    static boolean depthWithinLimit(byte[] json, int limit) {
        int depth = 0;
        boolean inString = false, escaped = false;
        for (byte b : json) {
            if (inString) {
                if (escaped) escaped = false;
                else if (b == '\\') escaped = true;
                else if (b == '"') inString = false;
            } else if (b == '"') {
                inString = true;
            } else if (b == '{' || b == '[') {
                if (++depth > limit) return false;
            } else if (b == '}' || b == ']') {
                depth--;
            }
        }
        return true;
    }

    private static final class RawBone {
        String name;
        String parent;
        JsonObject json;
    }

    private static GeoModel buildModel(JsonArray bonesJson, int texW, int texH) throws InvalidModelException {
        if (bonesJson.size() > PackLimits.MAX_BONES) throw new InvalidModelException("too many bones");
        List<RawBone> raw = new ArrayList<>();
        Map<String, RawBone> byName = new HashMap<>();
        for (JsonElement element : bonesJson) {
            if (!element.isJsonObject()) continue;
            RawBone bone = new RawBone();
            bone.json = element.getAsJsonObject();
            bone.name = stringOr(bone.json, "name", "bone" + raw.size());
            bone.parent = stringOr(bone.json, "parent", null);
            if (byName.containsKey(bone.name)) continue;
            byName.put(bone.name, bone);
            raw.add(bone);
        }
        // parents first; a missing parent or a cycle makes the bone a root
        List<RawBone> ordered = new ArrayList<>();
        Map<String, Integer> index = new HashMap<>();
        boolean progress = true;
        while (ordered.size() < raw.size() && progress) {
            progress = false;
            for (RawBone bone : raw) {
                if (index.containsKey(bone.name)) continue;
                boolean parentReady = bone.parent == null || !byName.containsKey(bone.parent) || index.containsKey(bone.parent);
                if (parentReady) {
                    index.put(bone.name, ordered.size());
                    ordered.add(bone);
                    progress = true;
                }
            }
        }
        for (RawBone bone : raw) { // cycles
            if (!index.containsKey(bone.name)) {
                bone.parent = null;
                index.put(bone.name, ordered.size());
                ordered.add(bone);
            }
        }

        float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        int cubes = 0;
        List<GeoModel.Bone> bones = new ArrayList<>();
        for (RawBone bone : ordered) {
            int parent = bone.parent != null && index.containsKey(bone.parent) ? index.get(bone.parent) : -1;
            float[] pivot = toGl(vec(bone.json, "pivot", 0.0F, PackLimits.MAX_COORD));
            float[] rotation = glRotation(vec(bone.json, "rotation", 0.0F, 360.0F * 4));
            boolean mirror = boolOr(bone.json, "mirror", false);
            List<float[]> quads = new ArrayList<>();
            if (!boolOr(bone.json, "neverRender", false) && bone.json.has("cubes") && bone.json.get("cubes").isJsonArray()) {
                for (JsonElement cube : bone.json.getAsJsonArray("cubes")) {
                    if (!cube.isJsonObject()) continue;
                    if (++cubes > PackLimits.MAX_CUBES) throw new InvalidModelException("too many cubes");
                    addCube(cube.getAsJsonObject(), mirror, quads, bounds);
                }
            }
            float[] flat = new float[quads.size() * GeoModel.QUAD_FLOATS];
            for (int i = 0; i < quads.size(); i++) {
                System.arraycopy(quads.get(i), 0, flat, i * GeoModel.QUAD_FLOATS, GeoModel.QUAD_FLOATS);
            }
            bones.add(new GeoModel.Bone(bone.name, parent, pivot, rotation, flat));
        }
        if (cubes == 0) throw new InvalidModelException("model has no cubes");
        float width = Math.max(bounds[3] - bounds[0], bounds[5] - bounds[2]);
        float height = bounds[4] - bounds[1];
        return new GeoModel(texW, texH, bones, width, height);
    }

    // face directions in GeckoLib space: normal, texture "up", texture "right"
    private static final float[][][] FACES = {
            {{0, 0, -1}, {0, 1, 0}, {-1, 0, 0}}, // 0 north (the front)
            {{0, 0, 1}, {0, 1, 0}, {1, 0, 0}},   // 1 south
            {{1, 0, 0}, {0, 1, 0}, {0, 0, -1}},  // 2 Bedrock west: the mob's right side
            {{-1, 0, 0}, {0, 1, 0}, {0, 0, 1}},  // 3 Bedrock east: the mob's left side
            {{0, 1, 0}, {0, 0, 1}, {-1, 0, 0}},  // 4 up
            {{0, -1, 0}, {0, 0, -1}, {-1, 0, 0}}, // 5 down
    };
    private static final String[] FACE_NAMES = {"north", "south", "west", "east", "up", "down"};

    private static void addCube(JsonObject cube, boolean boneMirror, List<float[]> quads, float[] bounds) throws InvalidModelException {
        float[] origin = vec(cube, "origin", 0.0F, PackLimits.MAX_COORD);
        float[] size = vec(cube, "size", 0.0F, PackLimits.MAX_CUBE_SIZE);
        float inflate = finite(floatOr(cube, "inflate", 0.0F), 64.0F);
        boolean mirror = boolOr(cube, "mirror", boneMirror);
        // GeckoLib space mirrors X
        float x0 = -(origin[0] + size[0]) - inflate, x1 = -origin[0] + inflate;
        float y0 = origin[1] - inflate, y1 = origin[1] + size[1] + inflate;
        float z0 = origin[2] - inflate, z1 = origin[2] + size[2] + inflate;
        float[] center = {(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2};
        float[] half = {(x1 - x0) / 2, (y1 - y0) / 2, (z1 - z0) / 2};

        boolean rotated = cube.has("rotation");
        float[] rotation = rotated ? glRotation(vec(cube, "rotation", 0.0F, 360.0F * 4)) : null;
        float[] pivot = cube.has("pivot") ? toGl(vec(cube, "pivot", 0.0F, PackLimits.MAX_COORD)) : center;

        float[][] regions = new float[6][];
        JsonElement uv = cube.get("uv");
        if (uv != null && uv.isJsonObject()) {
            JsonObject perFace = uv.getAsJsonObject();
            for (int f = 0; f < 6; f++) {
                JsonElement face = perFace.get(FACE_NAMES[f]);
                if (face == null || !face.isJsonObject()) continue;
                float[] start = vec2(face.getAsJsonObject(), "uv");
                float[] faceSize = vec2(face.getAsJsonObject(), "uv_size");
                if (start == null || faceSize == null) continue;
                regions[f] = new float[]{start[0], start[1], faceSize[0], faceSize[1]};
            }
        } else {
            float[] start = uv != null && uv.isJsonArray() ? vec2Of(uv.getAsJsonArray()) : new float[]{0, 0};
            if (start == null) start = new float[]{0, 0};
            float u = start[0], v = start[1];
            float w = (float) Math.floor(size[0]), h = (float) Math.floor(size[1]), d = (float) Math.floor(size[2]);
            regions[0] = new float[]{u + d, v + d, w, h};
            regions[1] = new float[]{u + d + w + d, v + d, w, h};
            regions[2] = new float[]{u, v + d, d, h};
            regions[3] = new float[]{u + d + w, v + d, d, h};
            regions[4] = new float[]{u + d, v, w, d};
            regions[5] = new float[]{u + d + w, v, w, d};
            if (mirror) {
                float[] right = regions[2];
                regions[2] = regions[3];
                regions[3] = right;
                for (float[] region : regions) {
                    region[0] += region[2];
                    region[2] = -region[2];
                }
            }
        }

        for (int f = 0; f < 6; f++) {
            float[] region = regions[f];
            if (region == null) continue;
            float[] n = FACES[f][0], up = FACES[f][1], right = FACES[f][2];
            float hn = extent(n, half), hu = extent(up, half), hr = extent(right, half);
            float[] quad = new float[GeoModel.QUAD_FLOATS];
            // bottom-left, bottom-right, top-right, top-left as seen from outside
            int[][] signs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (int c = 0; c < 4; c++) {
                float sr = signs[c][0], su = signs[c][1];
                float[] p = new float[3];
                for (int a = 0; a < 3; a++) {
                    p[a] = center[a] + n[a] * hn + right[a] * sr * hr + up[a] * su * hu;
                }
                if (rotated) p = rotateAround(p, pivot, rotation);
                quad[c * 5] = p[0];
                quad[c * 5 + 1] = p[1];
                quad[c * 5 + 2] = p[2];
                quad[c * 5 + 3] = region[0] + (sr > 0 ? region[2] : 0);
                quad[c * 5 + 4] = region[1] + (su > 0 ? 0 : region[3]);
                for (int a = 0; a < 3; a++) {
                    bounds[a] = Math.min(bounds[a], p[a]);
                    bounds[a + 3] = Math.max(bounds[a + 3], p[a]);
                }
            }
            float[] normal = rotated ? rotate(n.clone(), rotation) : n;
            quad[20] = normal[0];
            quad[21] = normal[1];
            quad[22] = normal[2];
            quads.add(quad);
        }
    }

    private static float extent(float[] axis, float[] half) {
        return Math.abs(axis[0]) * half[0] + Math.abs(axis[1]) * half[1] + Math.abs(axis[2]) * half[2];
    }

    /** Bedrock position to GeckoLib space. */
    private static float[] toGl(float[] v) {
        return new float[]{-v[0], v[1], v[2]};
    }

    /** Bedrock rotation in degrees to GeckoLib radians (X and Y flip with the mirrored X). */
    private static float[] glRotation(float[] degrees) {
        float k = (float) (Math.PI / 180.0);
        return new float[]{-degrees[0] * k, -degrees[1] * k, degrees[2] * k};
    }

    private static float[] rotateAround(float[] p, float[] pivot, float[] rotation) {
        float[] local = {p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]};
        float[] r = rotate(local, rotation);
        return new float[]{r[0] + pivot[0], r[1] + pivot[1], r[2] + pivot[2]};
    }

    /** Applies X, then Y, then Z rotation, the same as a PoseStack rotated Z, Y, X. */
    public static float[] rotate(float[] v, float[] rotation) {
        float x = v[0], y = v[1], z = v[2];
        float c = (float) Math.cos(rotation[0]), s = (float) Math.sin(rotation[0]);
        float y1 = y * c - z * s, z1 = y * s + z * c;
        y = y1;
        z = z1;
        c = (float) Math.cos(rotation[1]);
        s = (float) Math.sin(rotation[1]);
        float x2 = x * c + z * s, z2 = -x * s + z * c;
        x = x2;
        z = z2;
        c = (float) Math.cos(rotation[2]);
        s = (float) Math.sin(rotation[2]);
        float x3 = x * c - y * s, y3 = x * s + y * c;
        return new float[]{x3, y3, z};
    }

    private static float[] vec(JsonObject json, String key, float fallback, float max) throws InvalidModelException {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonArray()) return new float[]{fallback, fallback, fallback};
        JsonArray array = element.getAsJsonArray();
        if (array.size() < 3) throw new InvalidModelException(key + " needs 3 numbers");
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) out[i] = finite(number(array.get(i)), max);
        return out;
    }

    private static float[] vec2(JsonObject json, String key) throws InvalidModelException {
        JsonElement element = json.get(key);
        return element != null && element.isJsonArray() ? vec2Of(element.getAsJsonArray()) : null;
    }

    private static float[] vec2Of(JsonArray array) throws InvalidModelException {
        if (array.size() < 2) return null;
        return new float[]{finite(number(array.get(0)), 8192.0F), finite(number(array.get(1)), 8192.0F)};
    }

    private static float number(JsonElement element) throws InvalidModelException {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new InvalidModelException("expected a number");
        }
        return element.getAsFloat();
    }

    private static float finite(float value, float max) throws InvalidModelException {
        if (Float.isNaN(value) || Float.isInfinite(value) || Math.abs(value) > max) throw new InvalidModelException("number out of range");
        return value;
    }

    private static float floatOr(JsonObject json, String key, float fallback) throws InvalidModelException {
        JsonElement element = json.get(key);
        return element == null ? fallback : number(element);
    }

    static int intOr(JsonObject json, String key, int fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) return fallback;
        double value = element.getAsDouble();
        return value >= 1 && value <= 8192 ? (int) value : fallback;
    }

    static String stringOr(JsonObject json, String key, String fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) return fallback;
        String value = element.getAsString();
        return value.length() > 128 ? value.substring(0, 128) : value;
    }

    static boolean boolOr(JsonObject json, String key, boolean fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) return fallback;
        return element.getAsBoolean();
    }
}
