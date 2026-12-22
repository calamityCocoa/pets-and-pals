package io.github.aaronateataco.petsandpals.outfit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns an outfit into little textured boxes around a pet's head. The textures are the game's own
 * blocks (wool, hay, gold), so outfits follow resource packs and nothing is shipped with the mod.
 */
public final class OutfitMesh {

    /** Floats per vertex: x, y, z (in blocks), u, v, and the normal. */
    public static final int VERTEX_FLOATS = 8;

    /** Block texture name ("red_wool") to its vertices, four per face. */
    private final Map<String, List<Float>> quads = new LinkedHashMap<>();

    // where the next box goes: its origin and pixel size. Boxes are written with y up, as you'd build them
    private float originX, originY, originZ, unit;

    private OutfitMesh() {
    }

    /** Vertices by block texture name. */
    public static Map<String, float[]> build(Outfit outfit, HeadFit fit, HeadFit.Head head) {
        OutfitMesh mesh = new OutfitMesh();
        float width = head.x1 - head.x0;
        float middle = (head.x0 + head.x1) / 2.0F;
        if (outfit.hat != null) {
            mesh.at(middle, head.y0 + fit.hatY, (head.z0 + head.z1) / 2.0F + fit.hatZ, width * fit.hatSize / 8.0F);
            mesh.hat(outfit.hat, outfit.dye + "_wool");
        }
        if (outfit.neck != null) {
            mesh.neck(outfit.neck, outfit.dye + "_wool", fit, head, Math.max(0.35F, width / 8.0F));
        }
        Map<String, float[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<Float>> e : mesh.quads.entrySet()) {
            float[] v = new float[e.getValue().size()];
            for (int i = 0; i < v.length; i++) v[i] = e.getValue().get(i);
            out.put(e.getKey(), v);
        }
        return out;
    }

    private void at(float x, float y, float z, float unit) {
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.unit = unit;
    }

    // --- hats: 8 units is the width of the head, y 0 is its top ---

