package io.github.aaronateataco.petsandpals.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightSenseTest {

    private static final int LONG_AGO = 1000;

    @Test
    void aMonsterMindingItsOwnBusinessIsNotAFight() {
        assertFalse(FightSense.fightingMob(false, false, false, false, 9));
        // it's after you, but still far off
        assertFalse(FightSense.fightingMob(false, false, true, false, 100));
        // something else is hitting it across the cave
        assertFalse(FightSense.fightingMob(false, false, false, true, 100));
    }

    @Test
    void tradingBlowsWithAMonsterIsAFight() {
        assertTrue(FightSense.fightingMob(false, false, true, false, 25));
        assertTrue(FightSense.fightingMob(false, false, false, true, 9));
        assertTrue(FightSense.fightingMob(true, false, false, false, 100));
        assertTrue(FightSense.fightingMob(false, true, false, false, 100));
    }

    @Test
    void standingWithFriendsIsNotAFight() {
        assertFalse(FightSense.fightingPlayer(LONG_AGO, LONG_AGO, false, 4));
        // you fell while a friend stood by, or the other way round
        assertFalse(FightSense.fightingPlayer(0, LONG_AGO, false, 4));
        assertFalse(FightSense.fightingPlayer(LONG_AGO, 0, false, 4));
    }

    @Test
    void pvpIsAFight() {
        assertTrue(FightSense.fightingPlayer(0, 40, false, 9));
        assertTrue(FightSense.fightingPlayer(40, 0, false, 9));
        assertTrue(FightSense.fightingPlayer(3, LONG_AGO, true, 200));
    }
}
