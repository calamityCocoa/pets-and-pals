package io.github.aaronateataco.petsandpals.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetBodyTest {

    private static void idle(PetBody body, int ticks) {
        for (int i = 0; i < ticks; i++) body.tick(true, true, 0, 0, false);
    }

    @Test
    void breathingIsSubtle() {
        PetBody body = new PetBody();
        float min = 2, max = 0;
        for (int i = 0; i < 200; i++) {
            idle(body, 1);
            min = Math.min(min, body.heightScale(0.5F));
            max = Math.max(max, body.heightScale(0.5F));
        }
        assertTrue(max - min > 0.01F && max - min < 0.04F, min + ".." + max);
        assertEquals(0.0F, body.roll(0.5F), 0.001F);
        assertEquals(0.0F, body.pitch(0.5F), 0.001F);
    }

    @Test
    void landingSquashesThenSettles() {
        PetBody body = new PetBody();
        for (int i = 0; i < 10; i++) body.tick(true, false, -0.5, 0, false);
        float lowest = 1;
        for (int i = 0; i < 10; i++) {
            idle(body, 1);
            lowest = Math.min(lowest, body.heightScale(1.0F));
        }
        assertTrue(lowest < 0.95F, "squash " + lowest);
        assertTrue(lowest > 0.7F, "squash " + lowest);
        idle(body, 40);
        assertEquals(1.0F, body.heightScale(1.0F), 0.02F);
    }

    @Test
    void aFlipGoesAllTheWayRoundAndEnds() {
        PetBody body = new PetBody();
        body.flip();
        float last = 0;
        for (int i = 0; i < PetBody.FLIP_TICKS - 1; i++) {
            idle(body, 1);
            float pitch = body.pitch(0.0F);
            assertTrue(pitch >= last, "the flip went backwards");
            last = pitch;
        }
        assertTrue(last > 340.0F, "only reached " + last);
        idle(body, 1);
        assertFalse(body.isFlipping());
        assertEquals(0.0F, body.pitch(0.0F), 0.001F);
    }

    @Test
    void shakesStayWithinReasonAndStop() {
        PetBody body = new PetBody();
        body.shake();
        float most = 0;
        for (int i = 0; i < PetBody.SHAKE_TICKS; i++) {
            idle(body, 1);
            most = Math.max(most, Math.abs(body.roll(0.3F)));
        }
        assertTrue(most > 6.0F && most <= 13.0F, "shook by " + most);
        idle(body, 1);
        assertEquals(0.0F, body.roll(0.3F), 0.001F);
    }

    @Test
    void movementsNeverJumpBetweenFrames() {
        // the end of one tick and the start of the next must match, or the pet jitters
        PetBody body = new PetBody();
        body.shake();
        body.nibble();
        body.tilt();
        body.wiggle();
        body.flip();
        for (int i = 0; i < 60; i++) {
            float roll = body.roll(1.0F), pitch = body.pitch(1.0F), height = body.heightScale(1.0F);
            body.tick(true, i % 20 > 5, i % 20 > 5 ? 0 : -0.3, (i / 10) % 2 * 12, false);
            assertEquals(roll, body.roll(0.0F), 0.01F, "roll at tick " + i);
            float turn = Math.abs(pitch - body.pitch(0.0F)) % 360.0F;
            assertEquals(0.0F, Math.min(turn, 360.0F - turn), 0.01F, "pitch at tick " + i);
            assertEquals(height, body.heightScale(0.0F), 0.001F, "height at tick " + i);
        }
    }

    @Test
    void livelyMoodsOffKeepsOnlyTricks() {
        PetBody body = new PetBody();
        body.setDrooping(true);
        body.shake();
        body.tick(false, false, -1.0, 40, false);
        assertEquals(1.0F, body.heightScale(0.5F));
        assertEquals(0.0F, body.roll(0.5F));
        body.flip();
        body.tick(false, true, 0, 0, false);
        body.tick(false, true, 0, 0, false);
        assertTrue(body.pitch(0.0F) > 0.0F);
    }
}