    private void hat(OutfitItem hat, String wool) {
        switch (hat) {
            case STRAW_HAT:
                this.box("hay_block_side", 0, 0.5F, 0, 12, 1, 12);
                this.box(wool, 0, 1.5F, 0, 7, 1, 7);
                this.box("hay_block_side", 0, 3, 0, 6.5F, 2, 6.5F);
                break;
            case FLOWER_CROWN:
                // four sides of leaves with flowers on the corners and in the middle of each side
                this.box("green_wool", 0, 0.5F, -4, 9, 1.2F, 1.2F);
                this.box("green_wool", 0, 0.5F, 4, 9, 1.2F, 1.2F);
                this.box("green_wool", -4, 0.5F, 0, 1.2F, 1.2F, 7);
                this.box("green_wool", 4, 0.5F, 0, 1.2F, 1.2F, 7);
                this.flower("pink_wool", 0, -4.4F);
                this.flower("white_wool", -4.2F, -4.2F);
                this.flower("light_blue_wool", 4.2F, -4.2F);
                this.flower("yellow_wool", -4.4F, 0);
                this.flower("red_wool", 4.4F, 0);
                this.flower("magenta_wool", -4.2F, 4.2F);
                this.flower("orange_wool", 4.2F, 4.2F);
                this.flower("white_wool", 0, 4.4F);
                break;
            case WINTER_HAT:
                this.box("white_wool", 0, 0.75F, 0, 9, 2, 9);
                this.box(wool, 0, 2.75F, 0, 7.5F, 2, 7.5F);
                this.box(wool, 0.5F, 4.5F, 0.5F, 5.5F, 1.8F, 5.5F);
                this.box(wool, 1.8F, 5.8F, 1, 3.8F, 1.6F, 3.6F);
                this.box("white_wool", 4.2F, 5.6F, 1, 2.2F, 2.2F, 2.2F);
                break;
            case TOP_HAT:
                this.box("black_wool", 0, 0.5F, 0, 10, 1, 10);
                this.box(wool, 0, 1.75F, 0, 6.6F, 1.5F, 6.6F);
                this.box("black_wool", 0, 4.75F, 0, 6, 4.5F, 6);
                break;
            case WIZARD_HAT:
                this.box(wool, 0, 0.5F, 0, 12, 1, 12);
                this.box("gold_block", 0, 1.6F, -3.3F, 2, 1.8F, 1);
                this.box(wool, 0, 2.25F, 0, 6.8F, 2.5F, 6.8F);
                this.box(wool, 0, 4.5F, 0.4F, 5, 2.2F, 5);
                this.box(wool, 0.3F, 6.5F, 1.1F, 3.4F, 2.2F, 3.4F);
                this.box(wool, 0.9F, 8.2F, 2.2F, 1.8F, 1.8F, 2.2F);
                break;
            case CROWN:
                this.box("gold_block", 0, 0.75F, -3.25F, 7.5F, 2, 1);
                this.box("gold_block", 0, 0.75F, 3.25F, 7.5F, 2, 1);
                this.box("gold_block", -3.25F, 0.75F, 0, 1, 2, 5.5F);
                this.box("gold_block", 3.25F, 0.75F, 0, 1, 2, 5.5F);
                for (int side = -1; side <= 1; side += 2) {
                    this.box("gold_block", 0, 2.5F, side * 3.25F, 1.5F, 2, 1);
                    this.box("gold_block", side * 3.25F, 2.4F, 0, 1, 1.6F, 1.5F);
                    this.box("gold_block", side * 3.1F, 2.6F, -3.25F, 1.3F, 2, 1);
                    this.box("gold_block", side * 3.1F, 2.6F, 3.25F, 1.3F, 2, 1);
                }
                this.box("redstone_block", 0, 0.9F, -3.75F, 1.2F, 1.2F, 0.5F);
                this.box("lapis_block", -2.4F, 0.9F, -3.75F, 1, 1, 0.4F);
                this.box("lapis_block", 2.4F, 0.9F, -3.75F, 1, 1, 0.4F);
                break;
            default:
                break;
        }
    }

    private void flower(String petals, float x, float z) {
        this.box(petals, x, 0.9F, z, 1.9F, 1.9F, 1.9F);
        this.box("yellow".equals(petals.substring(0, Math.min(6, petals.length()))) ? "orange_wool" : "yellow_wool",
                x, 0.9F, z, 0.8F, 2.2F, 2.3F);
    }

    // --- neck: a band round the neck, and something hanging off the front of it ---

