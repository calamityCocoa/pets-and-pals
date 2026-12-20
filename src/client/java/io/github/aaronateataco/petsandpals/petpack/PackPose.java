package io.github.aaronateataco.petsandpals.petpack;

import java.util.List;
import java.util.Locale;

/**
 * Simple procedural animation for pack pets, from bone names alone: legs and arms swing
 * while walking, heads turn to where the pet looks, tails sway and wings flap. Packs carry
 * no code, so this is all the motion they get for now.
 */
public final class PackPose {
    private PackPose() {}

    private static final int NONE = 0, HEAD = 1, LEG = 2, ARM = 3, TAIL = 4, WING = 5;

    /** Each bone's role, worked out once per model. */
    public static int[] roles(GeoModel model) {
        List<GeoModel.Bone> bones = model.bones;
        int[] roles = new int[bones.size() * 2]; // role, phase (0 or 1)
        for (int i = 0; i < bones.size(); i++) {
            String name = bones.get(i).name.toLowerCase(Locale.ROOT);
            int parent = bones.get(i).parent;
            int parentRole = parent >= 0 ? roles[parent * 2] : NONE;
            int role = NONE;
            if (name.contains("head") && parentRole != HEAD) role = HEAD;
            else if ((name.contains("leg") || name.contains("foot")) && parentRole != LEG) role = LEG;
            else if (name.contains("arm") && !name.contains("armor") && parentRole != ARM) role = ARM;
            else if (name.contains("tail") && parentRole != TAIL) role = TAIL;
            else if (name.contains("wing") && parentRole != WING) role = WING;
            boolean left = name.contains("left") || name.endsWith("_l") || name.startsWith("l_");
            boolean back = name.contains("back") || name.contains("hind") || name.contains("rear");
            roles[i * 2] = role;
            roles[i * 2 + 1] = (left ^ back) ? 1 : 0;
        }
        return roles;
    }

    /** Keeps only the head turning, for models that bring their own animations. */
    public static void headOnly(int[] roles) {
        for (int i = 0; i < roles.length; i += 2) {
            if (roles[i] != HEAD) roles[i] = NONE;
        }
    }

    /**
     * Fills {@code out} (3 floats per bone: extra X, Y, Z rotation in radians).
     *
     * @param limbSwing    walk cycle position
     * @param limbAmount   walk speed, 0 to 1
     * @param age          ticks alive, with partial tick
     * @param headYawDelta head yaw minus body yaw, in degrees
     */
    public static void apply(int[] roles, float limbSwing, float limbAmount, float age, float headYawDelta, float[] out) {
        float amount = Math.max(0.0F, Math.min(1.0F, limbAmount));
        float yaw = Math.max(-60.0F, Math.min(60.0F, headYawDelta));
        for (int i = 0; i < roles.length / 2; i++) {
            int role = roles[i * 2];
            float phase = roles[i * 2 + 1] == 1 ? (float) Math.PI : 0.0F;
            float x = 0, y = 0, z = 0;
            switch (role) {
                case HEAD:
                    y = (float) Math.toRadians(-yaw);
                    break;
                case LEG:
                    x = (float) Math.cos(limbSwing * 0.6662F + phase) * 1.2F * amount;
                    break;
                case ARM:
                    x = (float) Math.cos(limbSwing * 0.6662F + phase + Math.PI) * 0.9F * amount;
                    break;
                case TAIL:
                    y = (float) Math.sin(age * 0.12F) * 0.15F;
                    break;
                case WING:
                    z = (float) Math.sin(age * 0.5F) * 0.25F * (phase == 0.0F ? 1.0F : -1.0F);
                    break;
                default:
                    break;
            }
            out[i * 3] = x;
            out[i * 3 + 1] = y;
            out[i * 3 + 2] = z;
        }
    }
}
