package io.github.aaronateataco.petsandpals.petpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds the pets in a pack, from file names alone. A pack with a {@code pet.json} manifest
 * at its root lists its pets there; any other zip (a mod's jar, say) is searched for
 * Bedrock/GeckoLib entity models with a texture of the same name. Textures named
 * {@code <model>_<word>.png} become skins (Cobblemon's {@code _shiny}, for example), and
 * {@code <model>.animation.json} supplies animations.
 *
 * <pre>{@code
 * {
 *   "name": "Desert Friends",
 *   "pets": [
 *     { "id": "fennec", "name": "Fennec Fox",
 *       "model": "models/fennec.geo.json", "texture": "textures/fennec.png",
 *       "animation": "animations/fennec.animation.json",
 *       "skins": { "snow": "textures/fennec_snow.png" },
 *       "scale": 1.0, "habitat": "land" }
 *   ]
 * }
 * }</pre>
 */
public final class PetPackParser {
    private PetPackParser() {}

    public static final String MANIFEST = "pet.json";
    public static final String NAMESPACE = "petpack";

    /** Words in a model's path that mean it isn't a mob (armour, items, blocks, berries...). */
    private static final String[] NOT_MOBS = {"armor", "armour", "item", "block", "weapon", "tool", "projectile",
            "particle", "gui", "berries", "poke_ball", "pokeball", "fossil", "/misc/", "effect", "/npcs/"};
    /** Texture suffixes that are layers, not skins. */
    private static final String[] LAYERS = {"glow", "emissive", "overlay", "eyes", "light", "saddle", "armor", "spawn_egg", "icon", "_layer"};

    public static List<PackPetDef> parse(SafePackReader pack, String fileName, List<String> warnings) {
        String packSlug = slug(stripExtension(fileName));
        String packName = stripExtension(fileName);
        List<PackPetDef> pets = new ArrayList<>();
        if (pack.has(MANIFEST)) {
            try {
                JsonObject manifest = GeoParser.parseJson(pack.read(MANIFEST));
                packName = cleanName(GeoParser.stringOr(manifest, "name", packName), packName);
                JsonElement list = manifest.get("pets");
                if (list == null && manifest.has("model")) {
                    JsonArray single = new JsonArray();
                    single.add(manifest);
                    list = single;
                }
                if (list != null && list.isJsonArray()) {
                    Set<String> ids = new HashSet<>();
                    for (JsonElement element : list.getAsJsonArray()) {
                        if (pets.size() >= PackLimits.MAX_PETS_PER_PACK) break;
                        if (!element.isJsonObject()) continue;
                        PackPetDef pet = fromManifest(pack, element.getAsJsonObject(), packSlug, packName, warnings);
                        if (pet != null && ids.add(pet.id)) pets.add(pet);
                    }
                }
            } catch (GeoParser.InvalidModelException e) {
                warnings.add(fileName + ": pet.json can't be read (" + e.getMessage() + ")");
            }
            return pets;
        }
        // index textures and animations by file name once (a big mod has tens of thousands of files)
        Map<String, List<String>> textures = new HashMap<>();
        Map<String, String> animations = new HashMap<>();
        for (String name : pack.names()) {
            String lower = name.toLowerCase(Locale.ROOT);
            String file = lower.substring(lower.lastIndexOf('/') + 1);
            if (lower.endsWith(".png")) {
                textures.computeIfAbsent(file.substring(0, file.length() - 4), k -> new ArrayList<>()).add(name);
            } else if (file.endsWith(".animation.json") || file.endsWith(".animations.json")) {
                String base = file.substring(0, file.indexOf(".animation"));
                animations.putIfAbsent(base, name);
            } else if (lower.contains("/animations/") && file.endsWith(".json")) {
                animations.putIfAbsent(file.substring(0, file.length() - 5), name);
            }
        }
        Set<String> ids = new HashSet<>();
        for (String name : pack.names()) {
            if (pets.size() >= PackLimits.MAX_PETS_PER_PACK) {
                warnings.add(packName + ": only the first " + PackLimits.MAX_PETS_PER_PACK + " pets are listed");
                break;
            }
            if (!isModelPath(name)) continue;
            String base = modelBaseName(name);
            String lowerBase = base.toLowerCase(Locale.ROOT);
            String texture = bestTexture(textures.get(lowerBase));
            if (texture == null) continue;
            Map<String, String> skins = new java.util.TreeMap<>();
            for (Map.Entry<String, List<String>> entry : textures.entrySet()) {
                String key = entry.getKey();
                if (skins.size() >= PackLimits.MAX_SKINS) break;
                if (!key.startsWith(lowerBase + "_") || isLayer(key)) continue;
                String skin = key.substring(lowerBase.length() + 1);
                if (skin.isEmpty() || skin.length() > 24) continue;
                String path = bestTexture(entry.getValue());
                if (path != null) skins.put(slug(skin), path);
            }
            String id = NAMESPACE + ":" + packSlug + "/" + slug(base);
            if (!ids.add(id)) continue;
            pets.add(new PackPetDef(id, prettify(base), packName, pack.path(), name, texture,
                    findAnimation(animations, lowerBase), skins, 0.0F, "land"));
        }
        return pets;
    }

    private static PackPetDef fromManifest(SafePackReader pack, JsonObject json, String packSlug, String packName, List<String> warnings) {
        String model = GeoParser.stringOr(json, "model", null);
        String texture = GeoParser.stringOr(json, "texture", null);
        if (model == null || texture == null) {
            warnings.add(packName + ": a pet needs both \"model\" and \"texture\"");
            return null;
        }
        String rawId = GeoParser.stringOr(json, "id", modelBaseName(model));
        String name = cleanName(GeoParser.stringOr(json, "name", null), prettify(rawId));
        if (!usable(pack, model) || !usable(pack, texture)) {
            warnings.add(packName + ": " + name + " points at a missing or unsafe file");
            return null;
        }
        String animation = GeoParser.stringOr(json, "animation", null);
        if (animation != null && !usable(pack, animation)) animation = null;
        Map<String, String> skins = new LinkedHashMap<>();
        JsonElement skinsJson = json.get("skins");
        if (skinsJson != null && skinsJson.isJsonObject()) {
            for (Map.Entry<String, JsonElement> skin : skinsJson.getAsJsonObject().entrySet()) {
                if (skins.size() >= PackLimits.MAX_SKINS) break;
                if (!skin.getValue().isJsonPrimitive()) continue;
                String path = skin.getValue().getAsString();
                if (usable(pack, path)) skins.put(slug(skin.getKey()), path);
            }
        }
        float scale = 1.0F;
        JsonElement scaleJson = json.get("scale");
        if (scaleJson != null && scaleJson.isJsonPrimitive() && scaleJson.getAsJsonPrimitive().isNumber()) {
            float value = scaleJson.getAsFloat();
            if (value >= 0.1F && value <= 4.0F) scale = value;
        } else if (scaleJson != null && scaleJson.isJsonPrimitive() && "fit".equals(scaleJson.getAsString())) {
            scale = 0.0F; // shrink to companion size, like pets found in mod jars
        }
        String habitat = GeoParser.stringOr(json, "habitat", "land").toLowerCase(Locale.ROOT);
        if (!habitat.equals("sky") && !habitat.equals("sea")) habitat = "land";
        return new PackPetDef(NAMESPACE + ":" + packSlug + "/" + slug(rawId), name, packName, pack.path(),
                model, texture, animation, skins, scale, habitat);
    }

    /** Exact name, then the name without a trailing number (kodama_3), then the longest prefix. */
    static String findAnimation(Map<String, String> animations, String base) {
        String exact = animations.get(base);
        if (exact != null) return exact;
        String trimmed = base.replaceAll("_?\\d+$", "");
        if (!trimmed.equals(base) && animations.containsKey(trimmed)) return animations.get(trimmed);
        String best = null;
        int bestLength = 2;
        for (Map.Entry<String, String> entry : animations.entrySet()) {
            String key = entry.getKey();
            if (key.length() > bestLength && base.startsWith(key)) {
                best = entry.getValue();
                bestLength = key.length();
            }
        }
        return best;
    }

    private static boolean usable(SafePackReader pack, String path) {
        return SafePackReader.isSafeName(path) && pack.has(path);
    }

    private static boolean isLayer(String textureName) {
        for (String word : LAYERS) if (textureName.contains(word)) return true;
        return false;
    }

    /** Of several textures with one name, prefer an entity texture folder. */
    private static String bestTexture(List<String> paths) {
        if (paths == null || paths.isEmpty()) return null;
        for (String path : paths) {
            String lower = path.toLowerCase(Locale.ROOT);
            if (lower.contains("/entity/") || lower.contains("/entities/") || lower.contains("/pokemon/")) return path;
        }
        return paths.get(0);
    }

    static boolean isModelPath(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        boolean model = lower.endsWith(".geo.json") || (lower.startsWith("assets/") && lower.contains("/geo/") && lower.endsWith(".json"));
        if (!model) return false;
        for (String word : NOT_MOBS) if (lower.contains(word)) return false;
        return true;
    }

    static String modelBaseName(String path) {
        String file = path.substring(path.lastIndexOf('/') + 1);
        String lower = file.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".geo.json")) return file.substring(0, file.length() - 9);
        if (lower.endsWith(".json")) return file.substring(0, file.length() - 5);
        return file;
    }

    static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    /** Lowercase id-safe text, at most 48 characters. */
    public static String slug(String text) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            if (out.length() >= 48) break;
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.') out.append(c);
            else out.append('_');
        }
        return out.length() == 0 ? "pet" : out.toString();
    }

    /** Display text with formatting codes and control characters removed, trimmed to a sane length. */
    public static String cleanName(String text, String fallback) {
        if (text == null) return fallback;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length() && out.length() < PackLimits.MAX_NAME_LENGTH; i++) {
            char c = text.charAt(i);
            if (c == '\u00A7') { // a formatting code and the character after it
                i++;
                continue;
            }
            if (Character.isISOControl(c) || Character.getType(c) == Character.FORMAT) continue;
            out.append(c);
        }
        String clean = out.toString().trim();
        return clean.isEmpty() ? fallback : clean;
    }

    static String prettify(String base) {
        String[] words = base.replace('-', '_').split("_");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return cleanName(out.toString(), "Pet");
    }
}
