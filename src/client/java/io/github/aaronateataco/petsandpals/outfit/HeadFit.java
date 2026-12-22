package io.github.aaronateataco.petsandpals.outfit;

import java.util.HashMap;
import java.util.Map;

/**
 * How outfits sit on one kind of pet, relative to the box its head is made of. Everything is in
 * model pixels the way Minecraft models use them: y grows downwards and the nose points to -z.
 */
public final class HeadFit {

    /** The head's box, in the space of the model part that owns it. */
    public static final class Head {
        public final float x0, y0, z0, x1, y1, z1;

        public Head(float x0, float y0, float z0, float x1, float y1, float z1) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
        }
    }

    /** Where the hat goes: moved from the middle of the head's top, and its size next to the head's width. */
    final float hatY, hatZ, hatSize;
    /** Upright pets (chicken, parrot, golem) wear neck things under the head, the others behind it. */
    final boolean upright;
    /** How far neck things stand out sideways, and move down the neck (away from the head). */
    final float neckGrow, neckMove;

    private HeadFit(float hatY, float hatZ, float hatSize, boolean upright, float neckGrow, float neckMove) {
        this.hatY = hatY;
        this.hatZ = hatZ;
        this.hatSize = hatSize;
        this.upright = upright;
        this.neckGrow = neckGrow;
        this.neckMove = neckMove;
    }

    private static final Map<String, HeadFit> FITS = new HashMap<>();

    static {
        FITS.put("fox", new HeadFit(0.0F, 0.5F, 0.85F, false, 0.3F, 1.0F));
        FITS.put("cat", new HeadFit(0.0F, 0.0F, 1.0F, false, 0.4F, 0.6F));
        FITS.put("bee", new HeadFit(0.0F, -2.5F, 0.85F, false, 0.35F, -6.0F));
        FITS.put("coppergolem", new HeadFit(0.0F, 0.0F, 1.0F, true, 0.4F, 0.6F));
        FITS.put("wolf", new HeadFit(0.0F, 0.0F, 1.0F, false, 1.2F, 0.4F));
        FITS.put("rabbit", new HeadFit(0.0F, -0.6F, 0.9F, false, 0.4F, 0.6F));
        FITS.put("parrot", new HeadFit(-1.0F, -0.8F, 1.7F, true, 0.6F, 0.8F));
        FITS.put("axolotl", new HeadFit(0.0F, -0.6F, 0.7F, false, 0.35F, 0.6F));
        FITS.put("chicken", new HeadFit(0.0F, 0.0F, 1.1F, true, 1.1F, -0.6F));
        FITS.put("panda", new HeadFit(0.0F, 0.0F, 0.75F, false, 0.6F, 0.8F));
    }

    /** The fit for a species ("copper_golem", "clientwolf"...), or null if outfits don't fit it yet. */
    public static HeadFit of(String species) {
        return species == null ? null : FITS.get(key(species));
    }

    /** "copper_golem", "copper golem" and "clientcoppergolem" are all "coppergolem". */
    public static String key(String species) {
        String key = species.toLowerCase(java.util.Locale.ROOT).replace("_", "").replace(" ", "");
        return key.startsWith("client") ? key.substring("client".length()) : key;
    }
}
