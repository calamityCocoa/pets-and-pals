package io.github.aaronateataco.petsandpals.petpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Finds the pets in a pack. A pack with a {@code pet.json} manifest at its root lists its
 * pets there; any other zip (a mod's jar, say) is searched for Bedrock/GeckoLib entity models
 * with a matching texture.
 *
 * <pre>{@code
 * {
 *   "name": "Desert Friends",
 *   "pets": [
 *     { "id": "fennec", "name": "Fennec Fox",
 *       "model": "models/fennec.geo.json", "texture": "textures/fennec.png",
 *       "scale": 1.0, "habitat": "land" }
 *   ]
 * }
 * }</pre>
 */
public final class PetPackParser {
    private PetPackParser() {}

    public static final String MANIFEST = "pet.json";
    public static final String NAMESPACE = "petpack";

    /** Words in a model's path that mean it isn't a mob (armour, items, blocks...). */
    private static final String[] NOT_MOBS = {"armor", "armour", "item", "block", "weapon", "tool", "projectile", "particle", "gui"};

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
                    for (JsonElement element : list.getAsJsonArray()) {
                        if (pets.size() >= PackLimits.MAX_PETS_PER_PACK) break;
                        if (!element.isJsonObject()) continue;
                        PackPetDef pet = fromManifest(pack, element.getAsJsonObject(), packSlug, packName, warnings);
                        if (pet != null && !containsId(pets, pet.id)) pets.add(pet);
                    }
                }
            } catch (GeoParser.InvalidModelException e) {
                warnings.add(fileName + ": pet.json can't be read (" + e.getMessage() + ")");
            }
            return pets;
        }
        for (String name : pack.names()) {
            if (pets.size() >= PackLimits.MAX_PETS_PER_PACK) break;
            if (!isModelPath(name)) continue;
            String base = modelBaseName(name);
            String texture = findTexture(pack.names(), base);
            if (texture == null) continue;
            PackPetDef pet = build(pack, name, texture, packSlug + "/" + slug(base), prettify(base), packName, 1.0F, "land", warnings);
            if (pet != null && !containsId(pets, pet.id)) pets.add(pet);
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
        float scale = 1.0F;
        JsonElement scaleJson = json.get("scale");
        if (scaleJson != null && scaleJson.isJsonPrimitive() && scaleJson.getAsJsonPrimitive().isNumber()) {
            float value = scaleJson.getAsFloat();
            if (value >= 0.1F && value <= 4.0F) scale = value;
        }
        String habitat = GeoParser.stringOr(json, "habitat", "land").toLowerCase(Locale.ROOT);
        if (!habitat.equals("sky") && !habitat.equals("sea")) habitat = "land";
        return build(pack, model, texture, packSlug + "/" + slug(rawId), name, packName, scale, habitat, warnings);
    }

    private static PackPetDef build(SafePackReader pack, String modelPath, String texturePath, String idPath, String name,
                                    String packName, float scale, String habitat, List<String> warnings) {
        if (!SafePackReader.isSafeName(modelPath) || !SafePackReader.isSafeName(texturePath)) {
            warnings.add(packName + ": " + name + " points at an unsafe path");
            return null;
        }
        byte[] png = pack.read(texturePath);
        PngInfo info = PngInfo.check(png);
        if (info == null) {
            warnings.add(packName + ": " + texturePath + " isn't a PNG up to " + PackLimits.MAX_TEXTURE_SIZE + "x" + PackLimits.MAX_TEXTURE_SIZE);
            return null;
        }
        byte[] json = pack.read(modelPath);
        if (json == null) {
            warnings.add(packName + ": " + modelPath + " is missing or too large");
            return null;
        }
        try {
            GeoModel model = GeoParser.parse(json, info.width, info.height);
            return new PackPetDef(NAMESPACE + ":" + idPath, name, packName, model, png, scale, habitat);
        } catch (GeoParser.InvalidModelException e) {
            warnings.add(packName + ": " + modelPath + " isn't a usable model (" + e.getMessage() + ")");
            return null;
        }
    }

    private static boolean containsId(List<PackPetDef> pets, String id) {
        for (PackPetDef pet : pets) if (pet.id.equals(id)) return true;
        return false;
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

    /** The texture for a model: same file name, preferring entity texture folders. */
    static String findTexture(List<String> names, String base) {
        String lowerBase = base.toLowerCase(Locale.ROOT);
        String best = null;
        int bestScore = 0;
        for (String name : names) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".png")) continue;
            String file = lower.substring(lower.lastIndexOf('/') + 1, lower.length() - 4);
            int score = 0;
            if (file.equals(lowerBase)) score = 4;
            else if (file.startsWith(lowerBase + "_") || file.startsWith(lowerBase + "-")) score = 2;
            if (score == 0) continue;
            if (lower.contains("/entity/") || lower.contains("/entities/")) score += 2;
            if (lower.contains("_glow") || lower.contains("_emissive") || lower.contains("_overlay")) score -= 3;
            if (score > bestScore) {
                bestScore = score;
                best = name;
            }
        }
        return best;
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
