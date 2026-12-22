package io.github.aaronateataco.petsandpals.mob;

/** Decides whether the owner is in a real fight (the pet tucks itself away during one). Plain numbers only. */
final class FightSense {

    private FightSense() {
    }

    /** How long (in ticks) two players' wounds still count as one exchange of blows. */
    static final int EXCHANGE_TICKS = 100;

    /** A hostile mob counts once it's after you up close, has hurt you, or you're going for it. */
    static boolean fightingMob(boolean hurt, boolean aiming, boolean aggressive, boolean mobHurt, double distSqr) {
        return hurt || aiming || (aggressive && distSqr < 64.0) || (mobHurt && distSqr < 20.25);
    }

    /**
     * Another player counts when blows are traded (both of you hurt within a few seconds of each
     * other), not for standing next to you. Further off, being hurt while you aim back counts.
     */
    static boolean fightingPlayer(int sinceHurt, int sinceOtherHurt, boolean aiming, double distSqr) {
        if (distSqr < 25.0) return sinceHurt < EXCHANGE_TICKS && sinceOtherHurt < EXCHANGE_TICKS;
        return distSqr < 256.0 && sinceHurt < 10 && aiming;
    }
}
