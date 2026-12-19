package io.github.aaronateataco.petsandpals.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsClientInitializer;
import io.github.aaronateataco.petsandpals.gui.MenagerieScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * In-game tests: a real Minecraft client opens a singleplayer world and checks the pet and the
 * Menagerie the way a player would. Run with {@code ./gradlew runClientGameTest}; CI runs it
 * headless and keeps the screenshots (build/run/clientGameTest/screenshots) as an artifact.
 */
public class PetsClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            // wait for the world and player, plus a moment for chunks to draw (the chunk-render
            // wait helper was renamed between Fabric API versions, so plain ticks keep this portable)
            context.waitFor(client -> client.level != null && client.player != null, 600);
            context.waitTicks(60);

            // a fox, switched on: one of the four pets public builds offer
            context.runOnClient(client -> {
                Central.CONFIG.activePet = "fox";
                Central.CONFIG.petOn = true;
                Central.summonPet();
            });
            context.waitFor(client -> pet() != null, 200);
            context.waitTicks(60);
            context.takeScreenshot("pets-and-pals-world-with-pet");

            // the pet walks with you: after a few seconds it is near the player
            double settled = context.computeOnClient(PetsClientGameTest::petDistance);
            check(settled < 12, "pet should stay near the player, but is " + settled + " blocks away");

            // "Call Pet to You": send the pet far away, press the key, it is back at your side
            context.runOnClient(client -> {
                bind(PetsClientInitializer.CALL_PET_KEY, "key.keyboard.k");
                bind(PetsClientInitializer.TOGGLE_PET_KEY, "key.keyboard.j");
                Entity pet = pet();
                if (pet == null) throw new AssertionError("pet vanished before the Call Pet check");
                pet.setPos(pet.getX() + 40, pet.getY(), pet.getZ() + 40);
            });
            double away = context.computeOnClient(PetsClientGameTest::petDistance);
            check(away > 30 && away < 1000, "pet should be about 56 blocks away, but is " + away);
            context.getInput().pressKey(PetsClientInitializer.CALL_PET_KEY);
            context.waitTicks(10);
            double called = context.computeOnClient(PetsClientGameTest::petDistance);
            check(called < 8, "Call Pet key should bring the pet back, but it is " + called + " blocks away");

            // "Turn Pet On/Off": off removes the pet, on brings it back
            context.getInput().pressKey(PetsClientInitializer.TOGGLE_PET_KEY);
            context.waitTicks(5);
            check(!context.computeOnClient(client -> Boolean.TRUE.equals(Central.CONFIG.petOn)), "toggle key should turn the pet off");
            check(context.computeOnClient(client -> pet() == null), "pet should be gone while off");
            context.getInput().pressKey(PetsClientInitializer.TOGGLE_PET_KEY);
            context.waitFor(client -> pet() != null, 100);
            check(context.computeOnClient(client -> Boolean.TRUE.equals(Central.CONFIG.petOn)), "toggle key should turn the pet back on");

            // every public pet shows up on the Menagerie's preview stage
            for (String species : List.of("fox", "cat", "bee", "copper_golem")) {
                context.runOnClient(client -> {
                    Central.CONFIG.activePet = species;
                    Central.summonPet();
                });
                context.waitFor(client -> pet() != null, 100);
                // straight after Summon: the pet is still hidden in its spawn animation, and the
                // Menagerie (which pauses the game) must show it anyway
                context.runOnClient(client -> {
                    Entity pet = pet();
                    System.out.println("[pets-and-pals-gametest] " + species + ": " + pet.getClass().getName()
                            + " invisible=" + pet.isInvisible() + " removed=" + pet.isRemoved()
                            + " inLevel=" + (pet.level() == client.level) + " pos=" + pet.position()
                            + " renderer=" + client.getEntityRenderDispatcher().getRenderer(pet).getClass().getName());
                });
                context.setScreen(() -> new MenagerieScreen(null));
                context.waitTicks(10);
                context.takeScreenshot("pets-and-pals-preview-" + species);
                context.setScreen(() -> null);
            }
            context.runOnClient(client -> {
                Central.CONFIG.activePet = "fox";
                Central.summonPet();
            });

            // the Menagerie fits on screen at every GUI scale a player is likely to use
            checkMenagerie(context, 854, 480, 2, "pets-and-pals-menagerie-854x480-scale2");
            checkMenagerie(context, 1920, 1080, 3, "pets-and-pals-menagerie-1080p-scale3");
            checkMenagerie(context, 1920, 1080, 4, "pets-and-pals-menagerie-1080p-scale4");
            checkMenagerie(context, 1366, 768, 3, "pets-and-pals-menagerie-768p-scale3");
            context.getInput().resizeWindow(854, 480);
            context.runOnClient(client -> client.options.guiScale().set(0));
        }
    }

    private static void checkMenagerie(ClientGameTestContext context, int width, int height, int scale, String shot) {
        context.runOnClient(client -> client.options.guiScale().set(scale));
        context.getInput().resizeWindow(width, height);
        context.setScreen(() -> new MenagerieScreen(null));
        context.waitTicks(20);
        context.takeScreenshot(shot);
        List<String> problems = context.computeOnClient(PetsClientGameTest::layoutProblems);
        context.setScreen(() -> null);
        check(problems.isEmpty(), "Menagerie at " + width + "x" + height + " GUI scale " + scale
                + " has layout problems:\n  " + String.join("\n  ", problems));
    }

    /** Visible widgets that run off the screen or overlap each other. */
    private static List<String> layoutProblems(Minecraft client) {
        Screen screen = io.github.aaronateataco.petsandpals.ClientCompat.screen(client);
        List<String> problems = new ArrayList<>();
        if (screen == null) {
            problems.add("no screen open");
            return problems;
        }
        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && io.github.aaronateataco.petsandpals.ClientCompat.isVisible(widget)) widgets.add(widget);
        }
        for (AbstractWidget w : widgets) {
            if (w.getX() < 0 || w.getY() < 0 || w.getX() + w.getWidth() > screen.width
                    || w.getY() + w.getHeight() > screen.height) {
                problems.add(describe(w) + " is off the " + screen.width + "x" + screen.height + " screen");
            }
        }
        for (int i = 0; i < widgets.size(); i++) {
            for (int j = i + 1; j < widgets.size(); j++) {
                AbstractWidget a = widgets.get(i);
                AbstractWidget b = widgets.get(j);
                if (a.getX() < b.getX() + b.getWidth() && b.getX() < a.getX() + a.getWidth()
                        && a.getY() < b.getY() + b.getHeight() && b.getY() < a.getY() + a.getHeight()) {
                    problems.add(describe(a) + " overlaps " + describe(b));
                }
            }
        }
        return problems;
    }

    private static String describe(AbstractWidget w) {
        return "'" + w.getMessage().getString() + "' [" + w.getX() + "," + w.getY() + " "
                + w.getWidth() + "x" + w.getHeight() + "]";
    }

    private static void bind(KeyMapping mapping, String key) {
        mapping.setKey(InputConstants.getKey(key));
        KeyMapping.resetMapping();
    }

    private static Entity pet() {
        for (Entity entity : Central.summonedEntity) {
            if (entity instanceof LivingEntity && !entity.isRemoved()) return entity;
        }
        return null;
    }

    private static double petDistance(Minecraft client) {
        Entity pet = pet();
        if (pet == null || client.player == null) return Double.MAX_VALUE;
        return pet.distanceTo(client.player);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
