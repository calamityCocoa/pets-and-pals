package io.github.aaronateataco.petsandpals;

import io.github.aaronateataco.petsandpals.mob.PetLife;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FriendshipTest {

    @Test
    void levelsFollowThresholds() {
        assertEquals(0, Friendship.levelFor(0));
        assertEquals(0, Friendship.levelFor(19));
        assertEquals(1, Friendship.levelFor(20));
        assertEquals(3, Friendship.levelFor(150));
        assertEquals(4, Friendship.levelFor(99999));
        assertEquals(-1, Friendship.nextThreshold(4));
    }

    @Test
    void storageRoundTripsAndSkipsTypos() {
        Map<String, Integer> map = Friendship.parse("fox=120;cat=oops;bee=3;=4");
        assertEquals(2, map.size());
        assertEquals(120, map.get("fox"));
        assertEquals("fox=120;bee=3", Friendship.write(map));
        assertTrue(Friendship.parse(null).isEmpty());
    }

    @Test
    void everyLevelUpToBestFriendUnlocksATrick() {
        assertTrue(PetLife.Trick.HOP.unlocked(0));
        assertFalse(PetLife.Trick.DANCE.unlocked(2));
        for (int level = 1; level <= 3; level++) assertNotNull(PetLife.Trick.unlockedAt(level));
        assertNull(PetLife.Trick.unlockedAt(4));
    }
}
