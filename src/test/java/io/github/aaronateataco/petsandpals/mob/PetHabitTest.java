package io.github.aaronateataco.petsandpals.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetHabitTest {

    /** Degrees away from facing the usual way, whole turns ignored. */
    private static float offTurn(float degrees) {
        return Math.abs((float) Math.IEEEremainder(degrees, 360.0));
    }

    @Test
    void everyHabitStartsAndEndsAtTheNormalPose() {
        for (PetHabit habit : PetHabit.values()) {
            for (float t : new float[] {0.0F, 1.0F}) {
                assertEquals(0.0F, offTurn(habit.pitch(t)), 0.01F, habit + " pitch at " + t);
                assertEquals(0.0F, offTurn(habit.yaw(t)), 0.01F, habit + " yaw at " + t);
                assertEquals(0.0F, habit.roll(t), 0.01F, habit + " roll at " + t);
                assertEquals(0.0F, habit.height(t), 0.01F, habit + " height at " + t);
            }
        }
    }

    @Test
    void everyHabitIsVisibleButNeverJumps() {
        for (PetHabit habit : PetHabit.values()) {
            float most = 0;
            for (int i = 0; i < habit.ticks; i++) {
                float a = (float) i / habit.ticks, b = (float) (i + 1) / habit.ticks;
                most = Math.max(most, Math.max(Math.abs(habit.pitch(a)), Math.max(Math.abs(habit.yaw(a)),
                        Math.abs(habit.roll(a)))));
                assertTrue(Math.abs(habit.pitch(b) - habit.pitch(a)) < 30.0F, habit + " pitch jumps at " + a);
                assertTrue(Math.abs(habit.yaw(b) - habit.yaw(a)) < 30.0F, habit + " yaw jumps at " + a);
                assertTrue(Math.abs(habit.roll(b) - habit.roll(a)) < 20.0F, habit + " roll jumps at " + a);
                assertTrue(Math.abs(habit.height(b) - habit.height(a)) < 0.1F, habit + " height jumps at " + a);
            }
            assertTrue(most > 8.0F, habit + " barely moves");
        }
    }

    @Test
    void theBodyPlaysAHabitOnceAndSettles() {
        PetBody body = new PetBody();
        body.play(PetHabit.WOLF);
        for (int i = 0; i < PetHabit.WOLF.ticks - 1; i++) body.tick(true, true, 0, 0, false);
        assertEquals(PetHabit.WOLF, body.habit());
        body.tick(true, true, 0, 0, false);
        assertNull(body.habit());
        assertEquals(0.0F, body.yaw(0.5F));
        assertEquals(0.0F, body.roll(0.5F), 0.001F);
    }

    @Test
    void theReadyPetsHaveHabits() {
        for (String species : new String[] {"coppergolem", "fox", "cat", "bee", "wolf", "rabbit", "parrot",
                "axolotl", "chicken", "panda"}) {
            assertNotNull(PetHabit.of(species), species);
        }
        // "any mob" pets fall back on ANY, but only when asked to
        assertNull(PetHabit.of("ghast"));
    }
}
