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
}
