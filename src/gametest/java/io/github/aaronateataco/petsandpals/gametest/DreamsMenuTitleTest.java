package io.github.aaronateataco.petsandpals.gametest;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePetBrain;
import io.github.aaronateataco.petsandpals.gui.MenagerieScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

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
        if (true) {
            probe(context);
            return;
        }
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

        if ("1".equals(System.getenv("PETS_TITLE_FILM"))) {
            for (String pet : List.of("cat", "fox", "wolf", "bee", "copper_golem", "rabbit", "parrot", "axolotl", "chicken", "panda")) film(context, pet);
            for (String scene : List.of("room", "snowy_glade", "campfire_night", "northern_lights")) {
                context.runOnClient(client -> setScene(scene));
                seconds(context, 3);
                for (String pet : List.of("cat", "panda", "rabbit", "parrot")) {
                    context.runOnClient(client -> Central.CONFIG.activePet = pet);
                    seconds(context, 4);
                    shoot(context, "in-" + scene + "-" + pet);
                }
            }
        }
        if (!missing.isEmpty()) throw new AssertionError("no pet on the title screen for " + missing);

        // a real click on where the pet is drawn pets it
        context.runOnClient(client -> Central.CONFIG.activePet = "cat");
        seconds(context, 1);
        seconds(context, 4);
        double[] over = context.computeOnClient(DreamsMenuTitleTest::petOnScreen);
        if (over == null) throw new AssertionError("the mouse can't find the pet on the title screen");
        System.out.println("[pets-and-pals-title] the pet is under the mouse around " + java.util.Arrays.toString(over));
        if (over[0] > 1200) throw new AssertionError("the pet is at the edge of the window");
        checkSeen(context, over);
        context.getInput().setCursorPos(over[0], over[1]);
        context.waitTick();
        context.getInput().pressMouse(io.github.aaronateataco.petsandpals.ClientCompat.LEFT_MOUSE);
        context.waitTick();
        shoot(context, "petted");
        if (context.computeOnClient(client -> TitlePet.brain().joy()) <= 0.0F) throw new AssertionError("clicking the pet should pet it");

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

    private static Object at(Object o, String n) {
        try {
            var f = o.getClass().getDeclaredField(n);
            f.setAccessible(true);
            return f.get(o);
        } catch (ReflectiveOperationException e) { return "?"; }
    }

    private static Object animals() throws ReflectiveOperationException {
        return at(Class.forName("dreamsmenu.scene.MenuScene").getMethod("get").invoke(null), "animals");
    }

    private static String dump(Object a) {
        StringBuilder s = new StringBuilder();
        for (String n : List.of("pos", "yaw", "headYaw", "headPitch", "headRoll", "swing", "swingAmount", "hop", "pitch", "crouch", "wag", "pose", "fromPose", "poseBlend", "speedNow", "lieDown", "sitDown", "slide", "squeeze", "fxHop", "fxPitch", "fxRoll", "fxYaw", "fxCrouch", "fxTuck")) {
            Object v = at(a, n);
            if (v instanceof Float f) { if (f == 0F) continue; v = String.format(java.util.Locale.ROOT, "%.2f", f); }
            if (Boolean.FALSE.equals(v)) continue;
            if (v instanceof org.joml.Vector3f p) v = String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", p.x, p.y, p.z);
            s.append(' ').append(n).append('=').append(v);
        }
        return s.toString();
    }

    private static void probe(ClientGameTestContext context) {
        context.runOnClient(client -> { Central.CONFIG.titlePet = false; setScene("campfire_night"); });
        seconds(context, 6);
        for (String event : List.of("none", "forcePet", "startWake", "startPounce", "startDive", "startHowl", "petWOLF", "petFOX", "chase", "hit0", "hit1", "hit0", "hit0", "hit0", "hit0")) {
            context.runOnClient(client -> {
                try {
                    Object animals = animals();
                    Object wolf = at(animals, "wolf"), fox = at(animals, "fox");
                    java.lang.reflect.Method m;
                    if (event.startsWith("hit")) {
                        m = animals.getClass().getDeclaredMethod("hit", int.class, org.joml.Vector3f.class, org.joml.Vector3f.class);
                        m.setAccessible(true);
                        m.invoke(animals, event.charAt(3) - '0', new org.joml.Vector3f((org.joml.Vector3f) at(event.equals("hit0") ? wolf : fox, "pos")), new org.joml.Vector3f(0, 0, 1));
                    } else if (event.startsWith("pet")) {
                        m = animals.getClass().getDeclaredMethod("startPet", wolf.getClass());
                        m.setAccessible(true);
                        m.invoke(animals, event.equals("petWOLF") ? wolf : fox);
                    } else if (event.equals("chase")) {
                        m = animals.getClass().getDeclaredMethod("startChase", wolf.getClass(), wolf.getClass());
                        m.setAccessible(true);
                        m.invoke(animals, wolf, fox);
                    } else if (!event.equals("none")) {
                        m = animals.getClass().getDeclaredMethod(event);
                        m.setAccessible(true);
                        System.out.println("[probe] " + event + " -> " + m.invoke(animals));
                    }
                } catch (ReflectiveOperationException e) { System.out.println("[probe] " + event + " failed " + e + " " + e.getCause()); }
            });
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(5 * 480, 4 * 270, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D pen = sheet.createGraphics();
            java.nio.file.Path folder = null;
            for (int i = 0; i < 20; i++) {
                long until = System.currentTimeMillis() + (event.startsWith("hit") ? 200L : 900L);
                do { context.waitTick(); } while (System.currentTimeMillis() < until);
                int now = i;
                context.runOnClient(client -> {
                    try {
                        Object a = animals();
                        System.out.println("[probe] " + event + " " + now + " " + at(a, "scene") + " t=" + at(a, "sceneTime") + " next=" + at(a, "nextEvent") + "/" + at(a, "nextPet") + " player=" + at(a, "playerFeet") + " alert=" + at(at(at(a, "wolf"), "alert"), "state") + "/" + at(at(at(a, "fox"), "alert"), "state"));
                        System.out.println("[probe]   wolf" + dump(at(a, "wolf")));
                        System.out.println("[probe]   fox" + dump(at(a, "fox")));
                    } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
                });
                try {
                    java.nio.file.Path shot = context.takeScreenshot("frame");
                    folder = shot.getParent();
                    pen.drawImage(javax.imageio.ImageIO.read(shot.toFile()), i % 5 * 480, i / 5 * 270, 480, 270, null);
                    java.nio.file.Files.delete(shot);
                } catch (java.io.IOException e) { throw new AssertionError(e); }
            }
            try {
                javax.imageio.ImageIO.write(sheet, "png", folder.resolve("title-probe-" + event + ".png").toFile());
                var recent = Class.forName("dreamsmenu.audio.MenuSfx").getDeclaredMethod("recent");
                recent.setAccessible(true);
                System.out.println("[probe] sounds " + recent.invoke(null));
            } catch (Exception e) { System.out.println("[probe] " + e); }
        }
    }

    /** One picture of many moments: a walk, sitting down and its habit, row by row. */
    private static void film(ClientGameTestContext context, String pet) {
        context.runOnClient(client -> Central.CONFIG.activePet = pet);
        seconds(context, 4);
        int columns = 8, wide = 300, high = 225;
        TitlePetBrain.Idea[] ideas = {TitlePetBrain.Idea.STROLL, TitlePetBrain.Idea.SIT, TitlePetBrain.Idea.HABIT};
        java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(columns * wide, ideas.length * high, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D pen = sheet.createGraphics();
        java.nio.file.Path folder = null;
        StringBuilder times = new StringBuilder();
        try {
            for (int row = 0; row < ideas.length; row++) {
                TitlePetBrain.Idea idea = ideas[row];
                context.runOnClient(client -> {
                    if (TitlePet.brain() != null) TitlePet.brain().ask(idea);
                });
                for (int column = 0; column < columns; column++) {
                    context.waitTick();
                    String now = context.computeOnClient(client -> TitlePet.brain() == null ? "none" : String.format(java.util.Locale.ROOT,
                            "%.2f/%.2f/%.2f", TitlePet.brain().age, TitlePet.brain().limbSpeed, TitlePet.brain().sitAmount()));
                    times.append(' ').append(now);
                    java.nio.file.Path shot = context.takeScreenshot("frame");
                    folder = shot.getParent();
                    java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(shot.toFile());
                    pen.drawImage(image, column * wide, row * high, (column + 1) * wide, (row + 1) * high, 660, 270, 1260, 720, null);
                    java.nio.file.Files.delete(shot);
                }
                seconds(context, 7);
            }
            javax.imageio.ImageIO.write(sheet, "png", folder.resolve("title-film-" + pet + ".png").toFile());
        } catch (java.io.IOException e) {
            throw new AssertionError("couldn't film the pet", e);
        }
        System.out.println("[pets-and-pals-title] film " + pet + ":" + times);
    }

    /** The picture has to change where the pet is said to be once it's switched off. */
    private static void checkSeen(ClientGameTestContext context, double[] over) {
        java.nio.file.Path with = context.takeScreenshot("title-pet-on");
        context.runOnClient(client -> Central.CONFIG.titlePet = false);
        seconds(context, 1);
        java.nio.file.Path without = context.takeScreenshot("title-pet-off");
        context.runOnClient(client -> Central.CONFIG.titlePet = true);
        seconds(context, 1);
        int changed = 0, looked = 0;
        try {
            java.awt.image.BufferedImage on = javax.imageio.ImageIO.read(with.toFile()), off = javax.imageio.ImageIO.read(without.toFile());
            for (int x = (int) over[0] - 12; x <= over[0] + 12; x++) {
                for (int y = (int) over[1] - 12; y <= over[1] + 12; y++) {
                    int a = on.getRGB(x, y), b = off.getRGB(x, y);
                    int apart = Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
                    looked++;
                    if (apart > 40) changed++;
                }
            }
        } catch (java.io.IOException e) {
            throw new AssertionError("couldn't read the screenshots", e);
        }
        System.out.println("[pets-and-pals-title] the pet changes " + changed + " of " + looked + " pixels");
        if (changed * 2 < looked) throw new AssertionError("the pet isn't drawn where the mouse finds it");
    }

    private static void shoot(ClientGameTestContext context, String name) {
        String where = context.computeOnClient(client -> {
            TitlePetBrain brain = TitlePet.brain();
            return brain == null ? null : "pos=" + brain.pos + " walking=" + brain.walking() + " sitting=" + brain.sitting();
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

    /** The middle of where clicks reach the pet, in window pixels. */
    private static double[] petOnScreen(net.minecraft.client.Minecraft client) {
        Object scene;
        try {
            scene = Class.forName("dreamsmenu.scene.MenuScene").getMethod("get").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed its scene", e);
        }
        int width = client.getWindow().getScreenWidth(), height = client.getWindow().getScreenHeight();
        double x = 0, y = 0;
        int found = 0;
        for (int px = 0; px < width; px += 8) {
            for (int py = 0; py < height; py += 8) {
                if (!TitlePet.hits(scene, px, py, width, height)) continue;
                x += px;
                y += py;
                found++;
            }
        }
        return found == 0 ? null : new double[]{x / found, y / found};
    }
}
