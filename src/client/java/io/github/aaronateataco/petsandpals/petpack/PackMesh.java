package io.github.aaronateataco.petsandpals.petpack;

import java.util.List;

/**
 * Poses a {@link GeoModel} on the CPU: works out each bone's transform (rest rotation plus
 * {@link PackPose} animation) and writes every corner, ready to hand to the game's vertex
 * consumer. Doing the bone maths here keeps the renderers tiny and identical across
 * Minecraft versions, whose matrix and vertex APIs keep changing.
 */
public final class PackMesh {
    /** Floats per output vertex: x, y, z (pixels), u, v (0 to 1), normal x, y, z. */
    public static final int VERTEX_FLOATS = 8;

    private final GeoModel model;
    private final PackAnimations.Animation walk, idle;
    private final int[] roles;
    private final float[] anim;
    private final float[] offsets;
    private final float[][] matrices;
    private float[] vertices;
    private final float[] baked;

    public PackMesh(GeoModel model) {
        this(model, null, "land");
    }

    /** @param animations the pet's animations, or null for procedural motion from bone names */
    public PackMesh(GeoModel model, PackAnimations animations, String habitat) {
        this.model = model;
        this.walk = animations != null ? animations.walk(habitat) : null;
        this.idle = animations != null ? animations.idle(habitat) : null;
        this.roles = PackPose.roles(model);
        if (this.walk != null || this.idle != null) PackPose.headOnly(this.roles);
        this.anim = new float[model.bones.size() * 3];
        this.offsets = new float[model.bones.size() * 3];
        this.matrices = new float[model.bones.size()][];
        this.vertices = new float[model.quadCount() * 4 * VERTEX_FLOATS];
        this.baked = model.baked != null ? new float[model.bones.size() * 12] : null;
    }

    /** Number of quads {@link #pose} writes; each is 4 vertices. */
    public int quadCount() {
        return this.vertices.length / (4 * VERTEX_FLOATS);
    }

    /** Poses the model and returns the vertex buffer (reused between calls). */
    public float[] pose(float limbSwing, float limbAmount, float age, float headYawDelta) {
        if (this.baked != null) return poseBaked(limbSwing, limbAmount, age);
        PackPose.apply(this.roles, limbSwing, limbAmount, age, headYawDelta, this.anim);
        java.util.Arrays.fill(this.offsets, 0.0F);
        if (this.walk != null || this.idle != null) {
            float walkWeight = this.idle == null ? 1.0F : this.walk == null ? 0.0F : Math.max(0.0F, Math.min(1.0F, limbAmount * 2.5F));
            float seconds = age / 20.0F;
            PackAnimations.apply(this.idle, this.model, seconds, age, 1.0F - walkWeight, this.anim, this.offsets);
            PackAnimations.apply(this.walk, this.model, seconds, age, walkWeight, this.anim, this.offsets);
        }
        List<GeoModel.Bone> bones = this.model.bones;
        float invW = 1.0F / this.model.textureWidth, invH = 1.0F / this.model.textureHeight;
        int out = 0;
        for (int i = 0; i < bones.size(); i++) {
            GeoModel.Bone bone = bones.get(i);
            float[] local = boneMatrix(bone, this.anim[i * 3] + bone.rotX, this.anim[i * 3 + 1] + bone.rotY, this.anim[i * 3 + 2] + bone.rotZ);
            local[3] += this.offsets[i * 3];
            local[7] += this.offsets[i * 3 + 1];
            local[11] += this.offsets[i * 3 + 2];
            float[] m = bone.parent >= 0 ? multiply(this.matrices[bone.parent], local) : local;
            this.matrices[i] = m;
            float[] q = bone.quads;
            for (int k = 0; k < q.length; k += GeoModel.QUAD_FLOATS) {
                float nx = q[k + 20], ny = q[k + 21], nz = q[k + 22];
                float tnx = m[0] * nx + m[1] * ny + m[2] * nz;
                float tny = m[4] * nx + m[5] * ny + m[6] * nz;
                float tnz = m[8] * nx + m[9] * ny + m[10] * nz;
                for (int c = 0; c < 4; c++) {
                    int v = k + c * 5;
                    float x = q[v], y = q[v + 1], z = q[v + 2];
                    this.vertices[out++] = m[0] * x + m[1] * y + m[2] * z + m[3];
                    this.vertices[out++] = m[4] * x + m[5] * y + m[6] * z + m[7];
                    this.vertices[out++] = m[8] * x + m[9] * y + m[10] * z + m[11];
                    this.vertices[out++] = q[v + 3] * invW;
                    this.vertices[out++] = q[v + 4] * invH;
                    this.vertices[out++] = tnx;
                    this.vertices[out++] = tny;
                    this.vertices[out++] = tnz;
                }
            }
        }
        return this.vertices;
    }

