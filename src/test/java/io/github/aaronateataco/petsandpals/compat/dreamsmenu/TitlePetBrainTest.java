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
    private static final TitlePetBrain.View ALL = spot -> true;

    @Test
    void staysOnTheFloorAndOutOfYou() {
        // a room only four blocks wide
        TitlePetBrain.Floor room = (x, z) -> x >= -2 && x < 2 && z >= -2 && z < 4 ? (x < 0 ? 1.0F : 1.1F) : Float.NaN;
        for (int seed = 0; seed < 20; seed++) {
            TitlePetBrain brain = new TitlePetBrain(new Random(seed));
            boolean walked = false, sat = false;
            for (int i = 0; i < 60 * 120; i++) {
                brain.update(1 / 60.0F, room, ALL, PLAYER, EYE, List.of());
                assertTrue(brain.placed());
                assertTrue(!Float.isNaN(room.height(brain.pos.x, brain.pos.z)), "left the floor at " + brain.pos);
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
        brain.update(0.05F, (x, z) -> Float.NaN, ALL, PLAYER, EYE, List.of());
        assertFalse(brain.placed());
        brain.update(0.05F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
        assertTrue(brain.placed());
    }

    @Test
    void doesNotClimbTheFurniture() {
        // a table on one side of the player
        TitlePetBrain.Floor room = (x, z) -> x < 0.2F ? 1.8F : 1.0F;
        TitlePetBrain brain = new TitlePetBrain(new Random(3));
        for (int i = 0; i < 60 * 60; i++) {
            brain.update(1 / 60.0F, room, ALL, PLAYER, EYE, List.of());
            assertTrue(brain.pos.x > 0.2F && brain.pos.y < 1.1F, "on the table at " + brain.pos);
        }
    }

    @Test
    void staysInThePicture() {
        for (int seed = 0; seed < 20; seed++) {
            TitlePetBrain brain = new TitlePetBrain(new Random(seed));
            for (int i = 0; i < 60 * 60; i++) {
                brain.update(1 / 60.0F, (x, z) -> 1.0F, spot -> spot.x < 1.3F, PLAYER, EYE, List.of());
                if (!brain.walking()) assertTrue(brain.pos.x < 1.3F, "out of the picture at " + brain.pos);
            }
            // the window gets narrower: it comes back into view
            for (int i = 0; i < 60 * 15; i++) brain.update(1 / 60.0F, (x, z) -> 1.0F, spot -> spot.x > 1.2F, PLAYER, EYE, List.of());
            assertTrue(brain.pos.x > 1.2F, "stayed out of the picture at " + brain.pos);
        }
    }

    @Test
    void makesWayForTheWolf() {
        TitlePetBrain brain = new TitlePetBrain(new Random(1));
        brain.update(0.05F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
        Vector3f wolf = new Vector3f(brain.pos);
        for (int i = 0; i < 100; i++) brain.update(0.05F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of(wolf));
        assertTrue(TitlePetBrain.flat(brain.pos, wolf) > 0.5F);
    }

    @Test
    void pettingCheersItUpForAMoment() {
        TitlePetBrain brain = new TitlePetBrain(new Random(1));
        brain.update(0.05F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
        brain.pet();
        assertEquals(1.0F, brain.joy(), 0.001F);
        for (int i = 0; i < 40; i++) brain.update(0.05F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
        assertEquals(0.0F, brain.joy(), 0.001F);
    }
}
