package io.github.aaronateataco.petsandpals.petpack;

import java.util.Collections;
import java.util.List;

/**
 * A pet model read from Bedrock/GeckoLib geometry, already turned into textured quads.
 *
 * <p>Coordinates are in pixels (1/16 block) in the space GeckoLib draws in: Y up, the
 * model facing -Z, X mirrored from the Bedrock file. Bones are listed parents first, and
 * every quad's corners are absolute model positions, so a bone's rotation is applied around
 * its pivot to its own quads and its children's.
 */
public final class GeoModel {
    /** Floats per quad: 4 corners of (x, y, z, u, v), then the normal (x, y, z). */
    public static final int QUAD_FLOATS = 23;

    public static final class Bone {
        public final String name;
        /** Index of the parent bone, or -1. Always lower than this bone's own index. */
        public final int parent;
        public final float pivotX, pivotY, pivotZ;
        /** Rest rotation in radians, applied Z, then Y, then X. */
        public final float rotX, rotY, rotZ;
        /** Quads as {@link #QUAD_FLOATS} floats each, UVs in texture pixels. */
        public final float[] quads;

        Bone(String name, int parent, float[] pivot, float[] rotation, float[] quads) {
            this.name = name;
            this.parent = parent;
            this.pivotX = pivot[0];
            this.pivotY = pivot[1];
            this.pivotZ = pivot[2];
            this.rotX = rotation[0];
            this.rotY = rotation[1];
            this.rotZ = rotation[2];
            this.quads = quads;
        }

        public int quadCount() {
            return this.quads.length / QUAD_FLOATS;
        }
    }

    public final int textureWidth;
    public final int textureHeight;
    public final List<Bone> bones;
    /** Model bounds in pixels, used for the pet's hitbox. */
    public final float width, height;

    /** Recorded frames for a baked pet ({@link BakedModel}), or null for a geometry model. */
    public final BakedModel baked;

    GeoModel(int textureWidth, int textureHeight, List<Bone> bones, float width, float height) {
        this(textureWidth, textureHeight, bones, width, height, null);
    }

    GeoModel(int textureWidth, int textureHeight, List<Bone> bones, float width, float height, BakedModel baked) {
        this.baked = baked;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.bones = Collections.unmodifiableList(bones);
        this.width = width;
        this.height = height;
    }

    public int quadCount() {
        int count = 0;
        for (Bone bone : this.bones) count += bone.quadCount();
        return count;
    }
}
