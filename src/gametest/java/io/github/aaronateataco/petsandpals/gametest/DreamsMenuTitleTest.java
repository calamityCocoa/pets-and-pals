package io.github.aaronateataco.petsandpals.gametest;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePetBrain;
import io.github.aaronateataco.petsandpals.gui.MenagerieScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.joml.Vector3f;

import java.util.List;

/**
 * Your pet on Dreams Menu's title screen, with the real Dreams Menu installed (see the
 * dreams-menu workflow): it must be there in every scene, for every ready pet, and like clicks.
 */
final class DreamsMenuTitleTest {

    private DreamsMenuTitleTest() {}

    private static final List<String> missing = new java.util.ArrayList<>();

    static void run(ClientGameTestContext context) {
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(client -> {
            Central.CONFIG.petOn = true;
            Central.CONFIG.activePet = "cat";
            Central.CONFIG.catSkin = "calico";
            Central.CONFIG.outfits = "cat=top_hat-bow_tie-red;fox=straw_hat-bandana-blue";
        });
        // past the question about face animations that Dreams Menu asks on its first launch
        context.runOnClient(client -> skipFirstLaunch());
        context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
        seconds(context, 12); // the first time, the camera flies in
        for (String scene : List.of("room", "snowy_glade", "campfire_night", "northern_lights")) {
            context.runOnClient(client -> setScene(scene));
            seconds(context, 6);
            shoot(context, "scene-" + scene);
        }
        for (String pet : List.of("fox", "wolf", "bee", "copper_golem", "rabbit", "parrot", "axolotl", "chicken", "panda")) {
            context.runOnClient(client -> Central.CONFIG.activePet = pet);
            seconds(context, 2);
            shoot(context, "pet-" + pet);
        }

        if (!missing.isEmpty()) throw new AssertionError("no pet on the title screen for " + missing);

        // a click on where the pet is drawn pets it
        context.runOnClient(client -> Central.CONFIG.activePet = "cat");
        seconds(context, 1);
        boolean petted = context.computeOnClient(client -> {
            Vector3f eye = TitlePet.eye();
            Vector3f ray = new Vector3f(TitlePet.brain().pos).add(0.0F, 0.35F, 0.0F).sub(eye).normalize();
            return TitlePet.click(animals(), eye, ray) && TitlePet.brain().joy() > 0.9F;
        });
        if (!petted) throw new AssertionError("clicking the pet on the title screen should pet it");
        shoot(context, "petted");

        context.runOnClient(client -> Central.CONFIG.titlePet = false);
        if (context.computeOnClient(client -> TitlePet.brain() != null)) throw new AssertionError("Title pet: OFF should hide it");
        context.runOnClient(client -> Central.CONFIG.titlePet = true);
        context.setScreen(() -> {
            MenagerieScreen screen = new MenagerieScreen(null);
            return screen;
        });
        context.waitTicks(5);
        context.runOnClient(client -> ((MenagerieScreen) io.github.aaronateataco.petsandpals.ClientCompat.screen(client)).showTab("settings"));
        context.waitTicks(5);
        context.takeScreenshot("title-menagerie-settings");
        context.setScreen(() -> null);
    }

    private static void shoot(ClientGameTestContext context, String name) {
        String where = context.computeOnClient(client -> {
            TitlePetBrain brain = TitlePet.brain();
            return brain == null ? null : "pos=" + brain.pos + " eye=" + TitlePet.eye() + " walking=" + brain.walking() + " sitting=" + brain.sitting();
        });
        System.out.println("[pets-and-pals-title] " + name + ": " + where);
        context.takeScreenshot("title-" + name);
        if (where == null) missing.add(name);
    }

    /** Dreams Menu animates by the clock, not by ticks. */
    private static void seconds(ClientGameTestContext context, int seconds) {
        long until = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < until) context.waitTick();
    }

    private static void setScene(String scene) {
        try {
            Class.forName("dreamsmenu.DreamsMenuConfig").getMethod("setScene", String.class).invoke(null, scene);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed its scene setting", e);
        }
    }

    private static void skipFirstLaunch() {
        try {
            Class<?> config = Class.forName("dreamsmenu.DreamsMenuConfig");
            Object values = config.getMethod("values").invoke(null);
            values.getClass().getField("firstLaunchDone").setBoolean(values, true);
            config.getMethod("save").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed its first launch setting", e);
        }
    }

    private static Object animals() {
        try {
            var current = Class.forName("dreamsmenu.scene.MenuAnimals").getDeclaredMethod("current");
            current.setAccessible(true);
            return current.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed its animals", e);
        }
    }
}
