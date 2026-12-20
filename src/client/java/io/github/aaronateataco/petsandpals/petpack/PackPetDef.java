package io.github.aaronateataco.petsandpals.petpack;

/** One pet found in a pack: its model, texture bytes and settings, all validated. */
public final class PackPetDef {
    /** Species id, {@code petpack:<pack>/<pet>}. */
    public final String id;
    public final String displayName;
    public final String packName;
    public final GeoModel model;
    /** PNG bytes, already checked by {@link PngInfo}. */
    public final byte[] texture;
    public final float scale;
    /** "land", "sky" or "sea". */
    public final String habitat;

    PackPetDef(String id, String displayName, String packName, GeoModel model, byte[] texture, float scale, String habitat) {
        this.id = id;
        this.displayName = displayName;
        this.packName = packName;
        this.model = model;
        this.texture = texture;
        this.scale = scale;
        this.habitat = habitat;
    }

    /** Hitbox width in blocks. */
    public float hitboxWidth() {
        return clamp(this.model.width / 16.0F * this.scale, 0.2F, 3.0F);
    }

    /** Hitbox height in blocks. */
    public float hitboxHeight() {
        return clamp(this.model.height / 16.0F * this.scale, 0.2F, 4.0F);
    }

    private static float clamp(float value, float min, float max) {
        return Float.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