    private float[] poseBaked(float limbSwing, float limbAmount, float age) {
        this.model.baked.sample(limbSwing, limbAmount, age, this.baked);
        List<GeoModel.Bone> bones = this.model.bones;
        float[] f = this.baked;
        int out = 0;
        for (int i = 0; i < bones.size(); i++) {
            float[] q = bones.get(i).quads;
            int m = i * 12;
            for (int k = 0; k < q.length; k += GeoModel.QUAD_FLOATS) {
                float nx = q[k + 20], ny = q[k + 21], nz = q[k + 22];
                float tnx = f[m] * nx + f[m + 1] * ny + f[m + 2] * nz;
                float tny = f[m + 4] * nx + f[m + 5] * ny + f[m + 6] * nz;
                float tnz = f[m + 8] * nx + f[m + 9] * ny + f[m + 10] * nz;
                float length = (float) Math.sqrt(tnx * tnx + tny * tny + tnz * tnz);
                if (length > 1.0E-6F) {
                    tnx /= length;
                    tny /= length;
                    tnz /= length;
                }
                for (int c = 0; c < 4; c++) {
                    int v = k + c * 5;
                    float x = q[v], y = q[v + 1], z = q[v + 2];
                    this.vertices[out++] = f[m] * x + f[m + 1] * y + f[m + 2] * z + f[m + 3];
                    this.vertices[out++] = f[m + 4] * x + f[m + 5] * y + f[m + 6] * z + f[m + 7];
                    this.vertices[out++] = f[m + 8] * x + f[m + 9] * y + f[m + 10] * z + f[m + 11];
                    this.vertices[out++] = q[v + 3];
                    this.vertices[out++] = q[v + 4];
                    this.vertices[out++] = tnx;
                    this.vertices[out++] = tny;
                    this.vertices[out++] = tnz;
                }
            }
        }
        return this.vertices;
    }

    /** Row-major 3x4 affine: translate(pivot) * Rz * Ry * Rx * translate(-pivot). */
    static float[] boneMatrix(GeoModel.Bone bone, float rx, float ry, float rz) {
        float cx = (float) Math.cos(rx), sx = (float) Math.sin(rx);
        float cy = (float) Math.cos(ry), sy = (float) Math.sin(ry);
        float cz = (float) Math.cos(rz), sz = (float) Math.sin(rz);
        // R = Rz * Ry * Rx
        float r00 = cz * cy, r01 = cz * sy * sx - sz * cx, r02 = cz * sy * cx + sz * sx;
        float r10 = sz * cy, r11 = sz * sy * sx + cz * cx, r12 = sz * sy * cx - cz * sx;
        float r20 = -sy, r21 = cy * sx, r22 = cy * cx;
        float px = bone.pivotX, py = bone.pivotY, pz = bone.pivotZ;
        return new float[]{
                r00, r01, r02, px - (r00 * px + r01 * py + r02 * pz),
                r10, r11, r12, py - (r10 * px + r11 * py + r12 * pz),
                r20, r21, r22, pz - (r20 * px + r21 * py + r22 * pz),
        };
    }

    static float[] multiply(float[] a, float[] b) {
        float[] r = new float[12];
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                float sum = a[row * 4] * b[col] + a[row * 4 + 1] * b[4 + col] + a[row * 4 + 2] * b[8 + col];
                if (col == 3) sum += a[row * 4 + 3];
                r[row * 4 + col] = sum;
            }
        }
        return r;
    }
}
