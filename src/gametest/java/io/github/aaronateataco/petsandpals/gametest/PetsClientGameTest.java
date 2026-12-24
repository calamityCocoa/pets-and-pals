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

    private static final List<String> PUBLIC_PETS = List.of("fox", "cat", "bee", "copper_golem",
            "wolf", "rabbit", "parrot", "axolotl", "chicken", "panda");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getenv("PETS_TITLE_SHOTS") != null) {
            DreamsMenuTitleTest.run(context);
            return;
        }
        // pottering and naps would move the pet between screenshots; tricks are still tried below
        io.github.aaronateataco.petsandpals.mob.AbstractPet.lifelike = () -> false;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            // wait for the world and player, plus a moment for chunks to draw (the chunk-render
            // wait helper was renamed between Fabric API versions, so plain ticks keep this portable)
            context.waitFor(client -> client.level != null && client.player != null, 600);
            context.waitTicks(60);

            // a fox, switched on: one of the pets public builds offer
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

            // every trick runs without crashing, and the sit trick wears off by itself
            context.runOnClient(client -> {
                for (io.github.aaronateataco.petsandpals.mob.PetLife.Trick trick
                        : io.github.aaronateataco.petsandpals.mob.PetLife.Trick.values()) {
                    if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) p.life().doTrick(trick);
                }
            });
            context.waitTicks(80);
            boolean stillSitting = context.computeOnClient(client ->
                    pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p && p.isOrderedToSit());
            check(!stillSitting, "the sit trick should end by itself");

            checkCombatTuck(context, singleplayer);
            checkJukeboxDance(context, singleplayer);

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
            for (String species : PUBLIC_PETS) {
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

            context.runOnClient(client -> {
                Central.CONFIG.friendship = "fox=300";
                Central.CONFIG.outfits = "fox=straw_hat-bandana-blue";
                Central.CONFIG.looks = new ArrayList<>(List.of(
                        "fox;red;adult;straw_hat-bandana-blue;spruce;none;fav;Farm fox",
                        "fox;snow;adult;winter_hat-scarf-red;spruce;red;fav;Snow day",
                        "cat;calico;adult;top_hat-bow_tie-purple;oak;none;;Dinner cat",
                        "wolf;black;baby;none-scarf-cyan;oak;none;;Pup",
                        "panda;brown;adult;flower_crown-none-red;oak;none;;Spring",
                        "copper_golem;oxidized;adult;crown-none-red;oak;none;;Old king",
                        "chicken;warm;baby;none-bell_collar-red;oak;none;;Chick"));
            });
            // the Menagerie fits on screen at every GUI scale a player is likely to use
            checkMenagerie(context, 854, 480, 2, "pets-and-pals-menagerie-854x480-scale2");
            checkMenagerie(context, 1920, 1080, 3, "pets-and-pals-menagerie-1080p-scale3");
            checkMenagerie(context, 1920, 1080, 4, "pets-and-pals-menagerie-1080p-scale4");
            checkMenagerie(context, 1366, 768, 3, "pets-and-pals-menagerie-768p-scale3");

            readmeShots(context, singleplayer);
            context.getInput().resizeWindow(854, 480);
            context.runOnClient(client -> client.options.guiScale().set(0));
        }
    }

    private static final String[][] OUTFITS = {
            {"winter_hat-scarf-red", "wizard_hat-bandana-purple"},
            {"straw_hat-bandana-blue", "top_hat-bow_tie-red"},
            {"flower_crown-bell_collar-red", "crown-scarf-lime"},
    };

    private static boolean tucked(Minecraft client) {
        return pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p && p.isOrbMode();
    }

    /** The pet stays out while you merely hold a sword, and tucks away for a real fight. */
    private static void checkCombatTuck(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
        singleplayer.getServer().runCommand("difficulty normal");
        singleplayer.getServer().runCommand("time set 18000");
        singleplayer.getServer().runCommand("gamemode survival @a");
        singleplayer.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword");
        singleplayer.getServer().runCommand("effect give @a minecraft:resistance 60 4");
        context.waitFor(client -> !client.player.getAbilities().invulnerable
                && !client.player.getMainHandItem().isEmpty(), 100);
        context.waitTicks(40);
        check(!context.computeOnClient(PetsClientGameTest::tucked), "holding a sword should not hide the pet");
        singleplayer.getServer().runCommand("execute at @p run summon minecraft:zombie ~3 ~ ~3");
        context.waitFor(PetsClientGameTest::tucked, 300);
        singleplayer.getServer().runCommand("kill @e[type=minecraft:zombie]");
        context.waitFor(client -> !tucked(client), 400);
        singleplayer.getServer().runCommand("gamemode creative @a");
        singleplayer.getServer().runCommand("clear @a");
        singleplayer.getServer().runCommand("time set 1200");
        context.waitTicks(20);
    }

    /** A disc going into a jukebox starts a dance; taking it out ends it. */
    private static void checkJukeboxDance(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
        context.runOnClient(client -> io.github.aaronateataco.petsandpals.mob.AbstractPet.lifelike = () -> true);
        String at = context.computeOnClient(client -> {
            net.minecraft.core.BlockPos pos = client.player.blockPosition();
            return (pos.getX() + 2) + " " + pos.getY() + " " + (pos.getZ() + 2);
        });
        singleplayer.getServer().runCommand("setblock " + at + " minecraft:jukebox");
        context.waitTicks(100);
        check(!context.computeOnClient(PetsClientGameTest::dancing), "an empty jukebox is no reason to dance");
        singleplayer.getServer().runCommand("setblock " + at + " minecraft:jukebox[has_record=true]");
        context.waitFor(PetsClientGameTest::dancing, 120);
        context.waitTicks(30);
        context.takeScreenshot("pets-and-pals-jukebox-dance");
        singleplayer.getServer().runCommand("setblock " + at + " minecraft:air");
        context.waitFor(client -> !dancing(client), 120);
        context.runOnClient(client -> io.github.aaronateataco.petsandpals.mob.AbstractPet.lifelike = () -> false);
        context.waitTicks(20);
    }

    private static boolean dancing(Minecraft client) {
        return pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p && p.life().isDancing();
    }

    /**
     * Screenshots for the README: a small planted scene, the HUD hidden, the pet in front of the
     * camera, then the Menagerie's three tabs at a comfortable size. Named readme-*.
     */
    private static void readmeShots(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
        context.getInput().resizeWindow(1600, 900);
        context.runOnClient(client -> client.options.guiScale().set(3));
        String[] scene = {
                // a fresh patch of ground away from where the earlier checks ran
                "execute as @p at @p run tp @s ~60 ~ ~60 0 0",
                "time set 1200",
                "weather clear",
                "execute at @p run place feature minecraft:fancy_oak ~-6 ~ ~10",
                "execute at @p run place feature minecraft:birch ~7 ~ ~12",
                "execute at @p run place feature minecraft:oak ~-13 ~ ~17",
                "execute at @p run place feature minecraft:birch ~14 ~ ~20",
                "execute at @p run place feature minecraft:oak ~2 ~ ~24",
                "execute at @p run place feature minecraft:flower_meadow ~-1 ~ ~7",
                "execute at @p run place feature minecraft:flower_meadow ~-5 ~ ~5",
                "execute at @p run place feature minecraft:flower_meadow ~5 ~ ~9",
                "execute at @p run place feature minecraft:flower_default ~4 ~ ~5",
                "execute at @p run place feature minecraft:flower_default ~-4 ~ ~11",
                "execute at @p run place feature minecraft:patch_grass ~-3 ~ ~5",
                "execute at @p run place feature minecraft:patch_grass ~4 ~ ~8",
                "execute at @p run place feature minecraft:patch_grass ~0 ~ ~12",
        };
        for (String command : scene) {
            try {
                singleplayer.getServer().runCommand(command);
            } catch (RuntimeException e) {
                System.out.println("[pets-and-pals-gametest] scene command failed: " + command + ": " + e);
            }
        }
        context.waitTicks(80);
        boolean hudFlag = context.computeOnClient(client -> hideHud(client, true));
        // F1 does the same where the flag can't be found
        if (!hudFlag) context.getInput().pressKey(290 /* F1 */);
        posePetForReadme(context);
        context.takeScreenshot("readme-pet-in-world");
        // one shot per public pet, for the Modrinth gallery
        for (String species : PUBLIC_PETS) {
            context.runOnClient(client -> {
                Central.CONFIG.activePet = species;
                Central.summonPet();
            });
            context.waitFor(client -> pet() != null, 100);
            // let the spawn animation finish and its block vanish
            context.waitTicks(160);
            posePetForReadme(context);
            context.takeScreenshot("readme-pet-" + species);
            // halfway through a flip: upside down in the air, name tag (if any) still level
            context.runOnClient(client -> {
                if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) {
                    p.life().doTrick(io.github.aaronateataco.petsandpals.mob.PetLife.Trick.FLIP);
                }
            });
            context.waitTicks(7);
            context.takeScreenshot("flip-" + species);
            context.waitTicks(20);
            // its own idle habit, caught at two moments
            posePetForReadme(context);
            context.runOnClient(client -> {
                if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) {
                    p.life().playHabit();
                    check(p.body().habit() != null, species + " has no idle habit");
                }
            });
            context.waitTicks(12);
            context.takeScreenshot("habit-" + species + "-1");
            context.waitTicks(8);
            context.takeScreenshot("habit-" + species + "-2");
            context.waitTicks(60);
            context.runOnClient(client -> {
                if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) {
                    p.life().doTrick(io.github.aaronateataco.petsandpals.mob.PetLife.Trick.SIT);
                }
            });
            posePetForReadme(context);
            context.waitTicks(15);
            context.takeScreenshot("sit-" + species);
            context.waitTicks(40);
            // three outfits, so every item shows up on some pet
            String[] looks = OUTFITS[PUBLIC_PETS.indexOf(species) % OUTFITS.length];
            for (String look : looks) {
                context.runOnClient(client -> Central.CONFIG.outfits =
                        io.github.aaronateataco.petsandpals.outfit.HeadFit.key(species) + "=" + look);
                posePetForReadme(context);
                context.takeScreenshot("outfit-" + species + "-" + look);
            }
            context.runOnClient(client -> Central.CONFIG.outfits = "");
        }
        packPetShot(context);
        bakedPetShot(context, "minecraft:pig");
        bakedPetShot(context, "minecraft:fox");
        anyMobShots(context, "minecraft:pig");
        anyMobShots(context, "minecraft:iron_golem");
        anyMobShots(context, "minecraft:wolf");
        friendSkinShot(context);
        compatShots(context);
        context.runOnClient(client -> {
            Central.CONFIG.activePet = "fox";
            Central.summonPet();
        });
        context.waitFor(client -> pet() != null, 100);
        context.waitTicks(80);

        context.runOnClient(client -> Central.CONFIG.outfits = "fox=straw_hat-bandana-blue");
        context.getInput().setCursorPos(420, 330);
        for (String tab : List.of("pets", "locker", "style", "bond", "settings")) {
            context.setScreen(() -> new MenagerieScreen(null));
            context.runOnClient(client -> {
                if (io.github.aaronateataco.petsandpals.ClientCompat.screen(client) instanceof MenagerieScreen menagerie) {
                    menagerie.showTab(tab);
                }
            });
            context.waitTicks(10);
            context.takeScreenshot("readme-menagerie-" + tab);
            List<String> problems = context.computeOnClient(PetsClientGameTest::layoutProblems);
            check(problems.isEmpty(), "Menagerie " + tab + " tab has layout problems:\n  " + String.join("\n  ", problems));
        }
        lockerShots(context);
        context.setScreen(() -> null);
        if (hudFlag) context.runOnClient(client -> hideHud(client, false));
        else context.getInput().pressKey(290 /* F1 */);
    }

    /** Points at things in the locker (scale 3 here), so the shots show trying on and browsing looks. */
    private static void lockerShots(ClientGameTestContext context) {
        for (String what : List.of("piece 6", "piece 10", "look 1", "look 2", "look 3")) {
            context.setScreen(() -> new MenagerieScreen(null));
            int[] at = context.computeOnClient(client -> {
                MenagerieScreen menagerie = (MenagerieScreen) io.github.aaronateataco.petsandpals.ClientCompat.screen(client);
                menagerie.showTab("locker");
                return menagerie.lockerSpot(what);
            });
            context.getInput().setCursorPos(at[0] * 3, at[1] * 3);
            context.waitTicks(6);
            context.takeScreenshot("locker-" + what.replace(' ', '-'));
        }
        check("red".equals(context.computeOnClient(client -> Central.CONFIG.foxSkin)), "drawing the saved looks changed the fox's skin");
        check(!context.computeOnClient(client -> Central.CONFIG.isBaby), "drawing a baby look made the pet a baby");
    }

    /**
     * Writes a small test pack into the pets folder, loads it and photographs its pet. Faces
     * are colour-coded (front red with white eyes, back blue, top green, right yellow, left
     * magenta) so the shot shows whether every face is the right way round.
     */
    private static void packPetShot(ClientGameTestContext context) {
        boolean loaded = context.computeOnClient(client -> {
            try {
                java.nio.file.Path folder = io.github.aaronateataco.petsandpals.petpack.PetPacks.folder();
                java.nio.file.Files.createDirectories(folder);
                try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(
                        java.nio.file.Files.newOutputStream(folder.resolve("ci-critter.pet")))) {
                    out.putNextEntry(new java.util.zip.ZipEntry("pet.json"));
                    out.write(("{\"name\":\"CI Critters\",\"pets\":[{\"id\":\"critter\",\"name\":\"Critter\","
                            + "\"model\":\"critter.geo.json\",\"texture\":\"critter.png\"}]}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    out.putNextEntry(new java.util.zip.ZipEntry("critter.geo.json"));
                    out.write(CRITTER_MODEL.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    out.putNextEntry(new java.util.zip.ZipEntry("critter.png"));
                    out.write(critterTexture());
                }
                io.github.aaronateataco.petsandpals.petpack.PetPacks.loadAll();
                return io.github.aaronateataco.petsandpals.petpack.PetPacks.get("petpack:ci-critter/critter") != null;
            } catch (java.io.IOException e) {
                System.out.println("[pets-and-pals-gametest] pack setup failed: " + e);
                return false;
            }
        });
        check(loaded, "the test pet pack didn't load");
        context.runOnClient(client -> {
            Central.CONFIG.activePet = "petpack:ci-critter/critter";
            Central.summonPet();
        });
        context.waitFor(client -> pet() != null, 100);
        context.waitTicks(160);
        posePetForReadme(context);
        context.takeScreenshot("readme-pet-pack-critter");
    }

    /**
     * Share my pet: a friend's fox wears the friend's skin (snow) while ours keeps ours (red).
     * Both foxes go in front of the camera; the shot shows one orange and one white fox.
     */
    private static void friendSkinShot(ClientGameTestContext context) {
        context.runOnClient(client -> {
            Central.despawnPet();
            Central.CONFIG.activePet = "fox";
            Central.CONFIG.foxSkin = "red";
            Central.summonPet();
        });
        context.waitFor(client -> pet() != null, 100);
        context.runOnClient(client -> {
            io.github.aaronateataco.petsandpals.mob.vanilla.neutral.ClientFox friend =
                    new io.github.aaronateataco.petsandpals.mob.vanilla.neutral.ClientFox(
                            io.github.aaronateataco.petsandpals.PetsInitializer.FOX, client.level);
            io.github.aaronateataco.petsandpals.share.PetShare.markFriendSkin(friend, "fox", "snow");
            friend.setPos(client.player.getX() + 1.5, client.player.getY(), client.player.getZ() + 3);
            io.github.aaronateataco.petsandpals.Utils.spawnClientEntity(client.level, friend);
            friend.tame(client.player);
        });
        context.waitTicks(80);
        posePetForReadme(context);
        context.takeScreenshot("friend-skin-red-and-snow-fox");
        context.runOnClient(client -> {
            for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof io.github.aaronateataco.petsandpals.mob.vanilla.neutral.ClientFox fox
                        && io.github.aaronateataco.petsandpals.share.PetShare.skinOf(fox) != null) fox.discard();
            }
        });
        String own = context.computeOnClient(client -> Central.CONFIG.foxSkin);
        check("red".equals(own), "drawing a friend's snow fox changed our own fox skin to " + own);
    }

    /** An "any mob" pet has the body language of the ready pets, and a voice. */
    private static void anyMobShots(ClientGameTestContext context, String mobId) {
        String name = mobId.substring(mobId.indexOf(':') + 1);
        check(context.computeOnClient(client -> io.github.aaronateataco.petsandpals.api.EntityPets.adopt(mobId) != null),
                mobId + " can't be a pet");
        context.waitFor(client -> pet() != null, 100);
        context.waitTicks(120);
        check(context.computeOnClient(client -> pet() instanceof io.github.aaronateataco.petsandpals.mob.MimicPet mimic
                && mimic.skin() != null), "no " + name + " to look at");
        movesShots(context, "anymob-" + name);
        context.runOnClient(client -> Central.CONFIG.entityPets.remove(mobId));
    }

    /** The pet halfway through a flip, in its idle habit, and sitting. */
    private static void movesShots(ClientGameTestContext context, String file) {
        posePetForReadme(context);
        trick(context, io.github.aaronateataco.petsandpals.mob.PetLife.Trick.FLIP);
        context.waitTicks(7);
        context.takeScreenshot(file + "-flip");
        context.waitTicks(25);
        posePetForReadme(context);
        context.runOnClient(client -> {
            if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) {
                p.life().playHabit();
                check(p.body().habit() != null, file + " has no idle habit");
            }
        });
        context.waitTicks(15);
        context.takeScreenshot(file + "-habit");
        context.waitTicks(60);
        trick(context, io.github.aaronateataco.petsandpals.mob.PetLife.Trick.SIT);
        posePetForReadme(context);
        context.waitTicks(15);
        context.takeScreenshot(file + "-sit");
        context.waitTicks(45);
    }

    private static void trick(ClientGameTestContext context, io.github.aaronateataco.petsandpals.mob.PetLife.Trick trick) {
        context.runOnClient(client -> {
            if (pet() instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet p) p.life().doTrick(trick);
        });
    }

    /** Bakes a vanilla mob with /petpacks bake into a data-only .pet, then summons the baked copy. */
    private static void bakedPetShot(ClientGameTestContext context, String mobId) {
        String message = context.computeOnClient(client -> io.github.aaronateataco.petsandpals.petpack.PetPacks.bakeAndLoad(mobId));
        System.out.println("[pets-and-pals-gametest] bake " + mobId + ": " + message);
        String slug = mobId.replace(':', '_');
        String id = "petpack:baked-" + slug + "/" + slug;
        boolean loaded = context.computeOnClient(client -> {
            io.github.aaronateataco.petsandpals.petpack.PackPetDef pet = io.github.aaronateataco.petsandpals.petpack.PetPacks.get(id);
            if (pet == null) return false;
            if (pet.load() == null) System.out.println("[pets-and-pals-gametest] baked pet fails: " + pet.failure());
            return pet.load() != null;
        });
        check(loaded, "the baked " + mobId + " didn't load as " + id);
        if (!loaded) return;
        context.runOnClient(client -> {
            Central.despawnPet();
            Central.CONFIG.activePet = id;
            Central.summonPet();
        });
        context.waitFor(client -> pet() != null, 100);
        context.waitTicks(120);
        posePetForReadme(context);
        context.takeScreenshot("readme-pet-baked-" + mobId.substring(mobId.indexOf(':') + 1));
    }

    /**
     * Mod compatibility run (the mod-compat workflow): PETS_COMPAT_NAMESPACES lists mods whose
     * mobs to adopt with /petentity, PETS_COMPAT_PETS lists pet-pack pets to summon. Each is
     * summoned, checked and photographed; a line per pet says how it went.
     */
    private static void compatShots(ClientGameTestContext context) {
        String namespaces = System.getenv("PETS_COMPAT_NAMESPACES");
        String packPets = System.getenv("PETS_COMPAT_PETS");
        if ((namespaces == null || namespaces.isEmpty()) && (packPets == null || packPets.isEmpty())) return;
        List<String> ids = new java.util.ArrayList<>();
        if (namespaces != null && !namespaces.isEmpty()) {
            List<String> wanted = java.util.Arrays.asList(namespaces.split(","));
            ids.addAll(context.computeOnClient(client -> {
                List<String> found = new java.util.ArrayList<>();
                for (String id : io.github.aaronateataco.petsandpals.api.EntityPets.candidateIds()) {
                    if (wanted.contains(id.substring(0, id.indexOf(':')))) found.add(id);
                }
                return found;
            }));
            System.out.println("[pets-and-pals-compat] mobs found: " + ids);
        }
        if (packPets != null && !packPets.isEmpty()) {
            String packsDir = System.getenv("PETS_COMPAT_PACKS_DIR");
            context.runOnClient(client -> {
                if (packsDir != null) {
                    try (java.nio.file.DirectoryStream<java.nio.file.Path> files = java.nio.file.Files.newDirectoryStream(java.nio.file.Paths.get(packsDir))) {
                        for (java.nio.file.Path file : files) {
                            java.nio.file.Files.copy(file, io.github.aaronateataco.petsandpals.petpack.PetPacks.folder().resolve(file.getFileName()),
                                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        }
                    } catch (java.io.IOException e) {
                        System.out.println("[pets-and-pals-compat] can't copy packs: " + e);
                    }
                }
                io.github.aaronateataco.petsandpals.petpack.PetPacks.loadAll();
            });
            ids.addAll(java.util.Arrays.asList(packPets.split(",")));
        }
        int shots = 0;
        for (String id : ids) {
            String result = context.computeOnClient(client -> {
                try {
                    if (id.startsWith("petpack:")) {
                        if (io.github.aaronateataco.petsandpals.petpack.PetPacks.get(id) == null) return "not loaded";
                        Central.CONFIG.activePet = id;
                        Central.summonPet();
                        return "ok";
                    }
                    return io.github.aaronateataco.petsandpals.api.EntityPets.adopt(id) != null ? "ok" : "can't be a pet";
                } catch (Throwable e) {
                    return "crashed: " + e;
                }
            });
            if (!"ok".equals(result)) {
                System.out.println("[pets-and-pals-compat] " + id + " FAIL " + result);
                continue;
            }
            boolean appeared = false;
            for (int tick = 0; tick < 100 && !appeared; tick += 5) {
                context.waitTicks(5);
                appeared = context.computeOnClient(client -> pet() != null);
            }
            context.waitTicks(60);
            String look = context.computeOnClient(client -> {
                Entity pet = pet();
                if (pet == null) return "no pet";
                if (pet instanceof io.github.aaronateataco.petsandpals.mob.MimicPet mimic) {
                    if (mimic.packId() != null) {
                        io.github.aaronateataco.petsandpals.petpack.PackPetDef def = io.github.aaronateataco.petsandpals.petpack.PetPacks.get(mimic.packId());
                        return def != null && def.loadedOrNull() != null ? "pack model" : "pack failed: " + (def == null ? "?" : def.failure());
                    }
                    if (mimic.skinFailed()) return "skin failed";
                    return mimic.skin() != null ? "skin " + mimic.skin().getType() : "no skin yet";
                }
                return pet.getType().toString();
            });
            System.out.println("[pets-and-pals-compat] " + id + (appeared ? " OK " : " FAIL ") + look);
            if (shots++ < 10) {
                posePetForReadme(context);
                context.takeScreenshot("compat-" + id.replace(':', '_').replace('/', '_'));
                if (shots <= 2) movesShots(context, "compat-moves-" + id.replace(':', '_').replace('/', '_'));
            }
        }
    }

    private static final String CRITTER_MODEL = "{\"format_version\":\"1.12.0\",\"minecraft:geometry\":[{\"description\":"
            + "{\"identifier\":\"geometry.critter\",\"texture_width\":64,\"texture_height\":64},\"bones\":["
            + "{\"name\":\"body\",\"pivot\":[0,4,0],\"cubes\":[{\"origin\":[-4,4,-6],\"size\":[8,6,12],\"uv\":[0,0]}]},"
            + "{\"name\":\"head\",\"parent\":\"body\",\"pivot\":[0,8,-6],\"cubes\":[{\"origin\":[-3,6,-12],\"size\":[6,6,6],\"uv\":[0,18]}]},"
            + "{\"name\":\"tail\",\"parent\":\"body\",\"pivot\":[0,9,6],\"rotation\":[-30,0,0],\"cubes\":[{\"origin\":[-1,8,6],\"size\":[2,2,6],\"uv\":[24,18]}]},"
            + "{\"name\":\"left_front_leg\",\"parent\":\"body\",\"pivot\":[3,4,-4],\"cubes\":[{\"origin\":[2,0,-5],\"size\":[2,4,2],\"uv\":[40,0]}]},"
            + "{\"name\":\"right_front_leg\",\"parent\":\"body\",\"pivot\":[-3,4,-4],\"cubes\":[{\"origin\":[-4,0,-5],\"size\":[2,4,2],\"uv\":[40,0]}]},"
            + "{\"name\":\"left_back_leg\",\"parent\":\"body\",\"pivot\":[3,4,4],\"cubes\":[{\"origin\":[2,0,3],\"size\":[2,4,2],\"uv\":[40,0]}]},"
            + "{\"name\":\"right_back_leg\",\"parent\":\"body\",\"pivot\":[-3,4,4],\"cubes\":[{\"origin\":[-4,0,3],\"size\":[2,4,2],\"uv\":[40,0]}]}"
            + "]}]}";

    private static byte[] critterTexture() throws java.io.IOException {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        paintBox(image, 0, 0, 8, 6, 12);
        paintBox(image, 0, 18, 6, 6, 6);
        paintBox(image, 24, 18, 2, 2, 6);
        paintBox(image, 40, 0, 2, 4, 2);
        // eyes on the head's front face (u 6..12, v 24..30)
        image.setRGB(7, 26, 0xFFFFFFFF);
        image.setRGB(10, 26, 0xFFFFFFFF);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }

    /** Colours a box-UV layout: top green, bottom grey, right yellow, front red, left magenta, back blue. */
    private static void paintBox(java.awt.image.BufferedImage image, int u, int v, int w, int h, int d) {
        fill(image, u + d, v, w, d, 0xFF33CC33);
        fill(image, u + d + w, v, w, d, 0xFF666666);
        fill(image, u, v + d, d, h, 0xFFFFDD00);
        fill(image, u + d, v + d, w, h, 0xFFDD2222);
        fill(image, u + d + w, v + d, d, h, 0xFFDD22DD);
        fill(image, u + d + w + d, v + d, w, h, 0xFF2244DD);
    }

    private static void fill(java.awt.image.BufferedImage image, int x, int y, int w, int h, int argb) {
        for (int i = x; i < x + w && i < image.getWidth(); i++) {
            for (int j = y; j < y + h && j < image.getHeight(); j++) image.setRGB(i, j, argb);
        }
    }

    /** Camera straight ahead, pet a few blocks in front, turned three-quarters towards it. */
    private static void posePetForReadme(ClientGameTestContext context) {
        context.runOnClient(client -> {
            client.player.setYRot(0.0F);
            client.player.setXRot(16.0F);
            client.player.setYHeadRot(0.0F);
            Entity pet = pet();
            if (pet != null) {
                pet.setPos(client.player.getX() + 0.4, client.player.getY(), client.player.getZ() + 3.0);
                pet.setYRot(200.0F);
                if (pet instanceof LivingEntity living) {
                    living.setYHeadRot(200.0F);
                    living.yBodyRot = 200.0F;
                }
            }
        });
        context.waitTicks(3);
    }

    private static void checkMenagerie(ClientGameTestContext context, int width, int height, int scale, String shot) {
        context.runOnClient(client -> client.options.guiScale().set(scale));
        context.getInput().resizeWindow(width, height);
        context.setScreen(() -> new MenagerieScreen(null));
        context.waitTicks(20);
        context.takeScreenshot(shot);
        List<String> problems = new ArrayList<>(context.computeOnClient(PetsClientGameTest::layoutProblems));
        // the other tabs have their own buttons: they must fit too
        for (String tab : List.of("locker", "style", "bond", "settings")) {
            context.runOnClient(client -> {
                if (io.github.aaronateataco.petsandpals.ClientCompat.screen(client) instanceof MenagerieScreen menagerie) {
                    menagerie.showTab(tab);
                }
            });
            context.waitTicks(2);
            if (tab.equals("locker")) context.takeScreenshot(shot + "-locker");
            for (String problem : context.computeOnClient(PetsClientGameTest::layoutProblems)) {
                problems.add(tab + " tab: " + problem);
            }
        }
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

    /** F1 mode: the hideGui flag lives on Options in older versions and moved later, so find it. */
    private static boolean hideHud(Minecraft client, boolean hide) {
        for (Object holder : new Object[] {client.options, client.gui, client}) {
            for (Class<?> c = holder.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                // named hideGui up to 1.21; look for any boolean hide*gui/hud flag after that
                for (java.lang.reflect.Field field : c.getDeclaredFields()) {
                    String name = field.getName().toLowerCase(java.util.Locale.ROOT);
                    if (field.getType() != boolean.class || java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                    if (!(name.equals("hidegui") || (name.contains("hid") && (name.contains("gui") || name.contains("hud"))))) continue;
                    try {
                        field.setAccessible(true);
                        field.setBoolean(holder, hide);
                        System.out.println("[pets-and-pals-gametest] hud flag: " + c.getName() + "." + field.getName());
                        return true;
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                        // not settable
                    }
                }
            }
        }
        System.out.println("[pets-and-pals-gametest] couldn't find hideGui; pressing F1 instead");
        for (Object holder : new Object[] {client.options, client.gui, client}) {
            StringBuilder flags = new StringBuilder();
            for (java.lang.reflect.Field field : holder.getClass().getDeclaredFields()) {
                if (field.getType() == boolean.class) flags.append(' ').append(field.getName());
            }
            System.out.println("[pets-and-pals-gametest] boolean fields on " + holder.getClass().getName() + ":" + flags);
        }
        return false;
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
