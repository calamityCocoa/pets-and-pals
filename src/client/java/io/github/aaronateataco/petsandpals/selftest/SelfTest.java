package io.github.aaronateataco.petsandpals.selftest;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetIds;
import io.github.aaronateataco.petsandpals.PetsConfigScreen;
import io.github.aaronateataco.petsandpals.gui.MenagerieScreen;
import io.github.aaronateataco.petsandpals.gui.MobPickerScreen;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * Automated bug test that runs inside a real client on every Minecraft version
 * (start the client with {@code -Dpetsandpals.selfTest=true}; CI's "selftest" job does this
 * against a vanilla server, see tools/selftest).
 *
 * <p>It goes through every species, skin, command and screen the way a player would and
 * checks the result with plain assertions. Each check prints one line:
 * {@code [PNP-SELFTEST] PASS <test>} or {@code [PNP-SELFTEST] FAIL <test>: <why>}, and each
 * screenshot is saved as {@code screenshots/st-<n>-<name>.png}. tools/selftest/analyze.py then
 * compares the screenshots (is the pet actually drawn, any missing textures...) and writes a
 * short report, so nobody has to look at hundreds of pictures by hand.
 *
 * <p>Written in plain Java 8 with only APIs that exist from 1.16.5 to 26.x, so the same test
 * runs on every version.
 */
public final class SelfTest {
    private static final String TAG = "[PNP-SELFTEST] ";

    private interface Action { void run(Minecraft client) throws Exception; }
    /** Returns null when fine, otherwise what went wrong. */
    private interface Check { String run(Minecraft client) throws Exception; }
    private interface Condition { boolean test(Minecraft client) throws Exception; }

    /** One unit of work; {@code ticks} is how long it waits before the next task runs. */
    private static final class Task {
        final String label;
        final Action action;
        final Check check;
        final Condition until;
        int ticks;

        Task(String label, Action action, Check check, Condition until, int ticks) {
            this.label = label;
            this.action = action;
            this.check = check;
            this.until = until;
            this.ticks = ticks;
        }
    }

    private final Deque<Task> tasks = new ArrayDeque<Task>();
    private String test;
    private boolean testFailed;
    private int passed;
    private int failed;
    private int shots;
    private int waiting;
    private int titleTicks;
    private boolean finished;
    private final List<String> failures = new ArrayList<String>();

    private SelfTest() {}

    public static void register() {
        final SelfTest selfTest = new SelfTest();
        selfTest.plan();
        ClientTickEvents.END_CLIENT_TICK.register(client -> selfTest.tick(client));
        System.out.println(TAG + "registered");
        // block state ids must match a vanilla server's: modded states have to come after all vanilla ones
        int states = net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.size();
        int raft = net.minecraft.world.level.block.Block.getId(
                io.github.aaronateataco.petsandpals.PetsInitializer.PET_RAFT_BLOCK.defaultBlockState());
        System.out.println(TAG + "block states: " + states + " total, pet_raft default at " + raft);
    }

    // ------------------------------------------------------------------ the test plan

    private void plan() {
        section("join");
        waitUntil("join the test server", 20 * 60 * 4, c -> {
            if (c.level != null && c.player != null) return true;
            // before 1.19 the client connects from the title screen once loading is done: --server
            // joins mid-reload there (no shaders or block models yet) or is ignored outright (1.16)
            if (!loading(c) && ClientCompat.screen(c) instanceof net.minecraft.client.gui.screens.TitleScreen
                    && ++titleTicks == 100) {
                connectFallback(c);
            }
            return false;
        });
        run(c -> {
            // unlock the whole catalog in the Menagerie and keep screenshots steady
            new File(c.gameDirectory, ".pnp_testing").createNewFile();
            Central.CONFIG.petOn = true;
            Central.CONFIG.activePet = "fox";
        }, 100);
        run(c -> hideHud(c, true), 5);
        check(c -> c.level == null ? "no world" : null);

        section("empty-world");
        run(c -> {
            Central.CONFIG.petOn = false;
            Central.despawnPet();
            Central.summonedEntity.clear();
            faceCamera(c);
        }, 40);
        shot("world-empty");
        run(c -> camera(c, "THIRD_PERSON_BACK"), 10);
        shot("back-empty");
        run(c -> camera(c, "THIRD_PERSON_FRONT"), 10);
        shot("front-empty");
        run(c -> camera(c, "FIRST_PERSON"), 5);

        // every species: switch with the command, it appears, stays, follows, is drawn, the
        // Menagerie preview shows it, and naming works
        for (String species : PetIds.BUILT_IN) {
            planSpecies(species);
        }

        planCommands();
        planFollowing();
        planScreens();

        section("finish");
        run(c -> {
            Central.CONFIG.activePet = "fox";
            Central.CONFIG.petOn = true;
            hideHud(c, false);
        }, 1);
    }

