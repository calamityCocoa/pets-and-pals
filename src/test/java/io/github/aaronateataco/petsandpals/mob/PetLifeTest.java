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

    @Test
    void holidaysFallOnTheRightDays() {
        org.junit.jupiter.api.Assertions.assertEquals(PetLife.HALLOWEEN, PetLife.holidayOn(java.time.LocalDate.of(2026, 10, 31)));
        org.junit.jupiter.api.Assertions.assertEquals(PetLife.CHRISTMAS, PetLife.holidayOn(java.time.LocalDate.of(2026, 12, 25)));
        org.junit.jupiter.api.Assertions.assertEquals(PetLife.NEW_YEAR, PetLife.holidayOn(java.time.LocalDate.of(2027, 1, 1)));
        org.junit.jupiter.api.Assertions.assertEquals(PetLife.NO_HOLIDAY, PetLife.holidayOn(java.time.LocalDate.of(2026, 12, 20)));
    }

    @Test
    void worriesOnlyWhenNearlyDead() {
        assertFalse(PetLife.isBadlyHurt(20, 20));
        assertFalse(PetLife.isBadlyHurt(7, 20));
        assertTrue(PetLife.isBadlyHurt(6, 20));
        assertFalse(PetLife.isBadlyHurt(0, 20));
    }
}
