package io.github.aaronateataco.petsandpals.mob;

/** Decides whether the owner is in a real fight (the pet tucks itself away during one). Plain numbers only. */
final class FightSense {

    private FightSense() {
    }

    /** A hostile mob counts once it's after you up close, has hurt you, or you're going for it. */
    static boolean fightingMob(boolean hurt, boolean swinging, boolean aiming, boolean aggressive, double distSqr) {
        return hurt || aiming || (aggressive && distSqr < 64.0) || (swinging && distSqr < 20.25);
    }

    /** Another player counts when blows are traded, not for standing next to you. */
    static boolean fightingPlayer(boolean hurt, boolean swinging, boolean aiming, boolean otherSwinging,
                                  boolean otherHurt, double distSqr) {
        if (distSqr < 25.0) return (hurt && otherSwinging) || (swinging && otherHurt);
        return distSqr < 256.0 && hurt && aiming;
    }
}
