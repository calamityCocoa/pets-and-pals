package io.github.aaronateataco.petsandpals.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightSenseTest {

    @Test
    void aMonsterMindingItsOwnBusinessIsNotAFight() {
        assertFalse(FightSense.fightingMob(false, false, false, false, 9));
        // swinging a pickaxe with a zombie across the cave
        assertFalse(FightSense.fightingMob(false, true, false, false, 100));
        // it's after you, but still far off
        assertFalse(FightSense.fightingMob(false, false, false, true, 100));
    }

    @Test
    void tradingBlowsWithAMonsterIsAFight() {
        assertTrue(FightSense.fightingMob(false, false, false, true, 25));
        assertTrue(FightSense.fightingMob(false, true, false, false, 9));
        assertTrue(FightSense.fightingMob(true, false, false, false, 100));
        assertTrue(FightSense.fightingMob(false, false, true, false, 100));
    }

    @Test
    void standingWithFriendsIsNotAFight() {
        assertFalse(FightSense.fightingPlayer(false, false, false, false, false, 4));
        // both mining side by side
        assertFalse(FightSense.fightingPlayer(false, true, false, true, false, 4));
        // you fell while a friend stood by
        assertFalse(FightSense.fightingPlayer(true, false, false, false, false, 4));
    }

    @Test
    void pvpIsAFight() {
        assertTrue(FightSense.fightingPlayer(true, false, false, true, false, 9));
        assertTrue(FightSense.fightingPlayer(false, true, false, false, true, 9));
        assertTrue(FightSense.fightingPlayer(true, false, true, false, false, 200));
    }
}
