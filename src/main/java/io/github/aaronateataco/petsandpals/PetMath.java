package io.github.aaronateataco.petsandpals;

/**
 * Version-independent math helpers. Mth.clamp was removed in 26.4 and
 * Math.clamp only exists from Java 21, so the mod keeps its own.
 */
public final class PetMath {
    private PetMath() {}

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    /** Vec3.lerp / horizontalDistance arrived in 1.17; these work everywhere. */
    public static net.minecraft.world.phys.Vec3 lerp(net.minecraft.world.phys.Vec3 from, net.minecraft.world.phys.Vec3 to, double t) {
        return new net.minecraft.world.phys.Vec3(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, from.z + (to.z - from.z) * t);
    }

    public static double horizontalDistanceSqr(net.minecraft.world.phys.Vec3 v) {
        return v.x * v.x + v.z * v.z;
    }

    public static double horizontalDistance(net.minecraft.world.phys.Vec3 v) {
        return Math.sqrt(horizontalDistanceSqr(v));
    }
}
