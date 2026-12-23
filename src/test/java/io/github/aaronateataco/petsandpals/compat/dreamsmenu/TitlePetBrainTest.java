package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import io.github.aaronateataco.petsandpals.mob.PetHabit;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitlePetBrainTest {

    private static final Vector3f PLAYER = new Vector3f(0.5F, 1.0F, 0.5F);
    private static final Vector3f EYE = new Vector3f(0.5F, 2.0F, 5.5F);
    private static final TitlePetBrain.View ALL = spot -> 1.0F;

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
                brain.update(1 / 60.0F, (x, z) -> 1.0F, spot -> spot.x < 1.3F ? 1.0F : 0.0F, PLAYER, EYE, List.of());
                if (!brain.walking()) assertTrue(brain.pos.x < 1.3F, "out of the picture at " + brain.pos);
            }
            // the window gets narrower: it comes back into view
            for (int i = 0; i < 60 * 15; i++) brain.update(1 / 60.0F, (x, z) -> 1.0F, spot -> spot.x > 1.2F ? 1.0F : 0.0F, PLAYER, EYE, List.of());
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

    @Test
    void bigPetsStandBesideYou() {
        TitlePetBrain brain = new TitlePetBrain(new Random(2));
        brain.become(null, 1.3F, false);
        for (int i = 0; i < 60 * 60; i++) {
            brain.update(1 / 60.0F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
            assertTrue(TitlePetBrain.flat(brain.pos, PLAYER) > 1.0F, "a panda in your lap at " + brain.pos);
        }
    }

    @Test
    void movesSmoothly() {
        for (PetHabit habit : PetHabit.values()) {
            TitlePetBrain brain = new TitlePetBrain(new Random(4));
            brain.become(habit, 0.6F, habit == PetHabit.RABBIT);
            brain.update(1 / 60.0F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
            boolean hopped = false, played = false;
            for (int i = 0; i < 60 * 180; i++) {
                Vector3f before = new Vector3f(brain.pos);
                float yaw = brain.yaw, head = brain.headYaw, sit = brain.sitAmount(), lift = brain.lift();
                float roll = brain.body().roll(brain.partialTick()), high = brain.body().heightScale(brain.partialTick());
                brain.update(1 / 60.0F, (x, z) -> 1.0F, ALL, PLAYER, EYE, List.of());
                assertTrue(before.distance(brain.pos) < 0.025F, "jumped");
                assertTrue(Math.abs(TitlePetBrain.wrap(brain.yaw - yaw)) < 5.0F, "body snapped round");
                assertTrue(Math.abs(TitlePetBrain.wrap(brain.headYaw - head)) < 8.0F, "head snapped round");
                assertTrue(Math.abs(brain.sitAmount() - sit) < 0.08F, "sat down in one frame");
                assertTrue(Math.abs(brain.lift() - lift) < 0.04F, "popped up");
                assertTrue(Math.abs(brain.body().roll(brain.partialTick()) - roll) < 6.0F, "rolled in one frame");
                assertTrue(Math.abs(brain.body().heightScale(brain.partialTick()) - high) < 0.03F, "squashed in one frame");
                hopped |= brain.hop() > 0.0F;
                played |= brain.body().habit() == habit;
            }
            assertEquals(habit == PetHabit.RABBIT, hopped);
            assertTrue(played, "never played its habit: " + habit);
        }
    }

    @Test
    void takesTheLeadOfTheScenesAnimal() {
        TitlePetBrain brain = new TitlePetBrain(new Random(3));
        brain.become(PetHabit.of("cat"), 0.6F, false);
        TitlePetBrain.Lead lead = new TitlePetBrain.Lead();
        lead.pos.set(2.0F, 1.0F, 3.0F);
        lead.yaw = 90.0F;
        lead.headTurn = -65.0F;
        lead.sit = 1.0F;
        for (int i = 0; i < 60; i++) brain.follow(0.05F, lead);
        assertTrue(brain.placed());
        assertEquals(2.0F, brain.pos.x);
        assertEquals(90.0F, brain.yaw);
        assertTrue(brain.headYaw > 25.0F && brain.headYaw < 90.0F, "looks to the same side");
        assertEquals(1.0F, brain.sitAmount());

        brain.showOff();
        boolean stoodUp = false, played = false;
        for (int i = 0; i < 40; i++) {
            brain.follow(0.05F, lead);
            stoodUp |= brain.sitAmount() < 0.05F;
            played |= brain.body().habit() != null;
        }
        assertTrue(stoodUp && played, "stands up for its habit");
        for (int i = 0; i < 200; i++) brain.follow(0.05F, lead);
        assertEquals(1.0F, brain.sitAmount(), "and sits down again");

        lead.close = true;
        for (int i = 0; i < 40; i++) brain.follow(0.05F, lead);
        assertTrue(brain.pos.x < 1.8F && brain.pos.x > 1.5F, "a step forward to your hand");
        lead.close = false;
        for (int i = 0; i < 40; i++) brain.follow(0.05F, lead);
        assertEquals(2.0F, brain.pos.x);

        lead.stride = 1.0F;
        lead.sit = 0.0F;
        brain.showOff();
        brain.follow(0.05F, lead);
        lead.stride = 0.0F;
        for (int i = 0; i < 40; i++) {
            brain.follow(0.05F, lead);
            assertNull(brain.body().habit(), "busy when asked, so it forgets about it");
        }
    }
}
