package io.github.aaronateataco.petsandpals.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetLifeTest {

    @Test
    void lookingStraightAtThePetCounts() {
        assertTrue(PetLife.isLookingAt(1, 0, 0, 4, 0.1, 0, 0.97));
    }

    @Test
    void lookingAwayDoesNotCount() {
        assertFalse(PetLife.isLookingAt(1, 0, 0, 0, 0, 4, 0.97));
        assertFalse(PetLife.isLookingAt(1, 0, 0, -4, 0, 0, 0.97));
    }

    @Test
    void zeroVectorsNeverCount() {
        assertFalse(PetLife.isLookingAt(0, 0, 0, 1, 0, 0, 0.97));
        assertFalse(PetLife.isLookingAt(1, 0, 0, 0, 0, 0, 0.97));
    }

    @Test
    void threeQuickCrouchesSayHi() {
        assertFalse(PetLife.countsAsGreeting(2));
        assertTrue(PetLife.countsAsGreeting(3));
    }
}