    private void planSpecies(final String species) {
        final String id = species.replace(' ', '_');
        final String file = id;
        section("species/" + id);
        run(c -> {
            ClientCompat.setScreen(c, null);
            Central.CONFIG.petOn = true;
            command(c, "pals species " + species);
        }, 10);
        check(c -> id.equals(Central.CONFIG.activePet) ? null
                : "/pals species " + species + " left the active pet at " + Central.CONFIG.activePet);
        waitUntil("the pet to appear", 100, c -> pet() != null);
        run(c -> {}, 40);
        check(c -> {
            Entity pet = pet();
            if (pet == null) return "pet disappeared after spawning";
            if (c.level.getEntity(pet.getId()) != pet) return "pet isn't in the world's entity list";
            if (c.getEntityRenderDispatcher().getRenderer(pet) == null) return "pet has no renderer";
            double d = pet.distanceTo(c.player);
            if (d > 24) return "pet is " + (int) d + " blocks from the player";
            return null;
        });
        placePet();
        shot("world-" + file);
        // F5: third person from behind and from the front; the pet stands beside the player
        run(c -> camera(c, "THIRD_PERSON_BACK"), 2);
        tasks.addAll(placePetTasks(1.3, 1.5));
        shot("back-" + file);
        run(c -> camera(c, "THIRD_PERSON_FRONT"), 2);
        tasks.addAll(placePetTasks(1.3, 1.5));
        shot("front-" + file);
        run(c -> camera(c, "FIRST_PERSON"), 2);

        // naming: the name shows on the pet straight away
        final String name = "Pal" + Math.abs(id.hashCode() % 1000);
        run(c -> command(c, "pals name " + name), 20);
        check(c -> {
            Entity pet = pet();
            if (pet == null) return "pet vanished after /pals name";
            String shown = pet.getCustomName() == null ? null : pet.getCustomName().getString();
            return shown != null && shown.contains(name) ? null
                    : "/pals name " + name + " didn't name the pet (it shows " + shown + ")";
        });

        // outfits: a hat and neckwear, grown up and as a baby
        if (io.github.aaronateataco.petsandpals.outfit.HeadFit.of(id) != null) {
            run(c -> {
                Central.CONFIG.outfits = io.github.aaronateataco.petsandpals.outfit.HeadFit.key(id) + "=straw_hat-scarf-red";
            }, 2);
            tasks.addAll(placePetTasks(0.0, 2.4));
            shot("outfit-" + file);
            run(c -> {
                Central.CONFIG.outfits = io.github.aaronateataco.petsandpals.outfit.HeadFit.key(id) + "=crown-bandana-cyan";
                Central.setPetBaby(true);
            }, 5);
            tasks.addAll(placePetTasks(0.0, 2.4));
            shot("outfit-baby-" + file);
            run(c -> {
                Central.setPetBaby(false);
                Central.CONFIG.outfits = "";
            }, 5);
        }

        // the Menagerie's preview stage shows this species
        run(c -> ClientCompat.setScreen(c, new MenagerieScreen(null)), 15);
        check(c -> layout(c));
        shot("menagerie-" + file);
        run(c -> ClientCompat.setScreen(c, null), 5);

        // skins: every suggestion /pals skin offers for this species, worked out once it's active
        run(c -> {
            Central.updateSuggestions(c);
            List<Task> skinTasks = new ArrayList<Task>();
            List<String> skins = new ArrayList<String>();
            for (String skin : Central.currentSuggestions) {
                if (!skin.startsWith("Use any player")) skins.add(skin); // free-text hint, not a skin
            }
            // a species can offer hundreds (the sulfur cube takes any block): an even sample of 16
            // plus baby/adult keeps the run short and still covers the whole list's range
            int step = Math.max(1, skins.size() / 16);
            for (int i = 0; i < skins.size(); i++) {
                String skin = skins.get(i);
                if (i % step == 0 || skin.equals("baby") || skin.equals("adult")) skinTasks.addAll(planSkin(id, skin));
            }
            insertNext(skinTasks);
        }, 1);
    }

