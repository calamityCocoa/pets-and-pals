package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitlePetBrainTest {

    private static final Vector3f PLAYER = new Vector3f(0.5F, 1.0F, 0.5F);
    private static final Vector3f EYE = new Vector3f(0.5F, 2.0F, 5.5F);

    @Test
    void staysOnTheFloorAndOutOfYou() {
        // a room only four blocks wide
        TitlePetBrain.Floor room = (x, z) -> x >= -2 && x < 2 && z >= -2 && z < 4;
        for (int seed = 0; seed < 20; seed++) {
            TitlePetBrain brain = new TitlePetBrain(new Random(seed));
            boolean walked = false, sat = false;
            for (int i = 0; i < 60 * 120; i++) {
                brain.update(1 / 60.0F, room, PLAYER, EYE, List.of());
                assertTrue(brain.placed());
                assertTrue(room.walkable((int) Math.floor(brain.pos.x), (int) Math.floor(brain.pos.z)), "left the floor at " + brain.pos);
                assertTrue(TitlePetBrain.flat(brain.pos, PLAYER) > 0.45F, "walked into the player at " + brain.pos);
                assertTrue(Math.abs(TitlePetBrain.wrap(brain.headYaw - brain.yaw)) < 51.0F, "twisted its neck");
                walked |= brain.walking();
                sat |= brain.sitting();
            }
            assertTrue(walked && sat, "two minutes without a walk or a sit, seed " + seed);
        }
    }

    @Test
    void waitsUntilThereIsRoom() {
        TitlePetBrain brain = new TitlePetBrain(new Random(1));
        brain.update(0.05F, (x, z) -> false, PLAYER, EYE, List.of());
        assertFalse(brain.placed());
        brain.update(0.05F, (x, z) -> true, PLAYER, EYE, List.of());
        assertTrue(brain.placed());
    }

    @Test
    void makesWayForTheWolf() {
        TitlePetBrain brain = new TitlePetBrain(new Random(1));
        brain.update(0.05F, (x, z) -> true, PLAYER, EYE, List.of());
        Vector3f wolf = new Vector3f(brain.pos);
        for (int i = 0; i < 100; i++) brain.update(0.05F, (x, z) -> true, PLAYER, EYE, List.of(wolf));
        assertTrue(TitlePetBrain.flat(brain.pos, wolf) > 0.5F);
    }

    @Test
    void pettingCheersItUpForAMoment() {
        TitlePetBrain brain = new TitlePetBrain(new Random(1));
        brain.update(0.05F, (x, z) -> true, PLAYER, EYE, List.of());
        brain.pet();
        assertEquals(1.0F, brain.joy(), 0.001F);
        for (int i = 0; i < 40; i++) brain.update(0.05F, (x, z) -> true, PLAYER, EYE, List.of());
        assertEquals(0.0F, brain.joy(), 0.001F);
    }
}