    private void neck(OutfitItem item, String wool, HeadFit fit, HeadFit.Head head, float u) {
        float x0 = head.x0 - fit.neckGrow;
        float x1 = head.x1 + fit.neckGrow;
        float thick = (item == OutfitItem.SCARF ? 2.2F : item == OutfitItem.BANDANA ? 1.4F : 0.9F) * u;
        float frontX = (x0 + x1) / 2.0F;
        float frontY, frontZ;
        this.at(0.0F, 0.0F, 0.0F, 1.0F);
        String band = item == OutfitItem.BOW_TIE ? "white_wool" : wool;
        if (fit.upright) {
            float bottom = head.y1 + fit.neckMove;
            float z0 = head.z0 - fit.neckGrow;
            this.span(band, x0, bottom - thick, z0, x1, bottom, head.z1 + fit.neckGrow);
            frontY = bottom - thick * 0.5F;
            frontZ = z0;
        } else {
            float back = head.z1 + fit.neckMove;
            float y1 = head.y1 + fit.neckGrow;
            // starts below the top of the head, or it looks like a hood from the front
            this.span(band, x0, head.y0 + (head.y1 - head.y0) * 0.3F, back - thick, x1, y1, back);
            frontY = y1 - 0.4F * u;
            frontZ = back - thick;
        }
        this.at(frontX, frontY, frontZ, u);
        switch (item) {
            case BELL_COLLAR:
                this.box("gold_block", 0, -1.0F, -0.5F, 2.2F, 2, 2.2F);
                this.box("black_wool", 0, -1.4F, -0.55F, 0.6F, 1.3F, 2.3F);
                break;
            case BANDANA:
                this.box(wool, 0, 0, -0.3F, 6, 1.2F, 0.8F);
                this.box(wool, 0, -1.1F, -0.35F, 4.2F, 1.1F, 0.8F);
                this.box("white_wool", 0, -1.1F, -0.4F, 0.9F, 0.9F, 0.8F);
                this.box(wool, 0, -2.2F, -0.35F, 2.2F, 1.1F, 0.8F);
                break;
            case SCARF:
                this.box(wool, 1.6F, -1.4F, -0.4F, 2.2F, 3.4F, 1);
                this.box("white_wool", 1.6F, -3.5F, -0.4F, 2.2F, 0.9F, 1);
                this.box(wool, 1.6F, -4.4F, -0.4F, 2.2F, 0.9F, 1);
                break;
            case BOW_TIE:
                this.box(wool, -1.8F, -0.4F, -0.5F, 2, 2.4F, 0.9F);
                this.box(wool, 1.8F, -0.4F, -0.5F, 2, 2.4F, 0.9F);
                this.box(wool, 0, -0.4F, -0.5F, 2, 1.2F, 0.8F);
                this.box("black_wool", 0, -0.4F, -0.7F, 1.1F, 1.5F, 0.9F);
                break;
            default:
                break;
        }
    }

    // --- boxes ---

    /** A box by its middle and size, in units, y up. */
    private void box(String texture, float x, float y, float z, float w, float h, float d) {
        float u = this.unit;
        this.span(texture,
                this.originX + (x - w / 2) * u, this.originY - (y + h / 2) * u, this.originZ + (z - d / 2) * u,
                this.originX + (x + w / 2) * u, this.originY - (y - h / 2) * u, this.originZ + (z + d / 2) * u);
    }

    /** A box by its corners, in model pixels (y down). */
    private void span(String texture, float x0, float y0, float z0, float x1, float y1, float z1) {
        float w = (x1 - x0) / this.unit, h = (y1 - y0) / this.unit, d = (z1 - z0) / this.unit;
        // corners go top left, bottom left, bottom right, top right
        this.face(texture, w, h, 0, 0, -1, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0);
        this.face(texture, w, h, 0, 0, 1, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1);
        this.face(texture, d, h, -1, 0, 0, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1);
        this.face(texture, d, h, 1, 0, 0, x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0);
        this.face(texture, w, d, 0, -1, 0, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
        this.face(texture, w, d, 0, 1, 0, x0, y1, z1, x0, y1, z0, x1, y1, z0, x1, y1, z1);
    }

    private void face(String texture, float w, float h, float nx, float ny, float nz, float... corners) {
        List<Float> out = this.quads.computeIfAbsent(texture, t -> new ArrayList<>());
        // one texture pixel per unit, taken from the middle of the block so gold and hay keep their frame off small parts
        float tw = Math.min(16.0F, Math.max(1.0F, w)), th = Math.min(16.0F, Math.max(1.0F, h));
        float u0 = (float) Math.floor((16.0F - tw) / 2.0F), v0 = (float) Math.floor((16.0F - th) / 2.0F);
        float[] us = {u0, u0, u0 + tw, u0 + tw};
        float[] vs = {v0, v0 + th, v0 + th, v0};
        for (int i = 3; i >= 0; i--) {
            out.add(corners[i * 3] / 16.0F);
            out.add(corners[i * 3 + 1] / 16.0F);
            out.add(corners[i * 3 + 2] / 16.0F);
            out.add(us[i] / 16.0F);
            out.add(vs[i] / 16.0F);
            out.add(nx);
            out.add(ny);
            out.add(nz);
        }
    }
}
