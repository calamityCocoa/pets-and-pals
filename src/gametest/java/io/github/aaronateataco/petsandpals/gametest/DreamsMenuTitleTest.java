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
        String moving = System.getenv("PETS_TITLE_MOTION");
        if (moving != null && !moving.isBlank()) { // its own job, the films take a while
            for (String pet : moving.split(" ")) motion(context, pet);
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
            context.runOnClient(client -> setScene("room"));
            seconds(context, 3);
            for (String pet : List.of("cat", "wolf", "rabbit")) film(context, pet);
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
        campfire(context);
        if (!missing.isEmpty()) throw new AssertionError("no pet on the title screen for " + missing);

        context.runOnClient(client -> setScene("room"));
        seconds(context, 3);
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

    /**
     * The scene with a wolf and a fox: your pet takes over from them, or one of them looks like
     * it. Goes through what the scene does with its animals and takes pictures on the way.
     */
    private static void campfire(ClientGameTestContext context) {
        context.runOnClient(client -> setScene("campfire_night"));
        seconds(context, 3);
        for (String pet : List.of("cat", "bee", "copper_golem", "rabbit", "parrot", "axolotl", "chicken", "panda")) {
            boolean[] speaks = context.computeOnClient(client -> new boolean[]{TitlePet.voiceOf(pet, false) != null, TitlePet.voiceOf(pet, true) != null});
            System.out.println("[pets-and-pals-title] voice of " + pet + ": calm " + speaks[0] + ", hurt " + speaks[1]);
            // copper golems only clank when they're hit
            if (!speaks[1] || !speaks[0] && !pet.equals("copper_golem")) throw new AssertionError("no voice for the " + pet);
        }
        boolean film = "1".equals(System.getenv("PETS_TITLE_FILM"));
        List<String> pets = film ? List.of("cat", "fox", "wolf", "bee", "copper_golem", "rabbit", "parrot", "axolotl", "chicken", "panda") : List.of("cat", "fox", "wolf");
        for (String pet : pets) {
            boolean own = pet.equals("fox") || pet.equals("wolf");
            context.runOnClient(client -> {
                Central.CONFIG.activePet = pet;
                Central.CONFIG.foxSkin = "snow";
                Central.CONFIG.wolfSkin = "black";
                Central.CONFIG.outfits = "cat=top_hat-bow_tie-red;fox=straw_hat-bandana-blue;wolf=top_hat-bandana-red";
            });
            seconds(context, 2);
            String role = context.computeOnClient(client -> TitlePet.role(scene()));
            if (!role.equals(own ? "dressed" : "instead")) throw new AssertionError(pet + " is " + role + " by the campfire");
            if (pet.equals("fox")) {
                String asleep = context.computeOnClient(client -> io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitleStandIn.skin(
                        net.minecraft.resources.Identifier.withDefaultNamespace("textures/entity/fox/fox_sleep.png")).toString());
                if (!asleep.contains("snow") || !asleep.contains("sleep")) throw new AssertionError("a sleeping snow fox is drawn as " + asleep);
            }
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(8 * 300, 4 * 225, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.nio.file.Path folder = null;
            String animal = pet.equals("fox") ? "fox" : "wolf";
            List<String> acts = own ? List.of("startPet " + animal, "startPounce", "hit " + animal, "baby")
                    : List.of("startPet fox", "startHowl", "hit " + animal, "startChase wolf fox");
            for (int row = 0; row < acts.size(); row++) {
                String[] act = acts.get(row).split(" ");
                context.runOnClient(client -> tell(act));
                if (act[0].equals("startPet") && !own) {
                    Object petted = context.computeOnClient(client -> field(field(scene(), "animals"), "petted") == field(field(scene(), "animals"), "wolf"));
                    if (!Boolean.TRUE.equals(petted)) throw new AssertionError("petting the hidden fox should pet the " + pet);
                }
                for (int column = 0; column < 8; column++) {
                    milliseconds(context, act[0].equals("hit") ? 150 : 550);
                    folder = frame(context, sheet, column, row);
                }
                seconds(context, act[0].equals("startPet") ? 4 : act[0].equals("startPounce") ? 14 : 1);
                context.runOnClient(client -> Central.CONFIG.isBaby = false);
            }
            try {
                javax.imageio.ImageIO.write(sheet, "png", folder.resolve("title-camp-" + pet + ".png").toFile());
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
            seconds(context, 8); // back from the run
            shoot(context, "camp-" + pet);
        }
        // the menu's own two are back without a title pet
        context.runOnClient(client -> Central.CONFIG.titlePet = false);
        seconds(context, 2);
        context.takeScreenshot("title-camp-off");
        context.runOnClient(client -> Central.CONFIG.titlePet = true);
    }

    /**
     * Frame after frame of a walk, being petted, a habit, a snowball and the end of a run, with
     * the numbers behind them in the log. Stills look fine when a pet slides or jitters.
     */
    private static void motion(ClientGameTestContext context, String pet) {
        context.runOnClient(client -> {
            setScene("campfire_night");
            Central.CONFIG.activePet = pet;
            Central.CONFIG.titlePet = !pet.equals("wolf"); // the menu's own, to compare with
        });
        seconds(context, 5);
        String[] acts = {"wander", "startPet wolf", "startHowl", "hit wolf", "startChase wolf fox"};
        int columns = 14;
        java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(columns * 200, acts.length * 2 * 150, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D pen = sheet.createGraphics();
        java.nio.file.Path folder = null;
        try {
            for (int act = 0; act < acts.length; act++) {
                String[] what = acts[act].split(" ");
                context.runOnClient(client -> tell(what));
                if (what[0].equals("startChase")) seconds(context, 6);
                for (int i = 0; i < columns * 2; i++) {
                    context.waitTick();
                    String now = context.computeOnClient(client -> numbers());
                    System.out.println("[pets-and-pals-motion] " + pet + " " + what[0] + " " + now);
                    java.nio.file.Path shot = context.takeScreenshot("frame");
                    folder = shot.getParent();
                    java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(shot.toFile());
                    int x = i % columns * 200, y = (act * 2 + i / columns) * 150;
                    pen.drawImage(image, x, y, x + 200, y + 150, 640, 270, 1200, 690, null);
                    java.nio.file.Files.delete(shot);
                }
                seconds(context, 6);
            }
            javax.imageio.ImageIO.write(sheet, "png", folder.resolve("title-motion-" + pet + ".png").toFile());
        } catch (java.io.IOException e) {
            throw new AssertionError("couldn't film the pet", e);
        }
        context.runOnClient(client -> Central.CONFIG.titlePet = true);
    }

    private static String numbers() {
        Object animals = field(scene(), "animals"), wolf = field(animals, "wolf");
        org.joml.Vector3f at = (org.joml.Vector3f) field(wolf, "pos");
        String line = String.format(java.util.Locale.ROOT, "%d %s wolf %.3f %.3f yaw %.1f swing %.2f %.2f hop %.3f %s", System.currentTimeMillis() % 1000000,
                field(animals, "scene"), at.x, at.z, (float) field(wolf, "yaw"), (float) field(wolf, "swing"), (float) field(wolf, "swingAmount"), (float) field(wolf, "hop"), field(wolf, "pose"));
        TitlePetBrain brain = TitlePet.brain();
        return brain == null ? line : line + String.format(java.util.Locale.ROOT, " pet %.3f %.3f yaw %.1f legs %.2f %.2f lift %.3f sit %.2f tall %.3f roll %.1f", brain.pos.x, brain.pos.z, brain.yaw,
                brain.limbPos, brain.limbSpeed, brain.lift(), brain.sitAmount(), brain.body().heightScale(brain.partialTick()), brain.body().roll(brain.partialTick()));
    }

    /** Makes Dreams Menu's campfire scene do one of its things now. */
    private static void tell(String... act) {
        if (act[0].equals("baby")) {
            Central.CONFIG.isBaby = true;
            return;
        }
        Object animals = field(scene(), "animals");
        if (act[0].equals("wander")) {
            try {
                java.lang.reflect.Field next = animals.getClass().getDeclaredField("nextWander");
                next.setAccessible(true);
                next.setFloat(animals, 0.0F);
                return;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("Dreams Menu changed its strolls", e);
            }
        }
        try {
            for (java.lang.reflect.Method m : animals.getClass().getDeclaredMethods()) {
                if (!m.getName().equals(act[0])) continue;
                m.setAccessible(true);
                if (act[0].equals("hit")) {
                    m.invoke(animals, act[1].equals("wolf") ? 0 : 1, new org.joml.Vector3f((org.joml.Vector3f) field(field(animals, act[1]), "pos")), new org.joml.Vector3f(0, 0, 1));
                } else {
                    Object[] who = new Object[act.length - 1];
                    for (int i = 0; i < who.length; i++) who[i] = field(animals, act[i + 1]);
                    m.invoke(animals, who);
                }
                return;
            }
            throw new AssertionError("Dreams Menu has no " + act[0]);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu's " + act[0] + " failed", e);
        }
    }

    private static Object field(Object owner, String name) {
        try {
            java.lang.reflect.Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed " + name, e);
        }
    }

    private static Object scene() {
        try {
            return Class.forName("dreamsmenu.scene.MenuScene").getMethod("get").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Dreams Menu changed its scene", e);
        }
    }

    private static java.nio.file.Path frame(ClientGameTestContext context, java.awt.image.BufferedImage sheet, int column, int row) {
        java.nio.file.Path shot = context.takeScreenshot("frame");
        try {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(shot.toFile());
            sheet.createGraphics().drawImage(image, column * 300, row * 225, (column + 1) * 300, (row + 1) * 225, 600, 220, 1240, 700, null);
            java.nio.file.Files.delete(shot);
        } catch (java.io.IOException e) {
            throw new AssertionError("couldn't film the pet", e);
        }
        return shot.getParent();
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
            String role = TitlePet.role(scene());
            if (role.equals("dressed")) return role;
            TitlePetBrain brain = TitlePet.brain();
            return brain == null ? null : "pos=" + brain.pos + " walking=" + brain.walking() + " sitting=" + brain.sitting();
        });
        System.out.println("[pets-and-pals-title] " + name + ": " + where);
        context.takeScreenshot("title-" + name);
        if (where == null) missing.add(name);
    }

    /** Dreams Menu animates by the clock, not by ticks. */
    private static void seconds(ClientGameTestContext context, int seconds) {
        milliseconds(context, seconds * 1000L);
    }

    private static void milliseconds(ClientGameTestContext context, long time) {
        long until = System.currentTimeMillis() + time;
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
        Object scene = scene();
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
