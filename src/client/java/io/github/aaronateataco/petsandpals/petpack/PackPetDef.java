package io.github.aaronateataco.petsandpals.petpack;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One pet found in a pack. Packs are indexed by file name only; the model, textures and
 * animations are read and validated the first time the pet is needed ({@link #load}), so a
 * pack with a thousand pets (Cobblemon's jar, say) costs almost nothing until one is used.
 */
public final class PackPetDef {
    /** Species id, {@code petpack:<pack>/<pet>}. */
    public final String id;
    public final String displayName;
    public final String packName;
    public final Path file;
    public final String modelPath;
    public final String texturePath;
    /** May be null. */
    public final String animationPath;
    /** Skin name to texture path, in order. */
    public final Map<String, String> skins;
    /** Scale from the manifest; 0 means "fit": shrink big models to pet size. */
    public final float scale;
    /** "land", "sky" or "sea". */
    public final String habitat;

    private volatile Loaded loaded;
    private volatile String failure;

    /** The validated data, once read. */
    public static final class Loaded {
        public final GeoModel model;
        /** PNG bytes, already checked by {@link PngInfo}. */
        public final byte[] texture;
        public final Map<String, byte[]> skinTextures;
        /** May be null. */
        public final PackAnimations animations;

        Loaded(GeoModel model, byte[] texture, Map<String, byte[]> skinTextures, PackAnimations animations) {
            this.model = model;
            this.texture = texture;
            this.skinTextures = skinTextures;
            this.animations = animations;
        }
    }

    PackPetDef(String id, String displayName, String packName, Path file, String modelPath, String texturePath,
               String animationPath, Map<String, String> skins, float scale, String habitat) {
        this.id = id;
        this.displayName = displayName;
        this.packName = packName;
        this.file = file;
        this.modelPath = modelPath;
        this.texturePath = texturePath;
        this.animationPath = animationPath;
        this.skins = Collections.unmodifiableMap(skins);
        this.scale = scale;
        this.habitat = habitat;
    }

    public List<String> skinNames() {
        return new ArrayList<>(this.skins.keySet());
    }

    /** Why loading failed, or null. */
    public String failure() {
        return this.failure;
    }

    /** The data if already loaded, without reading anything. */
    public Loaded loadedOrNull() {
        return this.loaded;
    }

    /** Reads and validates the pet's files once; null if they can't be used (see {@link #failure}). */
    public Loaded load() {
        Loaded current = this.loaded;
        if (current != null || this.failure != null) return current;
        synchronized (this) {
            if (this.loaded != null || this.failure != null) return this.loaded;
            try (SafePackReader pack = SafePackReader.open(this.file)) {
                byte[] png = pack.read(this.texturePath);
                PngInfo info = PngInfo.check(png);
                if (info == null) {
                    this.failure = this.texturePath + " isn't a PNG up to " + PackLimits.MAX_TEXTURE_SIZE + "x" + PackLimits.MAX_TEXTURE_SIZE;
                    return null;
                }
                byte[] json = pack.read(this.modelPath);
                if (json == null) {
                    this.failure = this.modelPath + " is missing or too large";
                    return null;
                }
                GeoModel model = GeoParser.parse(json, info.width, info.height);
                Map<String, byte[]> skinTextures = new LinkedHashMap<>();
                for (Map.Entry<String, String> skin : this.skins.entrySet()) {
                    byte[] bytes = pack.read(skin.getValue());
                    if (PngInfo.check(bytes) != null) skinTextures.put(skin.getKey(), bytes);
                }
                PackAnimations animations = null;
                if (this.animationPath != null) {
                    byte[] animationJson = pack.read(this.animationPath);
                    if (animationJson != null) animations = PackAnimations.parse(animationJson);
                }
                this.loaded = new Loaded(model, png, skinTextures, animations);
                return this.loaded;
            } catch (GeoParser.InvalidModelException e) {
                this.failure = this.modelPath + " isn't a usable model (" + e.getMessage() + ")";
            } catch (Exception e) {
                this.failure = "pack can't be read (" + e.getClass().getSimpleName() + ")";
            }
            return null;
        }
    }

    /** Tallest a "fit" pet may stand, and widest, in blocks: a companion, not a boss. */
    static final float FIT_HEIGHT = 1.4F, FIT_WIDTH = 1.2F;

    /** The scale to draw the pet at: the manifest's, or for "fit" pets small enough to be a companion. */
    public float renderScale(Loaded data) {
        if (this.scale > 0) return this.scale;
        float height = data.model.height / 16.0F, width = data.model.width / 16.0F;
        float fit = 1.0F;
        if (height > FIT_HEIGHT) fit = FIT_HEIGHT / height;
        if (width * fit > FIT_WIDTH) fit = FIT_WIDTH / width;
        return Math.max(0.1F, fit);
    }

    /** Hitbox width in blocks (loads the pet). */
    public float hitboxWidth() {
        Loaded data = load();
        return data == null ? 0.6F : clamp(data.model.width / 16.0F * renderScale(data), 0.2F, 3.0F);
    }

    /** Hitbox height in blocks (loads the pet). */
    public float hitboxHeight() {
        Loaded data = load();
        return data == null ? 0.8F : clamp(data.model.height / 16.0F * renderScale(data), 0.2F, 4.0F);
    }

    private static float clamp(float value, float min, float max) {
        return Float.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
