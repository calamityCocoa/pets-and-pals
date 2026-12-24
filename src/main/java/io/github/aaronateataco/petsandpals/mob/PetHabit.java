package io.github.aaronateataco.petsandpals.mob;

/**
 * A habit of its own for each kind of pet: a short movement it plays now and then while you stand
 * still, so a cat idles like a cat and a wolf like a wolf. Each is a set of curves over its
 * progress {@code t} (0 to 1) that starts and ends at the pet's normal pose, so nothing snaps.
 * Only numbers live here (no Minecraft classes); PetBody plays them and PetLife decides when.
 */
public enum PetHabit {
    /** Front paws out and rump up, then the back legs' turn. */
    CAT("cat", 64),
    /** Creeps low and wiggles its rump before a pounce. */
    FOX("fox", 46),
    /** Chases its own tail, twice round. */
    WOLF("wolf", 40),
    /** Rises on its hind legs to look left and right. */
    RABBIT("rabbit", 64),
    /** Scratches the ground, then pecks at what turned up. */
    CHICKEN("chicken", 56),
    /** A slow, clumsy somersault. */
    PANDA("panda", 30),
    /** Bobs up and down and sways, showing off. */
    PARROT("parrot", 56),
    /** Wriggles from nose to tail. */
    AXOLOTL("axolotl", 50),
    /** The waggle dance bees tell each other about flowers with. */
    BEE("bee", 64),
    /** Turns once around in ticking, clockwork steps. */
    COPPER_GOLEM("coppergolem", 56),
    /** A stretch and a look around, for "any mob" pets without a habit of their own. */
    ANY("any", 60);

    private static final float TURN = (float) (Math.PI * 2.0);
    private static final int CLOCK_STEPS = 8;

    private final String species;
    final int ticks;

    PetHabit(String species, int ticks) {
        this.species = species;
        this.ticks = ticks;
    }

    /** The habit of a species (see PetLife.species), or null if it has none yet. */
    public static PetHabit of(String species) {
        for (PetHabit habit : values()) {
            if (habit.species.equals(species)) return habit;
        }
        return null;
    }

    /** Degrees the nose points up. */
    float pitch(float t) {
        switch (this) {
            case CAT:
                return -16.0F * bump(t, 0.0F, 0.55F) + 12.0F * bump(t, 0.5F, 1.0F);
            case RABBIT:
                return 28.0F * hold(t);
            case ANY:
                return -9.0F * bump(t, 0.0F, 0.4F) + 6.0F * bump(t, 0.35F, 0.7F);
            case CHICKEN:
                return -24.0F * Math.abs(sin(t * 3.0F)) * bump(t, 0.5F, 1.0F);
            case PANDA:
                return -360.0F * smooth(t);
            case PARROT:
                return 8.0F * sin(t * 4.0F) * hold(t);
            default:
                return 0.0F;
        }
    }

    /** Degrees the body turns to its right, on top of the way it faces. */
    float yaw(float t) {
        switch (this) {
            case FOX:
                return 9.0F * sin(t * 9.0F) * bump(t, 0.3F, 1.0F);
            case WOLF:
                return 720.0F * smooth(t);
            case RABBIT:
                return 24.0F * sin(t) * hold(t);
            case ANY:
                return 16.0F * sin(t) * hold(t);
            case CHICKEN:
                return 14.0F * sin(t * 8.0F) * bump(t, 0.0F, 0.5F);
            case AXOLOTL:
                return 14.0F * sin(t * 5.0F) * hold(t);
            case BEE:
                return 60.0F * sin(t * 2.0F) * hold(t);
            case COPPER_GOLEM: {
                float step = Math.min(t, 1.0F) * CLOCK_STEPS;
                float whole = (float) Math.floor(step);
                // each tick of the clock is a quick turn and a longer rest
                return (whole + smooth(Math.min(1.0F, (step - whole) * 2.5F))) * 360.0F / CLOCK_STEPS;
            }
            default:
                return 0.0F;
        }
    }

    /** Degrees the body rolls to its right. */
    float roll(float t) {
        switch (this) {
            case WOLF:
                return 9.0F * hold(t);
            case PARROT:
                return 9.0F * sin(t * 2.0F) * hold(t);
            case AXOLOTL:
                return 10.0F * sin(t * 5.0F + 0.25F) * hold(t);
            case BEE:
                return 11.0F * sin(t * 16.0F) * hold(t);
            default:
                return 0.0F;
        }
    }

    /** Added to the body's height, as a fraction of it. */
    float height(float t) {
        switch (this) {
            case CAT:
                return -0.14F * bump(t, 0.0F, 0.55F) + 0.05F * bump(t, 0.5F, 1.0F);
            case FOX:
                return -0.22F * hold(t);
            case RABBIT:
                return 0.08F * hold(t);
            case ANY:
                return -0.07F * bump(t, 0.0F, 0.4F) + 0.06F * bump(t, 0.35F, 0.7F);
            case PARROT:
                return 0.1F * sin(t * 4.0F) * hold(t);
            case COPPER_GOLEM:
                return -0.05F * Math.abs(sin(t * CLOCK_STEPS / 2.0F));
            default:
                return 0.0F;
        }
    }

    /** A full wave for every whole number. */
    private static float sin(float turns) {
        return (float) Math.sin(turns * TURN);
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** Rises from 0 to 1 and back between two moments, 0 outside them. */
    private static float bump(float t, float from, float to) {
        if (t <= from || t >= to) return 0.0F;
        return (float) Math.sin((t - from) / (to - from) * Math.PI);
    }

    /** Eases in, stays at 1 for most of the habit, and eases out. */
    private static float hold(float t) {
        return smooth(Math.max(0.0F, Math.min(1.0F, Math.min(t, 1.0F - t) * 5.0F)));
    }
}