    private List<Task> planSkin(final String id, final String skin) {
        List<Task> out = new ArrayList<Task>();
        String test = "skin/" + id + "/" + skin.replace(' ', '_');
        out.add(new Task("section " + test, c -> startSection(test), null, null, 0));
        out.add(new Task("/pals skin " + skin, c -> command(c, "pals skin " + skin), null, null, 25));
        out.add(new Task("check", null, c -> {
            Entity pet = pet();
            if (pet == null) return "pet vanished after /pals skin " + skin;
            // renderers read the baby flag (isBaby() is final from 26.2), so check that; the picture shows the size
            if (skin.equals("baby") && !AbstractPet.babyMode.getAsBoolean()) return "baby skin didn't make a baby";
            if (skin.equals("adult") && AbstractPet.babyMode.getAsBoolean()) return "adult skin left a baby";
            return null;
        }, null, 0));
        // baby/adult only change size; one picture of each is enough
        if (!skin.equals("adult")) {
            out.addAll(placePetTasks());
            out.addAll(shotTasks("skin-" + id + "-" + skin.replace(' ', '_')));
        }
        return out;
    }

    private void planCommands() {
        section("command/pet-off");
        run(c -> command(c, "pals species fox"), 10);
        run(c -> command(c, "pals pet off"), 10);
        check(c -> Boolean.TRUE.equals(Central.CONFIG.petOn) ? "/pals pet off left the pet on" : null);
        waitUntil("the pet to go away after /pals pet off", 60, c -> pet() == null);

        section("command/pet-on");
        run(c -> command(c, "pals pet on"), 10);
        waitUntil("the pet to come back", 100, c -> pet() != null);
        check(c -> Boolean.TRUE.equals(Central.CONFIG.petOn) ? null : "/pals pet on didn't turn the pet on");

        section("command/tp");
        run(c -> movePetAway(), 2);
        run(c -> command(c, "pals tp"), 10);
        check(c -> petDistance(c) < 8 ? null : "/pals tp left the pet " + (int) petDistance(c) + " blocks away");

        section("command/help");
        run(c -> command(c, "pals help"), 5);
        check(c -> c.player == null ? "/pals help kicked us out" : null);

        section("command/short-names");
        run(c -> command(c, "petspecies cat"), 10);
        check(c -> "cat".equals(Central.CONFIG.activePet) ? null : "/petspecies cat didn't switch (short names on by default)");

        section("command/unknown-species");
        run(c -> command(c, "pals species definitely_not_a_mob"), 10);
        check(c -> "cat".equals(Central.CONFIG.activePet) ? null : "an unknown species changed the pet to " + Central.CONFIG.activePet);
        check(c -> pet() == null ? "the pet vanished after an unknown species" : null);

        section("command/call-pet-api");
        run(c -> movePetAway(), 2);
        run(c -> Central.callPet(), 10);
        check(c -> petDistance(c) < 8 ? null : "Call Pet left the pet " + (int) petDistance(c) + " blocks away");

        section("command/toggle-api");
        run(c -> Central.togglePet(), 5);
        check(c -> pet() == null && !Boolean.TRUE.equals(Central.CONFIG.petOn) ? null : "toggling off didn't remove the pet");
        run(c -> Central.togglePet(), 5);
        waitUntil("the pet to come back after toggling on", 100, c -> pet() != null);
    }

    /** The pet walks back to the player by itself (no teleporting needed). */
    private void planFollowing() {
        for (final String species : Arrays.asList("fox", "bee", "copper golem", "cat", "wolf", "rabbit", "parrot", "axolotl", "chicken", "panda")) {
            final String id = species.replace(' ', '_');
            section("follow/" + id);
            run(c -> command(c, "pals species " + species), 10);
            waitUntil("the pet to appear", 100, c -> pet() != null);
            run(c -> {}, 40);
            run(c -> {
                Entity pet = pet();
                if (pet == null) throw new IllegalStateException("the pet vanished before the follow check");
                pet.setPos(c.player.getX() + 12, c.player.getY(), c.player.getZ() + 12);
            }, 200);
            check(c -> petDistance(c) < 10 ? null
                    : species + " didn't come back: still " + (int) petDistance(c) + " blocks away after 10 s");
        }
    }

