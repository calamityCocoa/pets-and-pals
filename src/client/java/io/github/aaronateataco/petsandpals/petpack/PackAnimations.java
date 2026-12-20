package io.github.aaronateataco.petsandpals.petpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bedrock / GeckoLib animations ({@code *.animation.json}) for a pack pet: keyframed or
 * {@link Molang} bone rotations and positions. Only data is read; Molang is the safe
 * arithmetic subset in {@link Molang}. Pets&Pals plays a walk animation while the pet moves
 * and an idle one while it stands.
 */
public final class PackAnimations {
    private static final int MAX_ANIMATIONS = 96;
    private static final int MAX_KEYFRAMES = 256;
    private static final int MAX_EXPRESSIONS = 30_000;

    /** One channel (rotation or position) of one bone: keyframes, or one constant/Molang value. */
    static final class Channel {
        final float[] times;
        final Molang.Expr[][] values; // [keyframe][xyz]

        Channel(float[] times, Molang.Expr[][] values) {
            this.times = times;
            this.values = values;
        }

        void eval(float t, Molang.Context context, float[] out) {
            if (this.times.length == 1 || t <= this.times[0]) {
                read(0, context, out);
                return;
            }
            int last = this.times.length - 1;
            if (t >= this.times[last]) {
                read(last, context, out);
                return;
            }
            int i = 0;
            while (i < last && this.times[i + 1] < t) i++;
            float span = this.times[i + 1] - this.times[i];
            float f = span <= 0 ? 0 : (t - this.times[i]) / span;
            float ax = this.values[i][0].eval(context), ay = this.values[i][1].eval(context), az = this.values[i][2].eval(context);
            float bx = this.values[i + 1][0].eval(context), by = this.values[i + 1][1].eval(context), bz = this.values[i + 1][2].eval(context);
            out[0] = ax + (bx - ax) * f;
            out[1] = ay + (by - ay) * f;
            out[2] = az + (bz - az) * f;
        }

        private void read(int index, Molang.Context context, float[] out) {
            out[0] = this.values[index][0].eval(context);
            out[1] = this.values[index][1].eval(context);
            out[2] = this.values[index][2].eval(context);
        }
    }

    public static final class Animation {
        public final String name;
        final float length;
        final Map<String, Channel> rotation = new HashMap<>();
        final Map<String, Channel> position = new HashMap<>();

        Animation(String name, float length) {
            this.name = name;
            this.length = length;
        }
    }

    public final List<Animation> animations;

    private PackAnimations(List<Animation> animations) {
        this.animations = animations;
    }

    /** Parses an animation file. Broken animations are skipped; a broken file gives null. */
    public static PackAnimations parse(byte[] json) {
        try {
            JsonObject root = GeoParser.parseJson(json);
            JsonElement all = root.get("animations");
            if (all == null || !all.isJsonObject()) return null;
            int[] budget = {MAX_EXPRESSIONS};
            List<Animation> list = new ArrayList<>();
            for (Map.Entry<String, JsonElement> entry : all.getAsJsonObject().entrySet()) {
                if (list.size() >= MAX_ANIMATIONS) break;
                if (!entry.getValue().isJsonObject()) continue;
                try {
                    list.add(animation(entry.getKey(), entry.getValue().getAsJsonObject(), budget));
                } catch (Molang.InvalidExpressionException | RuntimeException e) {
                    // skip just this animation
                }
            }
            return list.isEmpty() ? null : new PackAnimations(list);
        } catch (GeoParser.InvalidModelException e) {
            return null;
        }
    }

    private static Animation animation(String name, JsonObject json, int[] budget) throws Molang.InvalidExpressionException {
        float length = 0.0F;
        JsonElement lengthJson = json.get("animation_length");
        if (lengthJson != null && lengthJson.isJsonPrimitive() && lengthJson.getAsJsonPrimitive().isNumber()) {
            length = Math.max(0.0F, Math.min(600.0F, lengthJson.getAsFloat()));
        }
        Animation animation = new Animation(name.length() > 128 ? name.substring(0, 128) : name, length);
        JsonElement bones = json.get("bones");
        if (bones == null || !bones.isJsonObject()) return animation;
        float maxTime = 0.0F;
        int boneCount = 0;
        for (Map.Entry<String, JsonElement> bone : bones.getAsJsonObject().entrySet()) {
            if (++boneCount > PackLimits.MAX_BONES || !bone.getValue().isJsonObject()) continue;
            JsonObject channels = bone.getValue().getAsJsonObject();
            Channel rotation = channel(channels.get("rotation"), budget);
            Channel position = channel(channels.get("position"), budget);
            if (rotation != null) {
                animation.rotation.put(bone.getKey(), rotation);
                maxTime = Math.max(maxTime, rotation.times[rotation.times.length - 1]);
            }
            if (position != null) {
                animation.position.put(bone.getKey(), position);
                maxTime = Math.max(maxTime, position.times[position.times.length - 1]);
            }
        }
        return animation.length > 0 ? animation : copyWithLength(animation, maxTime);
    }

    private static Animation copyWithLength(Animation source, float length) {
        Animation copy = new Animation(source.name, length);
        copy.rotation.putAll(source.rotation);
        copy.position.putAll(source.position);
        return copy;
    }

    private static Channel channel(JsonElement json, int[] budget) throws Molang.InvalidExpressionException {
        if (json == null || json.isJsonNull()) return null;
        if (json.isJsonObject()) {
            JsonObject frames = json.getAsJsonObject();
            List<float[]> order = new ArrayList<>();
            List<Molang.Expr[]> values = new ArrayList<>();
            for (Map.Entry<String, JsonElement> frame : frames.entrySet()) {
                if (order.size() >= MAX_KEYFRAMES) break;
                float time;
                try {
                    time = Float.parseFloat(frame.getKey());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (!(time >= 0 && time <= 600)) continue;
                JsonElement value = frame.getValue();
                if (value.isJsonObject()) { // {"pre": [...], "post": [...], "lerp_mode": ...}
                    JsonObject keyframe = value.getAsJsonObject();
                    value = keyframe.has("post") ? keyframe.get("post") : keyframe.get("pre");
                    if (value == null) continue;
                }
                Molang.Expr[] xyz = vector(value, budget);
                if (xyz == null) continue;
                order.add(new float[]{time, values.size()});
                values.add(xyz);
            }
            if (order.isEmpty()) return null;
            order.sort((a, b) -> Float.compare(a[0], b[0]));
            float[] times = new float[order.size()];
            Molang.Expr[][] sorted = new Molang.Expr[order.size()][];
            for (int i = 0; i < order.size(); i++) {
                times[i] = order.get(i)[0];
                sorted[i] = values.get((int) order.get(i)[1]);
            }
            return new Channel(times, sorted);
        }
        Molang.Expr[] xyz = vector(json, budget);
        return xyz == null ? null : new Channel(new float[]{0.0F}, new Molang.Expr[][]{xyz});
    }

    private static Molang.Expr[] vector(JsonElement json, int[] budget) throws Molang.InvalidExpressionException {
        if (json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();
            if (array.size() < 3) return null;
            return new Molang.Expr[]{scalar(array.get(0), budget), scalar(array.get(1), budget), scalar(array.get(2), budget)};
        }
        if (json.isJsonPrimitive()) {
            Molang.Expr value = scalar(json, budget);
            return new Molang.Expr[]{value, value, value};
        }
        return null;
    }

    private static Molang.Expr scalar(JsonElement json, int[] budget) throws Molang.InvalidExpressionException {
        if (--budget[0] < 0) throw new Molang.InvalidExpressionException("too many values");
        if (!json.isJsonPrimitive()) return Molang.constant(0.0F);
        if (json.getAsJsonPrimitive().isNumber()) {
            float value = json.getAsFloat();
            return Molang.constant(Float.isFinite(value) && Math.abs(value) < 100_000 ? value : 0.0F);
        }
        if (json.getAsJsonPrimitive().isString()) return Molang.parse(json.getAsString());
        return Molang.constant(0.0F);
    }

    /** The animation to play while walking (or flying/swimming), or null. */
    public Animation walk(String habitat) {
        String[] preferred = "sky".equals(habitat) ? new String[]{"fly", "walk", "move"}
                : "sea".equals(habitat) ? new String[]{"swim", "walk", "move"} : new String[]{"ground_walk", "walk", "move", "run"};
        return find(preferred);
    }

    /** The animation to play while standing still, or null. */
    public Animation idle(String habitat) {
        String[] preferred = "sky".equals(habitat) ? new String[]{"air_idle", "hover", "idle"}
                : "sea".equals(habitat) ? new String[]{"water_idle", "idle"} : new String[]{"ground_idle", "idle"};
        return find(preferred);
    }

    private Animation find(String[] words) {
        for (String word : words) {
            for (Animation animation : this.animations) {
                String lower = animation.name.toLowerCase(Locale.ROOT);
                if (lower.contains(word) && !lower.contains("sleep") && !lower.contains("battle")) return animation;
            }
        }
        return null;
    }

    /**
     * Adds {@code animation} at {@code seconds} to the per-bone rotation (radians, GeckoLib
     * space) and position (pixels) arrays, 3 floats per bone of {@code model}.
     */
    public static void apply(Animation animation, GeoModel model, float seconds, float lifeTicks, float weight,
                             float[] rotation, float[] position) {
        if (animation == null || weight <= 0.0F) return;
        float t = animation.length > 0 ? seconds % animation.length : seconds;
        Molang.Context context = new Molang.Context();
        context.animTime = t;
        context.lifeTime = lifeTicks / 20.0F;
        float[] value = new float[3];
        float k = (float) (Math.PI / 180.0) * weight;
        for (int i = 0; i < model.bones.size(); i++) {
            String name = model.bones.get(i).name;
            Channel rot = animation.rotation.get(name);
            if (rot != null) {
                rot.eval(t, context, value);
                rotation[i * 3] += -value[0] * k;
                rotation[i * 3 + 1] += -value[1] * k;
                rotation[i * 3 + 2] += value[2] * k;
            }
            Channel pos = animation.position.get(name);
            if (pos != null) {
                pos.eval(t, context, value);
                position[i * 3] += -value[0] * weight;
                position[i * 3 + 1] += value[1] * weight;
                position[i * 3 + 2] += value[2] * weight;
            }
        }
    }
}