    private void planScreens() {
        String[] tabs = {"pets", "locker", "style", "bond", "settings"};
        for (final String tab : tabs) {
            section("screen/menagerie-" + tab);
            run(c -> {
                MenagerieScreen screen = new MenagerieScreen(null);
                ClientCompat.setScreen(c, screen);
            }, 5);
            run(c -> {
                Screen screen = ClientCompat.screen(c);
                if (screen instanceof MenagerieScreen) ((MenagerieScreen) screen).showTab(tab);
            }, 10);
            check(c -> ClientCompat.screen(c) instanceof MenagerieScreen ? layout(c) : "the Menagerie didn't open");
            shot("ui-menagerie-" + tab);
        }

        // a real mouse click on a Menagerie button must do something (26.4 once ignored them)
        section("screen/menagerie-click");
        run(c -> ClientCompat.setScreen(c, new MenagerieScreen(null)), 5);
        run(c -> {
            Screen screen = ClientCompat.screen(c);
            if (screen instanceof MenagerieScreen) ((MenagerieScreen) screen).showTab("style");
        }, 10);
        final boolean[] babyBefore = new boolean[1];
        run(c -> {
            babyBefore[0] = Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby);
            clickWidget(c, babyBefore[0] ? "Baby" : "Adult");
        }, 5);
        check(c -> Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby) != babyBefore[0] ? null
                : "clicking the Menagerie's Baby/Adult button did nothing (" + clickDiag + ")");
        // the drawn tab headers too (26.3+ once ignored every click on them)
        run(c -> {
            Screen screen = ClientCompat.screen(c);
            if (!(screen instanceof MenagerieScreen)) return;
            int[] at = ((MenagerieScreen) screen).tabCenter("settings");
            if (at != null) clickAt(c, at[0], at[1]);
        }, 5);
        check(c -> {
            Screen screen = ClientCompat.screen(c);
            if (!(screen instanceof MenagerieScreen)) return "the Menagerie closed";
            return "SETTINGS".equals(((MenagerieScreen) screen).currentTab()) ? null
                    : "clicking the Menagerie's Settings tab did nothing";
        });
        run(c -> {
            Screen screen = ClientCompat.screen(c);
            if (screen instanceof MenagerieScreen) ((MenagerieScreen) screen).showTab("style");
        }, 5);
        run(c -> {
            // put it back
            if (Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby) != babyBefore[0]) {
                clickWidget(c, babyBefore[0] ? "Adult" : "Baby");
            }
            ClientCompat.setScreen(c, null);
        }, 5);

        // the locker, all by mouse: put a hat on, save the look, change it, wear the saved one again
        section("screen/locker");
        final String[] kept = new String[3];
        run(c -> command(c, "pals species fox"), 20);
        run(c -> {
            kept[0] = Central.CONFIG.outfits;
            kept[1] = Central.CONFIG.friendship;
            kept[2] = Central.CONFIG.foxSkin;
            Central.CONFIG.outfits = "";
            Central.CONFIG.friendship = "fox=300";
            Central.CONFIG.foxSkin = "snow";
            Central.CONFIG.looks = new ArrayList<String>(Arrays.asList(
                    "cat;calico;adult;top_hat-bow_tie-red;spruce;none;fav;Dinner cat",
                    "wolf;black;baby;none-scarf-cyan;oak;none;;Pup",
                    "nosuchmod:beast;;adult;none-none-red;oak;none;;From a lost mod"));
            MenagerieScreen screen = new MenagerieScreen(null);
            ClientCompat.setScreen(c, screen);
        }, 5);
        run(c -> {
            Screen screen = ClientCompat.screen(c);
            if (screen instanceof MenagerieScreen) ((MenagerieScreen) screen).showTab("locker");
        }, 5);
        run(c -> clickLocker(c, "piece 4"), 2);
        run(c -> clickLocker(c, "dye 7"), 2);
        check(c -> {
            String worn = io.github.aaronateataco.petsandpals.outfit.Wardrobe.get("fox").toString();
            return "top_hat-none-blue".equals(worn) ? null : "clicking the top hat and the blue dye dressed the fox in " + worn;
        });
        run(c -> clickLocker(c, "save"), 5);
        check(c -> layout(c));
        check(c -> {
            int saved = Central.CONFIG.looks.size();
            return saved == 4 ? null : "saving a look left " + saved + " looks, not 4";
        });
        shot("ui-locker");
        run(c -> clickLocker(c, "look 0"), 10);
        check(c -> "cat".equals(Central.CONFIG.activePet) && "calico".equals(Central.CONFIG.catSkin) ? null
                : "wearing the saved cat gave a " + Central.CONFIG.catSkin + " " + Central.CONFIG.activePet);
        check(c -> "snow".equals(Central.CONFIG.foxSkin) && !Central.CONFIG.isBaby ? null
                : "drawing the looks changed the pet's own settings: " + Central.CONFIG.foxSkin + ", baby " + Central.CONFIG.isBaby);
        run(c -> {
            io.github.aaronateataco.petsandpals.locker.Locker.wear(io.github.aaronateataco.petsandpals.locker.Locker.looks().get(3));
        }, 10);
        check(c -> "fox".equals(Central.CONFIG.activePet)
                && "top_hat-none-blue".equals(io.github.aaronateataco.petsandpals.outfit.Wardrobe.get("fox").toString()) ? null
                : "the saved fox didn't come back");
        run(c -> {
            Central.CONFIG.outfits = kept[0];
            Central.CONFIG.friendship = kept[1];
            Central.CONFIG.foxSkin = kept[2];
            Central.CONFIG.looks = new ArrayList<String>();
            ClientCompat.setScreen(c, null);
        }, 5);

        // "any mob" pets move like the ready ones: upside down halfway through a flip
        section("any-mob");
        run(c -> io.github.aaronateataco.petsandpals.api.EntityPets.adopt("minecraft:pig"), 10);
        waitUntil("the pig to appear", 100, c -> pet() instanceof io.github.aaronateataco.petsandpals.mob.MimicPet
                && ((io.github.aaronateataco.petsandpals.mob.MimicPet) pet()).skin() != null);
        run(c -> {}, 40);
        tasks.addAll(placePetTasks(0.0, 2.4));
        run(c -> ((io.github.aaronateataco.petsandpals.mob.AbstractPet) pet()).life().doTrick(
                io.github.aaronateataco.petsandpals.mob.PetLife.Trick.FLIP), 5);
        shot("ui-anymob-flip");
        run(c -> {
            Central.CONFIG.entityPets.remove("minecraft:pig");
            Central.CONFIG.activePet = "fox";
            Central.despawnPet();
            Central.summonPet();
        }, 20);

        section("screen/mob-picker");
        run(c -> ClientCompat.setScreen(c, new MobPickerScreen(new MenagerieScreen(null))), 15);
        check(c -> ClientCompat.screen(c) instanceof MobPickerScreen ? null : "the mob picker didn't open");
        shot("ui-mob-picker");

        section("screen/config");
        run(c -> ClientCompat.setScreen(c, PetsConfigScreen.getInstance().getModConfigScreenFactory().create(null)), 20);
        check(c -> ClientCompat.screen(c) == null ? "the config screen didn't open" : null);
        shot("ui-config");
        run(c -> ClientCompat.setScreen(c, null), 5);
    }

    // ------------------------------------------------------------------ plan helpers

    private void section(final String name) {
        tasks.add(new Task("section " + name, c -> startSection(name), null, null, 0));
    }

    private void run(Action action, int ticksAfter) {
        tasks.add(new Task(test, action, null, null, ticksAfter));
    }

    private void check(Check check) {
        tasks.add(new Task("check", null, check, null, 0));
    }

    private void waitUntil(String what, int timeoutTicks, Condition condition) {
        tasks.add(new Task(what, null, null, condition, timeoutTicks));
    }

    private void shot(String name) {
        tasks.addAll(shotTasks(name));
    }

    private void placePet() {
        tasks.addAll(placePetTasks());
    }

    /** The pet a few blocks in front of the camera, facing it, for a steady picture. */
    private List<Task> placePetTasks() {
        return placePetTasks(0.0, 4.0);
    }

    private List<Task> placePetTasks(final double dx, final double dz) {
        List<Task> out = new ArrayList<Task>();
        for (int i = 0; i < 3; i++) {
            out.add(new Task("place pet", c -> {
                faceCamera(c);
                Entity pet = pet();
                if (pet == null) return;
                pet.setPos(c.player.getX() + dx, c.player.getY(), c.player.getZ() + dz);
                pet.setDeltaMovement(0, 0, 0);
                pet.setYRot(180.0F);
                pet.setYHeadRot(180.0F);
                if (pet instanceof LivingEntity) ((LivingEntity) pet).yBodyRot = 180.0F;
            }, null, null, 1));
        }
        return out;
    }

    private List<Task> shotTasks(final String name) {
        List<Task> out = new ArrayList<Task>();
        out.add(new Task("screenshot " + name, c -> ClientCompat.screenshot(c), null, null, 2));
        out.add(new Task("screenshot " + name + " saved", null, null, c -> latestUnnamedShot(c) != null, 100));
        out.add(new Task("name screenshot", c -> {
            File shot = latestUnnamedShot(c);
            String target = String.format("st-%03d-%s.png", ++shots, name);
            if (shot != null && shot.renameTo(new File(shot.getParentFile(), target))) {
                System.out.println(TAG + "SHOT " + target + " test=" + test);
            } else {
                fail("screenshot " + name + " wasn't saved");
            }
        }, null, null, 0));
        return out;
    }

    private void insertNext(List<Task> next) {
        for (int i = next.size() - 1; i >= 0; i--) tasks.addFirst(next.get(i));
    }

    // ------------------------------------------------------------------ runner

    private void tick(Minecraft client) {
        if (finished) return;
        if (waiting > 0) {
            waiting--;
            return;
        }
        // run tasks until one asks to wait
        int guard = 0;
        while (!tasks.isEmpty() && guard++ < 50) {
            Task task = tasks.peekFirst();
            if (task.until != null) {
                boolean ok;
                try {
                    ok = task.until.test(client);
                } catch (Throwable t) {
                    ok = false;
                }
                if (ok) {
                    tasks.pollFirst();
                    continue;
                }
                if (--task.ticks <= 0) {
                    tasks.pollFirst();
                    fail("timed out waiting for " + task.label);
                    if ("join".equals(test)) {
                        Screen screen = ClientCompat.screen(client);
                        fail("stuck on " + (screen == null ? "no screen" : screen.getClass().getName()
                                + " \"" + screen.getTitle().getString() + "\""));
                        ClientCompat.screenshot(client);
                        // without a world nothing else can run
                        tasks.clear();
                    }
                }
                return;
            }
            tasks.pollFirst();
            try {
                if (task.action != null) task.action.run(client);
                if (task.check != null) {
                    String problem = task.check.run(client);
                    if (problem != null) fail(problem);
                }
            } catch (Throwable t) {
                fail(task.label + " threw " + t);
                t.printStackTrace(System.out);
            }
            if (task.ticks > 0) {
                waiting = task.ticks - 1;
                return;
            }
        }
        if (tasks.isEmpty()) finish(client);
    }

    private void startSection(String name) {
        endSection();
        test = name;
        testFailed = false;
        System.out.println(TAG + "STEP " + name);
    }

    private void endSection() {
        if (test == null) return;
        if (testFailed) failed++;
        else {
            passed++;
            System.out.println(TAG + "PASS " + test);
        }
    }

    private void fail(String why) {
        testFailed = true;
        String line = test + ": " + why;
        failures.add(line);
        System.out.println(TAG + "FAIL " + line);
    }

    private void finish(Minecraft client) {
        endSection();
        test = null;
        finished = true;
        System.out.println(TAG + "DONE passed=" + passed + " failed=" + failed + " shots=" + shots);
        for (String f : failures) System.out.println(TAG + "  - " + f);
        client.stop();
    }

    // ------------------------------------------------------------------ game helpers

    private static void command(Minecraft client, String command) {
        // the same route as typing it in chat: Fabric's client commands catch it before the server
        client.player.connection.sendCommand(command);
    }

    /** Still loading resources (only needed before 1.19; the overlay API moved later). */
    private static boolean loading(Minecraft client) {
        //? if <1.19 {
        /*return client.getOverlay() != null;
        *///?} else {
        return false;
        //?}
    }

    private static void connectFallback(Minecraft client) {
        System.out.println(TAG + "still on the title screen: connecting to 127.0.0.1:25565 directly");
        //? if <1.17 {
        /*ClientCompat.setScreen(client, new net.minecraft.client.gui.screens.ConnectScreen(
                new net.minecraft.client.gui.screens.TitleScreen(), client, "127.0.0.1", 25565));
        *///?} else if <1.19 {
        /*net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(), client,
                net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1:25565"), null);
        *///?}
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

    private static void movePetAway() {
        Entity pet = pet();
        if (pet == null) throw new IllegalStateException("no pet to move");
        pet.setPos(pet.getX() + 40, pet.getY(), pet.getZ() + 40);
    }

    private static void faceCamera(Minecraft client) {
        client.player.setYRot(0.0F);
        client.player.setXRot(20.0F);
        client.player.setYHeadRot(0.0F);
    }

    private static File latestUnnamedShot(Minecraft client) {
        File dir = new File(client.gameDirectory, "screenshots");
        File[] files = dir.listFiles();
        if (files == null) return null;
        File best = null;
        for (File f : files) {
            String n = f.getName();
            if (!n.endsWith(".png") || n.startsWith("st-") || f.length() == 0) continue;
            if (best == null || f.lastModified() < best.lastModified()) best = f;
        }
        return best;
    }

    /** Visible widgets that run off the screen or overlap each other. */
    /** Presses and releases the left mouse button over the visible widget with this label. */
    private static String clickDiag = "no click";

    /** A plain left click at a screen position, the way real input arrives. */
    private static void clickAt(Minecraft client, double x, double y) {
        Screen screen = ClientCompat.screen(client);
        if (screen == null) return;
        //? if >=26.4 {
        /*client.setLastInputType(net.minecraft.client.InputType.MOUSE);
        *///?}
        //? if >=1.21.9 {
        net.minecraft.client.input.MouseButtonEvent event = new net.minecraft.client.input.MouseButtonEvent(
                x, y, new net.minecraft.client.input.MouseButtonInfo(ClientCompat.LEFT_MOUSE, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
        //?} else {
        /*screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
        *///?}
    }

    private static void clickLocker(Minecraft client, String what) {
        Screen screen = ClientCompat.screen(client);
        if (!(screen instanceof MenagerieScreen)) return;
        int[] at = ((MenagerieScreen) screen).lockerSpot(what);
        clickAt(client, at[0], at[1]);
    }

    private static void clickWidget(Minecraft client, String label) {
        Screen screen = ClientCompat.screen(client);
        clickDiag = "no screen";
        if (screen == null) return;
        clickDiag = "no widget labelled " + label;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget)) continue;
            AbstractWidget w = (AbstractWidget) child;
            if (!ClientCompat.isVisible(w) || w.getMessage() == null || !label.equals(w.getMessage().getString())) continue;
            int[] box = bounds(w);
            if (box == null) { clickDiag = "no bounds"; return; }
            double x = box[0] + box[2] / 2.0;
            double y = box[1] + box[3] / 2.0;
            //? if >=1.17 {
            boolean active = w.isActive();
            //?} else {
            /*boolean active = w.active;
            *///?}
            clickDiag = "at " + x + "," + y + " active=" + active + " over=" + w.isMouseOver(x, y)
                    + " childAt=" + screen.getChildAt(x, y).map(o -> o == w ? "self"
                            : o.getClass().getSimpleName() + (o instanceof AbstractWidget && ((AbstractWidget) o).getMessage() != null
                                    ? "'" + ((AbstractWidget) o).getMessage().getString() + "'@" + java.util.Arrays.toString(bounds((AbstractWidget) o))
                                    + " visible=" + ClientCompat.isVisible((AbstractWidget) o) : "")).orElse("none")
                    + " index=" + screen.children().indexOf(w) + "/" + screen.children().size()
                    + " focused=" + (screen.getFocused() == null ? "none" : screen.getFocused().getClass().getSimpleName());
            //? if >=26.4 {
            /*// a real click marks the last input as the mouse first; widgets ignore it otherwise
            client.setLastInputType(net.minecraft.client.InputType.MOUSE);
            *///?}
            //? if >=1.21.9 {
            net.minecraft.client.input.MouseButtonEvent event = new net.minecraft.client.input.MouseButtonEvent(
                    x, y, new net.minecraft.client.input.MouseButtonInfo(ClientCompat.LEFT_MOUSE, 0));
            boolean before = Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby);
            boolean used = screen.mouseClicked(event, false);
            boolean afterClick = Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby);
            screen.mouseReleased(event);
            clickDiag += " used=" + used + " flippedOnClick=" + (before != afterClick)
                    + " flippedAfterRelease=" + (before != Boolean.TRUE.equals(io.github.aaronateataco.petsandpals.Central.CONFIG.isBaby))
                    + " label=" + w.getMessage().getString();
            //?} else {
            /*boolean used = screen.mouseClicked(x, y, 0);
            screen.mouseReleased(x, y, 0);
            clickDiag += " used=" + used;
            *///?}
            return;
        }
        io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER.warn("[selftest] no visible widget labelled {}", label);
    }

    private static String layout(Minecraft client) {
        Screen screen = ClientCompat.screen(client);
        if (screen == null) return "no screen open";
        List<int[]> boxes = new ArrayList<int[]>();
        List<String> names = new ArrayList<String>();
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget)) continue;
            AbstractWidget w = (AbstractWidget) child;
            if (!ClientCompat.isVisible(w)) continue;
            int[] box = bounds(w);
            if (box == null) continue;
            boxes.add(box);
            names.add("'" + w.getMessage().getString() + "'");
        }
        List<String> problems = new ArrayList<String>();
        for (int i = 0; i < boxes.size(); i++) {
            int[] a = boxes.get(i);
            if (a[0] < 0 || a[1] < 0 || a[0] + a[2] > screen.width || a[1] + a[3] > screen.height) {
                problems.add(names.get(i) + " is off the " + screen.width + "x" + screen.height + " screen");
            }
            for (int j = i + 1; j < boxes.size(); j++) {
                int[] b = boxes.get(j);
                if (a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3]) {
                    problems.add(names.get(i) + " overlaps " + names.get(j));
                }
            }
        }
        if (problems.isEmpty()) return null;
        return "layout: " + String.join("; ", problems.subList(0, Math.min(5, problems.size())))
                + (problems.size() > 5 ? " (+" + (problems.size() - 5) + " more)" : "");
    }

    /** x, y, width, height of a widget; the accessors changed over the years, so look them up. */
    private static int[] bounds(AbstractWidget w) {
        int[] out = new int[4];
        String[][] names = {{"getX", "x"}, {"getY", "y"}, {"getWidth", "width"}, {"getHeight", "height"}};
        for (int i = 0; i < 4; i++) {
            Integer v = readInt(w, names[i][0], names[i][1]);
            if (v == null) return null;
            out[i] = v;
        }
        return out;
    }

    private static Integer readInt(Object o, String method, String field) {
        try {
            Method m = o.getClass().getMethod(method);
            return (Integer) m.invoke(o);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // older versions: a field
        }
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(field);
                f.setAccessible(true);
                return f.getInt(o);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // not on this class
            }
        }
        return null;
    }

    /** F5 views: FIRST_PERSON, THIRD_PERSON_BACK or THIRD_PERSON_FRONT (looked up: the API moved). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void camera(Minecraft client, String view) throws Exception {
        for (Method m : client.options.getClass().getMethods()) {
            if (m.getName().equals("setCameraType") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isEnum()) {
                m.invoke(client.options, Enum.valueOf((Class) m.getParameterTypes()[0], view));
                return;
            }
        }
        throw new IllegalStateException("couldn't find Options.setCameraType");
    }

    /** F1 mode, so the HUD and hand don't change the pictures. The flag moved between versions. */
    private static void hideHud(Minecraft client, boolean hide) {
        for (Object holder : new Object[] {client.options, client.gui, client}) {
            for (Class<?> c = holder.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                try {
                    Field field = c.getDeclaredField("hideGui");
                    field.setAccessible(true);
                    field.setBoolean(holder, hide);
                    return;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // not on this class
                }
            }
        }
        System.out.println(TAG + "couldn't find hideGui; screenshots will show the HUD");
    }
}
