package io.github.aaronateataco.petsandpals.gui;

import io.github.aaronateataco.petsandpals.locker.PetLook;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetMath;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.Friendship;
import io.github.aaronateataco.petsandpals.PetsConfig;
import io.github.aaronateataco.petsandpals.PetsConfigScreen;
import io.github.aaronateataco.petsandpals.api.PetSpecies;
import io.github.aaronateataco.petsandpals.api.PetsAndPalsApi;
import io.github.aaronateataco.petsandpals.enums.PetList;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * The Menagerie: a vanilla-styled companion book. One centered window, drawn the way the game's
 * own containers are (bevelled grey panel, inset slots), so it looks at home at every GUI scale:
 * <ul>
 *   <li>left, a little diorama "stage" with the selected pet standing on grass, plus Summon,
 *       Pet on/off and Call pet underneath;</li>
 *   <li>right, five tabs: <b>Pets</b> (a collection grid of spawn-egg slots, filters and search),
 *       <b>Locker</b> (outfits and saved looks, see {@link LockerPanel}), <b>Style</b> (name tag,
 *       skin, age, raft), <b>Bond</b> and <b>Settings</b> (speed, volume, real pets).</li>
 * </ul>
 * The window is drawn with plain fills, so it needs no textures and works on every version.
 */
public class MenagerieScreen extends Screen {

    // window size limits in GUI pixels; it shrinks to fit small screens
    private static final int MAX_W = 440;
    private static final int MAX_H = 260;
    static final int SLOT = 18;

    // vanilla container palette
    private static final int C_BLACK = 0xFF000000;
    private static final int C_PANEL = 0xFFC6C6C6;
    private static final int C_LIGHT = 0xFFFFFFFF;
    private static final int C_SHADE = 0xFF555555;
    private static final int C_SLOT = 0xFF8B8B8B;
    private static final int C_SLOT_DARK = 0xFF373737;
    static final int C_TEXT = 0xFF404040;
    private static final int C_TEXT_SOFT = 0xFF707070;

    private enum Tab { PETS("Pets"), LOCKER("Locker"), STYLE("Style"), BOND("Bond"), SETTINGS("Settings");
        final String label;
        Tab(String label) { this.label = label; }
    }

    private final Screen parent;
    private Button raftWoodButton;
    private Button cushionButton;
    private io.github.aaronateataco.petsandpals.mob.PetRaft raftPreview;
    private final List<Entry> allSpecies;
    private List<Entry> filtered;
    private EditBox searchBox;
    private Entry selected;
    /** Unspawned addon pets built just for the preview stage, by species id. */
    private final Map<String, AbstractPet> addonPreviews = new HashMap<>();
    /** Spawn-egg icon per species id (a name tag when the game has no egg for it). */
    private final Map<String, ItemStack> icons = new HashMap<>();
    private Button summonButton;
    private Button skinButton;
    private final LockerPanel locker = new LockerPanel(this);
    /** Types a saved look's name, in the footer. */
    private EditBox renameBox;
    private int renameX, renameY, renameW;
    private Button petToggleButton;

    // layout, recomputed in init(): the window, the stage (preview*) and the right column
    private int winX, winY, winW, winH;
    private int previewX;
    private int previewY;
    private int previewW;
    private int previewH;
    private int groundY;
    private int colX, colW, contentTop;
    private int gridTop = 0;
    private int gridLeft = 0;
    private int footerY;
    private int page = 0;
    private int columns = 3;
    private int rows = 6;
    private String query = "";
    private Element element = Element.ALL;
    private Tab tab = Tab.PETS;
    private final Map<Tab, List<net.minecraft.client.gui.components.AbstractWidget>> tabWidgets = new HashMap<>();

    // anvil naming page: type a name, then drag the tag onto the pet to apply it
    private final List<net.minecraft.client.gui.components.AbstractWidget> catalogWidgets = new ArrayList<>();
    private boolean naming = false;
    private EditBox nameBox;
    private Button nameTagButton;
    private Button namingCancelButton;
    private int tagRestX, tagRestY;
    private boolean draggingTag = false;
    private double dragMouseX, dragMouseY;
    private float dangleSeconds = -1.0F;
    private String dangleName;
    private float closeFade = -1.0F;
    private Button babyToggleButton;
    private int dandelionRestX, dandelionRestY;
    private boolean draggingDandelion = false;
    private float lockFlashSeconds = -1.0F;


    // element categories
    private enum Element { ALL, LAND, SKY, SEA }

    /**
     * One catalog row: a built-in pet (from {@link PetList}) or an addon species (from
     * {@link PetsAndPalsApi}). {@code name()} is the id stored in {@code CONFIG.activePet}.
     */
    // a plain class, not a record: the 1.16.5 jar is Java 8, which has no records
    private static final class Entry {
        private final String name;
        private final Component displayName;
        private final String origin;
        private final Element element;
        private final PetSpecies addon;

        Entry(String name, Component displayName, String origin, Element element, PetSpecies addon) {
            this.name = name;
            this.displayName = displayName;
            this.origin = origin;
            this.element = element;
            this.addon = addon;
        }

        String name() { return this.name; }
        Component displayName() { return this.displayName; }
        String origin() { return this.origin; }
        Element element() { return this.element; }
        PetSpecies addon() { return this.addon; }

        // value equality, as the record had
        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Entry)) return false;
            Entry entry = (Entry) other;
            return java.util.Objects.equals(this.name, entry.name)
                    && java.util.Objects.equals(this.displayName, entry.displayName)
                    && java.util.Objects.equals(this.origin, entry.origin)
                    && this.element == entry.element
                    && java.util.Objects.equals(this.addon, entry.addon);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.name, this.displayName, this.origin, this.element, this.addon);
        }

        static Entry of(PetList species) {
            return new Entry(species.name(), species.getDisplayName(), originOf(species), elementOf(species), null);
        }

        static Entry of(PetSpecies species) {
            Element element = switch (species.habitat()) {
                case LAND -> Element.LAND;
                case SKY -> Element.SKY;
                case SEA -> Element.SEA;
            };
            return new Entry(species.id(), species.displayName(), addonOrigin(species), element, species);
        }

        Component getDisplayName() {
            return this.displayName;
        }

        boolean isAddon() {
            return this.addon != null;
        }
    }

    /** An addon pet's origin line: the name of the mod that registered it, from its id's namespace. */
    private static String addonOrigin(PetSpecies species) {
        String pack = io.github.aaronateataco.petsandpals.petpack.PetPacks.packName(species.id());
        if (pack != null) return "Pet pack: " + pack;
        String namespace = species.id().substring(0, species.id().indexOf(':'));
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(namespace)
                .map(mod -> mod.getMetadata().getName())
                .orElse(namespace);
    }

    // public builds only unlock the polished pets for now; a .pnp_testing file in
    // the game dir (dev instances have one) opens the whole catalog
    private static final java.util.Set<String> PUBLIC_PETS = java.util.Set.of(
            "copper_golem", "fox", "cat", "bee",
            "wolf", "rabbit", "parrot", "axolotl", "chicken", "panda");
    private final boolean testingCatalog;

    private static final java.util.Set<String> SKY_PETS = java.util.Set.of(
            "allay", "bat", "bee", "blaze", "breeze", "ghast", "happy_ghast",
            "parrot", "phantom", "vex", "wither", "ender_dragon");
    private static final java.util.Set<String> SEA_PETS = java.util.Set.of(
            "squid", "cod", "salmon", "tropical_fish", "pufferfish", "tadpole", "axolotl",
            "dolphin", "nautilus", "guardian", "elder_guardian", "turtle");

    /** Where a species comes from: vanilla if the base game registers the same id. */
    private static String originOf(PetList species) {
        String name = species.name().toLowerCase(Locale.ROOT);
        return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .containsKey(net.minecraft.resources.Identifier.withDefaultNamespace(name))
                ? "Vanilla" : "Pets&Pals";
    }

    private static Element elementOf(PetList species) {
        String name = species.name().toLowerCase(Locale.ROOT);
        if (SEA_PETS.contains(name)) return Element.SEA;
        if (SKY_PETS.contains(name)) return Element.SKY;
        return Element.LAND;
    }


    public MenagerieScreen(Screen parent) {
        super(Component.literal("Menagerie"));
        this.parent = parent;
        this.testingCatalog = java.nio.file.Files.exists(
                net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve(".pnp_testing"));
        // catalog carries the vanilla-backed roster only; the old mod's custom
        // species (racoon, potato crew, nerd creeper...) are shelved for now
        this.allSpecies = new ArrayList<>();
        for (PetList species : PetList.values()) {
            if ("Vanilla".equals(originOf(species))) this.allSpecies.add(Entry.of(species));
        }
        // addon pets sit in the same catalog as everything else, tagged with their mod's name
        for (PetSpecies species : PetsAndPalsApi.allSpecies()) {
            this.allSpecies.add(Entry.of(species));
        }
        // the pets you can have right now come first, then the rest of the collection
        this.allSpecies.sort(Comparator.comparing((Entry p) -> !this.unlocked(p))
                .thenComparing(p -> p.getDisplayName().getString()));
        this.filtered = this.allSpecies;
        String active = CONFIG.activePet == null ? "" : CONFIG.activePet.replaceAll(" ", "_");
        this.selected = this.allSpecies.stream()
                .filter(entry -> entry.name().equals(active))
                .findFirst()
                .orElse(this.allSpecies.isEmpty() ? null : this.allSpecies.get(0));
    }

    @Override
    protected void init() {
        this.catalogWidgets.clear();
        this.tabWidgets.clear();

        // the window: as big as the screen allows, up to MAX_W x MAX_H
        this.winW = Math.min(MAX_W, this.width - 12);
        this.winH = Math.min(MAX_H, this.height - 12);
        this.winX = (this.width - this.winW) / 2;
        this.winY = (this.height - this.winH) / 2;
        int bottomRow = this.winY + this.winH - 28;

        // left: the stage, Summon, and Pet on/off + Call pet
        int stageW = PetMath.clamp(this.winW * 38 / 100, 120, 170);
        this.previewX = this.winX + 8;
        this.previewY = this.winY + 20;
        this.previewW = stageW;
        this.previewH = Math.max(40, bottomRow - 24 - 4 - this.previewY);
        this.groundY = this.previewY + this.previewH - 17;
        this.summonButton = this.track(Button.builder(Component.literal("Summon"), b -> this.summonSelected())
                .bounds(this.previewX, bottomRow - 24, stageW, 20).build());
        int half = (stageW - 2) / 2;
        this.petToggleButton = this.track(Button.builder(this.petToggleLabel(), b -> {
            CONFIG.petOn = !Boolean.TRUE.equals(CONFIG.petOn);
            if (CONFIG.petOn) Central.summonPet();
            else Central.despawnPet();
            this.saveConfig();
            b.setMessage(this.petToggleLabel());
        }).bounds(this.previewX, bottomRow, half, 20).build());
        this.track(Button.builder(Component.literal("Call pet"), b -> Central.callPet())
                .bounds(this.previewX + stageW - half, bottomRow, half, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                        "Bring your pet back to your side, wherever it wandered off to")))
                .build());

        // right: tabs on top, the tab's content, and a footer row with Done
        this.colX = this.previewX + stageW + 8;
        this.colW = this.winX + this.winW - 8 - this.colX;
        this.contentTop = this.winY + 24;
        this.footerY = bottomRow;
        int doneW = 60;
        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(this.colX + this.colW - doneW, bottomRow, doneW, 20).build());

        // --- Pets tab: search + habitat chips, then the collection grid ---
        int chipsW = this.chipsWidth();
        int searchW = Math.max(40, this.colW - chipsW - 4);
        this.searchBox = new EditBox(this.font, this.colX + 1, this.contentTop + 1, searchW - 2, 14,
                Component.literal("Search"));
        this.searchBox.setValue(this.query);
        this.searchBox.setResponder(text -> {
            this.query = text;
            this.page = 0;
            this.applyFilter();
        });
        this.onTab(Tab.PETS, this.searchBox);
        this.gridTop = this.contentTop + 20;
        this.columns = Math.max(4, this.colW / SLOT);
        this.rows = Math.max(2, (bottomRow - 4 - this.gridTop) / SLOT);
        this.gridLeft = this.colX + (this.colW - this.columns * SLOT) / 2;

        // --- Style tab: the pet's look, then the raft it rides on water ---
        int colHalf = (this.colW - 2) / 2;
        int y = this.contentTop + 12;
        this.nameTagButton = this.onTab(Tab.STYLE, Button.builder(Component.literal("Name Tag..."), b -> this.enterNaming())
                .bounds(this.colX, y, colHalf, 20).build());
        this.babyToggleButton = this.onTab(Tab.STYLE, Button.builder(this.babyToggleLabel(), b -> {
            Central.setPetBaby(!CONFIG.isBaby);
            b.setMessage(this.babyToggleLabel());
        }).bounds(this.colX + this.colW - colHalf, y, colHalf, 20).build());
        y += 22;
        this.skinButton = this.onTab(Tab.STYLE, Button.builder(this.skinLabel(), b -> {
            this.cycleSkin();
            b.setMessage(this.skinLabel());
        }).bounds(this.colX, y, this.colW, 20).build());
        y += 36;
        this.raftWoodButton = this.onTab(Tab.STYLE, Button.builder(this.raftWoodLabel(), b -> {
            String[] woods = io.github.aaronateataco.petsandpals.mob.PetRaftBlock.WOODS;
            int i = java.util.Arrays.asList(woods).indexOf(CONFIG.raftWood);
            CONFIG.raftWood = woods[(i + 1) % woods.length];
            this.raftPreview = null;
            b.setMessage(this.raftWoodLabel());
        }).bounds(this.colX, y, colHalf, 20).build());
        this.cushionButton = this.onTab(Tab.STYLE, Button.builder(this.cushionLabel(), b -> {
            // cycles through the 16 dyes plus a bare deck
            List<String> options = new ArrayList<>(List.of(io.github.aaronateataco.petsandpals.mob.PetRaftBlock.DYES));
            options.add("none");
            int i = options.indexOf(CONFIG.cushionColor);
            CONFIG.cushionColor = options.get((i + 1) % options.size());
            this.raftPreview = null;
            b.setMessage(this.cushionLabel());
        }).bounds(this.colX + this.colW - colHalf, y, colHalf, 20).build());

        // --- Locker tab: drawn by its panel, apart from the box that renames a look ---
        this.locker.stopRenaming();
        this.locker.layout(this.colX, this.colW, this.contentTop, this.footerY);
        this.renameX = this.colX + 1;
        this.renameY = this.footerY + 1;
        this.renameW = this.colW - 66;
        this.renameBox = new EditBox(this.font, this.renameX, this.renameY, this.renameW, 18, Component.literal("Look name"));
        this.renameBox.setMaxLength(PetLook.MAX_NAME);
        this.addRenderableWidget(this.renameBox);

        // --- Bond tab: friendship and the trick board ---
        int level = Friendship.levelFor(Friendship.points(CONFIG.activePet));
        y = this.contentTop + 56;
        io.github.aaronateataco.petsandpals.mob.PetLife.Trick[] tricks = io.github.aaronateataco.petsandpals.mob.PetLife.Trick.values();
        for (int i = 0; i < tricks.length; i++) {
            io.github.aaronateataco.petsandpals.mob.PetLife.Trick trick = tricks[i];
            boolean open = trick.unlocked(level);
            int trickW = (this.colW - 4) / 3;
            int bx = this.colX + (i % 3) * (trickW + 2);
            int by = y + (i / 3) * 22;
            Button trickButton = this.onTab(Tab.BOND, Button.builder(Component.literal(trick.label), b -> {
                // close first so the trick plays out in the world, not behind the menu
                this.onClose();
                Central.petTrick(trick);
            }).bounds(bx, by, trickW, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(open
                    ? "Ask your pet to " + trick.label.toLowerCase(java.util.Locale.ROOT)
                    : "Unlocks when your pet is your " + Friendship.levelName(trick.minLevel)))).build());
            trickButton.active = open && Boolean.TRUE.equals(CONFIG.petOn);
        }

        // --- Settings tab ---
        y = this.contentTop + 12;
        // speed and volume share a row so "Lively moods" fits without growing the window
        this.onTab(Tab.SETTINGS, new PercentSlider(this.colX, y, colHalf, 20, "Speed", 0.25, 3.0,
                CONFIG.petSpeed, value -> CONFIG.petSpeed = (float) value));
        this.onTab(Tab.SETTINGS, new PercentSlider(this.colX + this.colW - colHalf, y, colHalf, 20, "Volume", 0.0, 1.0,
                CONFIG.petVolume == null ? 1.0f : CONFIG.petVolume, value -> CONFIG.petVolume = (float) value));
        y += 22;
        this.onTab(Tab.SETTINGS, Button.builder(this.realPetLabel(), b -> {
            io.github.aaronateataco.petsandpals.compat.RealPetCompanions.toggleMode();
            b.setMessage(this.realPetLabel());
        }).bounds(this.colX, y, this.colW, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "How your pet acts when one of your real tamed pets (wolves, cats, other pet mods) is near: "
                        + "say hi with hearts, or step out of the way until it leaves."))).build());
        y += 22;
        this.onTab(Tab.SETTINGS, Button.builder(this.livelyLabel(), b -> {
            CONFIG.lifelike = Boolean.FALSE.equals(CONFIG.lifelike);
            this.saveConfig();
            b.setMessage(this.livelyLabel());
        }).bounds(this.colX, y, dreamsMenu() ? colHalf : this.colW, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Your pet potters around you, naps when you stand still, says hi back when you crouch three times, "
                        + "cheers when you find treasure or win a fight, dances to jukeboxes, and does tricks when you ask from its menu "
                        + "(crouch and right-click it)."))).build());
        //? if >=1.21.2 {
        if (dreamsMenu()) {
            this.onTab(Tab.SETTINGS, Button.builder(this.titlePetLabel(), b -> {
                CONFIG.titlePet = Boolean.FALSE.equals(CONFIG.titlePet);
                this.saveConfig();
                b.setMessage(this.titlePetLabel());
            }).bounds(this.colX + this.colW - colHalf, y, colHalf, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    "Your pet keeps you company on Dreams Menu's title screen, in the skin and outfit it wears now. "
                            + "Click it there to pet it."))).build());
        }
        y += 22;
        this.onTab(Tab.SETTINGS, Button.builder(this.shareLabel(), b -> {
            CONFIG.sharePet = !Boolean.TRUE.equals(CONFIG.sharePet);
            this.saveConfig();
            b.setMessage(this.shareLabel());
        }).bounds(this.colX, y, this.colW, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Players on the same server who also turned this on see your pet, and you see theirs. "
                        + "Uses the Pets&Pals relay, which checks your sign-in with Mojang and gets your name, "
                        + "your pet's species, look and name, and pet-pack files under 1 MB. Off by default."))).build());
        //?}
        y += 36;
        this.onTab(Tab.SETTINGS, Button.builder(Component.literal("Advanced settings..."), b -> {
            if (this.minecraft == null) return;
            try {
                ClientCompat.setScreen(this.minecraft, PetsConfigScreen.getInstance().getAdvancedConfigScreenFactory().create(this));
            } catch (Exception e) {
                // building the YACL screen can throw if the active pet's skin enum is
                // mismatched (see PetsConfigScreen's enumClass) - log instead of silently
                // doing nothing, which just looked like a dead button
                io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER.error(
                        "[Pets&Pals] Advanced settings screen failed to open for active pet '{}'", CONFIG.activePet, e);
            }
        }).bounds(this.colX, y, colHalf, 20).build());
        this.onTab(Tab.SETTINGS, Button.builder(Component.literal("Any mob..."), b -> this.openMobPicker())
                .bounds(this.colX + this.colW - colHalf, y, colHalf, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.literal("Pick any mob in the game, from any mod, to be your pet"))).build());

        // anvil naming page, shown in the right column: a name tag icon the player drags onto the stage
        this.tagRestX = this.colX + 2;
        this.tagRestY = this.contentTop + 14;
        this.dandelionRestX = this.tagRestX;
        this.dandelionRestY = this.tagRestY + 44;
        this.nameBox = new EditBox(this.font, this.tagRestX + 24, this.tagRestY - 1, this.colW - 28, 18,
                Component.literal("Name"));
        this.nameBox.setMaxLength(32);
        ClientCompat.setVisible(this.nameBox, false);
        this.addRenderableWidget(this.nameBox);
        this.namingCancelButton = Button.builder(Component.literal("Cancel"), b -> this.exitNaming())
                .bounds(this.colX, bottomRow, 60, 20).build();
        ClientCompat.setVisible(this.namingCancelButton, false);
        this.addRenderableWidget(this.namingCancelButton);

        this.applyFilter();
        this.applyNamingVisibility();
        this.updateSummonState();
    }

    /** Opens a tab by name ("pets", "style", "bond" or "settings"); used by the in-game tests. */
    /** For the self-test: the open tab's name. */
    public String currentTab() {
        return this.tab.name();
    }

    /** For the self-test: the middle of a tab's header, where a click opens it. */
    public int[] tabCenter(String name) {
        for (Tab t : Tab.values()) {
            if (t.name().equalsIgnoreCase(name)) return new int[]{this.tabX(t) + this.tabW(t) / 2, this.winY + 5 + 7};
        }
        return null;
    }

    /** For the in-game tests: a point on the Locker tab, see {@link LockerPanel#spot}. */
    public int[] lockerSpot(String what) {
        return this.locker.spot(what);
    }

    /** Each tab is as wide as its label plus an equal share of what's left, so five fit in small windows. */
    private int tabX(Tab tab) {
        int labels = 0;
        int before = 0;
        for (Tab t : Tab.values()) {
            if (t.ordinal() < tab.ordinal()) before += this.font.width(t.label);
            labels += this.font.width(t.label);
        }
        return this.colX + before + (this.colW - labels) * tab.ordinal() / Tab.values().length;
    }

    private int tabW(Tab tab) {
        int next = tab.ordinal() + 1;
        return (next < Tab.values().length ? this.tabX(Tab.values()[next]) : this.colX + this.colW) - this.tabX(tab);
    }

    public void showTab(String name) {
        for (Tab t : Tab.values()) {
            if (t.name().equalsIgnoreCase(name)) this.switchTab(t);
        }
    }

    /** Width of the All/Land/Sky/Sea chip row next to the search box. */
    private int chipsWidth() {
        int w = 0;
        for (Element el : Element.values()) w += this.font.width(elementLabel(el)) + 8;
        return w;
    }

    private static String elementLabel(Element el) {
        return switch (el) {
            case ALL -> "All";
            case LAND -> "Land";
            case SKY -> "Sky";
            case SEA -> "Sea";
        };
    }

    private boolean elementOpen(Element el) {
        // sky/sea catalogs open up alongside the rest of the roster
        return this.testingCatalog || el == Element.ALL || el == Element.LAND;
    }

    private void openMobPicker() {
        if (this.minecraft != null) ClientCompat.setScreen(this.minecraft, new MobPickerScreen(this.parent));
    }

    /** Registers a widget that's always on screen (outside the naming page). */
    private <T extends net.minecraft.client.gui.components.AbstractWidget> T track(T widget) {
        this.catalogWidgets.add(widget);
        return this.addRenderableWidget(widget);
    }

    /** Registers a widget that only shows on one tab. */
    private <T extends net.minecraft.client.gui.components.AbstractWidget> T onTab(Tab tab, T widget) {
        this.tabWidgets.computeIfAbsent(tab, t -> new ArrayList<>()).add(widget);
        return this.addRenderableWidget(widget);
    }

    private void switchTab(Tab tab) {
        this.locker.stopRenaming();
        this.tab = tab;
        // the locker dresses the pet that's out, so put it on the stage
        if (tab == Tab.LOCKER) this.selectActivePet();
        if (tab != Tab.PETS && this.getFocused() == this.searchBox) this.setFocused(null);
        this.applyNamingVisibility();
    }

    // --- what the locker panel needs from its window ---

    net.minecraft.client.gui.Font textFont() {
        return this.font;
    }

    /** Whether the stage shows the pet you have picked, not one you're only browsing. */
    boolean petOnStageIsOut() {
        return this.selected != null && this.selected.name().equals(CONFIG.activePet);
    }

    private void selectActivePet() {
        for (Entry entry : this.allSpecies) {
            if (entry.name().equals(CONFIG.activePet)) this.selected = entry;
        }
        this.updateSummonState();
    }

    /** A saved look went on: bring the stage and every button up to date. */
    void onLookWorn() {
        this.raftPreview = null;
        this.selectActivePet();
        this.babyToggleButton.setMessage(this.babyToggleLabel());
        this.raftWoodButton.setMessage(this.raftWoodLabel());
        this.cushionButton.setMessage(this.cushionLabel());
    }

    void speciesIcon(GuiGraphicsExtractor graphics, String species, int x, int y) {
        for (Entry entry : this.allSpecies) {
            if (entry.name().equals(species)) graphics.item(this.icon(entry), x, y);
        }
    }

    void showRenameBox(String name) {
        this.renameBox.setValue(name);
        ClientCompat.setVisible(this.renameBox, true);
        this.setInitialFocus(this.renameBox);
    }

    void hideRenameBox() {
        ClientCompat.setVisible(this.renameBox, false);
        this.setFocused(null);
    }

    String renameText() {
        return this.renameBox.getValue();
    }

    boolean overRenameBox(double mx, double my) {
        return in(mx, my, this.renameX, this.renameY, this.renameW, 18);
    }

    private void enterNaming() {
        if (this.selected == null || !this.selected.name().equals(CONFIG.activePet)) return;
        this.naming = true;
        AbstractPet pet = this.selectedPreview();
        this.nameBox.setValue(pet != null ? pet.getPlainTextName() : "");
        this.setFocused(this.nameBox);
        this.applyNamingVisibility();
    }

    private void exitNaming() {
        this.naming = false;
        this.draggingTag = false;
        this.draggingDandelion = false;
        this.applyNamingVisibility();
    }

    private void applyNamingVisibility() {
        for (net.minecraft.client.gui.components.AbstractWidget w : this.catalogWidgets) {
            ClientCompat.setVisible(w, true);
        }
        for (Map.Entry<Tab, List<net.minecraft.client.gui.components.AbstractWidget>> e : this.tabWidgets.entrySet()) {
            for (net.minecraft.client.gui.components.AbstractWidget w : e.getValue()) {
                ClientCompat.setVisible(w, !this.naming && e.getKey() == this.tab);
            }
        }
        ClientCompat.setVisible(this.renameBox, !this.naming && this.tab == Tab.LOCKER && this.locker.isRenaming());
        ClientCompat.setVisible(this.nameBox, this.naming);
        ClientCompat.setVisible(this.namingCancelButton, this.naming);
    }


    private static final int TAG_ICON_SIZE = 16;

    private int tagDrawX() {
        return this.draggingTag ? (int) (this.dragMouseX - TAG_ICON_SIZE / 2.0) : this.tagRestX;
    }

    private int tagDrawY() {
        return this.draggingTag ? (int) (this.dragMouseY - TAG_ICON_SIZE / 2.0) : this.tagRestY;
    }

    private boolean overTagIcon(double mouseX, double mouseY) {
        int x = this.tagRestX;
        int y = this.tagRestY;
        return mouseX >= x && mouseX < x + TAG_ICON_SIZE && mouseY >= y && mouseY < y + TAG_ICON_SIZE;
    }

    private boolean overPetStage(double mouseX, double mouseY) {
        return mouseX >= this.previewX && mouseX < this.previewX + this.previewW
                && mouseY >= this.previewY && mouseY < this.previewY + this.previewH;
    }

    // --- drag-a-golden-dandelion-onto-the-pet interaction (baby lock) ---

    private int dandelionDrawX() {
        return this.draggingDandelion ? (int) (this.dragMouseX - TAG_ICON_SIZE / 2.0) : this.dandelionRestX;
    }

    private int dandelionDrawY() {
        return this.draggingDandelion ? (int) (this.dragMouseY - TAG_ICON_SIZE / 2.0) : this.dandelionRestY;
    }

    private boolean overDandelionIcon(double mouseX, double mouseY) {
        int x = this.dandelionRestX;
        int y = this.dandelionRestY;
        return mouseX >= x && mouseX < x + TAG_ICON_SIZE && mouseY >= y && mouseY < y + TAG_ICON_SIZE;
    }

    /** Locks the baby pet's age and kicks off a small confirmation flash. */
    private void applyGoldenDandelion() {
        if (!CONFIG.isBaby || CONFIG.babyLocked) return;
        Central.applyGoldenDandelion();
        this.lockFlashSeconds = 0.0F;
    }

    /** Starts dragging the name tag or golden dandelion. True if the click was used. */
    private boolean onNamingPress(double x, double y, int button) {
        if (this.naming && button == 0 && this.overTagIcon(x, y)) {
            this.draggingTag = true;
            this.dragMouseX = x;
            this.dragMouseY = y;
            return true;
        }
        if (this.naming && CONFIG.isBaby && !CONFIG.babyLocked && button == 0
                && this.overDandelionIcon(x, y)) {
            this.draggingDandelion = true;
            this.dragMouseX = x;
            this.dragMouseY = y;
            return true;
        }
        return false;
    }

    private boolean onDrag(double x, double y) {
        if (this.draggingTag || this.draggingDandelion) {
            this.dragMouseX = x;
            this.dragMouseY = y;
            return true;
        }
        return false;
    }

    private boolean onRelease(double x, double y) {
        if (this.draggingTag) {
            this.draggingTag = false;
            if (this.overPetStage(x, y)) {
                this.applyNameTag();
            }
            return true;
        }
        if (this.draggingDandelion) {
            this.draggingDandelion = false;
            if (this.overPetStage(x, y)) {
                this.applyGoldenDandelion();
            }
            return true;
        }
        return false;
    }

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        // the drawn tabs, chips, slots and arrows think in GLFW numbers (left = 0); 26.3+ events count from 1
        int button = event.button() == ClientCompat.LEFT_MOUSE ? 0 : Math.max(1, event.button());
        return this.onPress(event.x(), event.y(), button) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        return this.onDrag(event.x(), event.y()) || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        return this.onRelease(event.x(), event.y()) || super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double x, double y, int button) {
        return this.onPress(x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dragX, double dragY) {
        return this.onDrag(x, y) || super.mouseDragged(x, y, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return this.onRelease(x, y) || super.mouseReleased(x, y, button);
    }
    *///?}

    // Enter keeps the name typed for a saved look
    //? if >=1.21.9 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (this.locker.isRenaming() && event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) {
            this.locker.stopRenaming();
            return true;
        }
        return super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (this.locker.isRenaming() && (key == 257 || key == 335)) {
            this.locker.stopRenaming();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
    *///?}

    /** Writes the typed name and kicks off the settling dangle animation. */
    private void applyNameTag() {
        String name = this.nameBox.getValue().trim();
        // naming only ever targets the pet currently out, matching the "Name Tag..."
        // button's own enable check - this can't silently switch the active pet
        if (name.isEmpty() || this.selected == null || !this.selected.name().equals(CONFIG.activePet)) return;
        Central.setActivePetName(name);
        Central.refreshPetNames();
        this.dangleName = name;
        this.dangleSeconds = 0.0F;
        this.exitNaming();
    }

    /** Species id -> Central's static field holding that species' pet, found once by reflection. */
    private static Map<String, Field> previewFields;

    /**
     * The current pet instance Central holds for a species, for the preview. Central builds new
     * instances on every summon, so this reads the fields each time: a cached instance would be
     * the removed old pet after Summon or Call pet, and the stage would go blank.
     */
    static AbstractPet previewPet(String species) {
        if (previewFields == null) {
            previewFields = new HashMap<>();
            for (Field field : Central.class.getFields()) {
                if (AbstractPet.class.isAssignableFrom(field.getType())) {
                    String snake = field.getName().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
                    previewFields.put(snake, field);
                }
            }
        }
        Field field = previewFields.get(species);
        if (field == null) return null;
        try {
            return (AbstractPet) field.get(null);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private AbstractPet selectedPreview() {
        if (this.selected == null) return null;
        if (this.selected.isAddon()) return this.addonPreview(this.selected.addon());
        return previewPet(this.selected.name().toLowerCase(Locale.ROOT));
    }

    /**
     * The live pet if this addon species is the one out, otherwise an unspawned copy
     * built only so the stage has something to draw (built-in pets get the same from
     * Central's pre-built instances). Null if the addon's factory fails.
     */
    private AbstractPet addonPreview(PetSpecies species) {
        AbstractPet live = Central.addonPet;
        if (live != null && !live.isRemoved() && species.id().equals(CONFIG.activePet)) return live;
        AbstractPet cached = this.addonPreviews.get(species.id());
        if (cached != null && !cached.isRemoved()) return cached;
        if (this.minecraft == null || this.minecraft.level == null) return null;
        try {
            AbstractPet built = species.create(this.minecraft.level);
            if (built != null) {
                built.setCustomName(Component.literal(Central.addonPetName(species)));
                this.addonPreviews.put(species.id(), built);
            }
            return built;
        } catch (Throwable t) {
            io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER.error(
                    "[Pets&Pals] Couldn't build a Menagerie preview for addon pet {}", species.id(), t);
            return null;
        }
    }

    /** Unspawned copies of the real mob for "any mob" pets, keyed by mob type. */
    private final java.util.Map<net.minecraft.world.entity.EntityType<?>, LivingEntity> mimicLooks = new java.util.HashMap<>();

    /**
     * What to draw on the stage for {@code pet}. An "any mob" pet is an invisible stand-in
     * whose look (its skin) only appears once it ticks in the world, so a preview copy never
     * showed anything. Draw the live skin, or else a copy of the real mob.
     */
    LivingEntity stageEntity(AbstractPet pet) {
        if (!(pet instanceof io.github.aaronateataco.petsandpals.mob.MimicPet mimic)) return pet;
        LivingEntity skin = mimic.skin();
        if (skin != null && !skin.isRemoved()) return skin;
        net.minecraft.world.entity.EntityType<?> type = mimic.mimicType();
        if (type == null || this.minecraft == null || this.minecraft.level == null) return pet;
        LivingEntity look = this.mimicLooks.get(type);
        if (look == null && !this.mimicLooks.containsKey(type)) {
            try {
                net.minecraft.world.entity.Entity created = type.create(this.minecraft.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
                look = created instanceof LivingEntity living ? living : null;
            } catch (RuntimeException | LinkageError e) {
                look = null;
            }
            this.mimicLooks.put(type, look); // remember failures too, so we don't retry every frame
        }
        if (look == null) return pet;
        look.setCustomName(pet.getCustomName());
        return look;
    }

    private boolean unlocked(Entry species) {
        // addon pets are their authors' call, so they're never held back as "coming soon"
        return this.testingCatalog || species.isAddon() || PUBLIC_PETS.contains(species.name());
    }


    /** Arrows on the stage: browse the roster without summoning anything. */
    private void cycleSelected(int direction) {
        if (this.filtered.isEmpty()) return;
        int i = this.filtered.indexOf(this.selected);
        this.selected = this.filtered.get(Math.floorMod(i + direction, this.filtered.size()));
        this.page = Math.max(0, this.filtered.indexOf(this.selected)) / this.pageSize();
        this.rebuildGrid();
        this.updateSummonState();
    }

    private int pageSize() {
        return Math.max(1, this.columns * this.rows);
    }

    /** Slots in the grid: every filtered pet, plus the "any mob" slot at the end. */
    private int slotCount() {
        return this.filtered.size() + 1;
    }

    private int pageCount() {
        return Math.max(1, (this.slotCount() + this.pageSize() - 1) / this.pageSize());
    }

    private void applyFilter() {
        String q = this.query.trim().toLowerCase(Locale.ROOT);
        this.filtered = this.allSpecies.stream()
                .filter(p -> this.element == Element.ALL || p.element() == this.element)
                .filter(p -> q.isEmpty() || p.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(q))
                .toList();
        this.rebuildGrid();
    }

    /** The grid is drawn, not built from widgets; this only keeps the page in range. */
    private void rebuildGrid() {
        this.page = PetMath.clamp(this.page, 0, this.pageCount() - 1);
    }

    private void updateSummonState() {
        if (this.summonButton != null) {
            this.summonButton.active = this.selected != null && this.unlocked(this.selected);
        }
        boolean isActivePet = this.selected != null && this.selected.name().equals(CONFIG.activePet);
        if (this.nameTagButton != null) {
            // naming only applies to the pet you actually have out
            this.nameTagButton.active = isActivePet;
        }
        if (this.skinButton != null) {
            if (this.minecraft != null) {
                // keeps /petskin's own chat suggestions in sync too - they used to go
                // stale after switching species from this screen instead of the command
                Central.updateSuggestions(this.minecraft);
            }
            this.skinButton.active = isActivePet && !this.availableSkins().isEmpty();
            this.skinButton.setMessage(this.skinLabel());
        }
    }

    private Component raftWoodLabel() {
        String wood = CONFIG.raftWood == null ? "spruce" : CONFIG.raftWood;
        String pretty = wood.replace('_', ' ');
        return Component.literal("Raft: " + Character.toUpperCase(pretty.charAt(0)) + pretty.substring(1));
    }

    private Component cushionLabel() {
        String dye = CONFIG.cushionColor == null ? "none" : CONFIG.cushionColor;
        String pretty = dye.equals("none") ? "none" : dye.replace('_', ' ');
        return Component.literal("Cushion: " + Character.toUpperCase(pretty.charAt(0)) + pretty.substring(1));
    }

    // --- pet skin cycling ---
    //
    // Species skins live in per-species CONFIG fields (catSkin, foxSkin, ...) that
    // only /petskin's giant per-species switch statement knows how to write safely -
    // that command is flagged in its own comment as fragile ("re-created from
    // bytecode"), so this reuses it wholesale via the same public path the chat
    // input takes (ClientPacketListener#sendCommand, which Fabric's client-command
    // mixin intercepts before it'd ever reach the server) instead of duplicating or
    // touching that logic. Reading the *current* skin uses reflection against the
    // matching CONFIG field, mirroring the same pattern already used by
    // previewPet() above for a config-field lookup by convention rather than a
    // hardcoded switch.

    private static String skinFieldName(String species) {
        StringBuilder sb = new StringBuilder();
        boolean upperNext = false;
        for (char c : species.toCharArray()) {
            if (c == '_') {
                upperNext = true;
                continue;
            }
            sb.append(upperNext ? Character.toUpperCase(c) : c);
            upperNext = false;
        }
        sb.append("Skin");
        return sb.toString();
    }

    /** Every valid skin name for the active pet, or empty if it doesn't have any. */
    private List<String> availableSkins() {
        return Central.currentSuggestions.stream()
                .filter(s -> !s.equals("baby") && !s.equals("adult"))
                .toList();
    }

    /** The active pet's current skin, normalized to match the suggestion list's spacing. */
    private String currentSkin() {
        PetSpecies addon = PetsAndPalsApi.getSpecies(CONFIG.activePet);
        if (addon != null) return PetsAndPalsApi.selectedSkin(addon);
        try {
            Field field = PetsConfig.class.getField(skinFieldName(CONFIG.activePet));
            Object value = field.get(CONFIG);
            return value == null ? null : value.toString().replace('_', ' ');
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private void cycleSkin() {
        if (this.minecraft == null || this.minecraft.player == null) return;
        List<String> skins = this.availableSkins();
        if (skins.isEmpty()) return;
        int i = skins.indexOf(this.currentSkin());
        String next = skins.get((i + 1) % skins.size());
        // /pals skin always exists, even with short names off or Pets Mod owning /petskin
        this.minecraft.player.connection.sendCommand("pals skin " + next);
    }

    private Component skinLabel() {
        String skin = this.currentSkin();
        if (skin == null || skin.isEmpty()) return Component.literal("Skin: default");
        return Component.literal("Skin: " + Character.toUpperCase(skin.charAt(0)) + skin.substring(1));
    }

    /** Throwaway raft entity used only to extract a render state for the preview. */
    private io.github.aaronateataco.petsandpals.mob.PetRaft raftPreview() {
        if (this.raftPreview == null && this.minecraft != null && this.minecraft.level != null) {
            var raft = new io.github.aaronateataco.petsandpals.mob.PetRaft(
                    io.github.aaronateataco.petsandpals.PetsInitializer.PET_RAFT, this.minecraft.level);
            String[] woods = io.github.aaronateataco.petsandpals.mob.PetRaftBlock.WOODS;
            int style = Math.max(0, java.util.Arrays.asList(woods).indexOf(CONFIG.raftWood));
            int cushion = "none".equals(CONFIG.cushionColor)
                    ? io.github.aaronateataco.petsandpals.mob.PetRaftBlock.NO_CUSHION
                    : Math.max(0, java.util.Arrays.asList(io.github.aaronateataco.petsandpals.mob.PetRaftBlock.DYES)
                            .indexOf(CONFIG.cushionColor));
            raft.blockState = io.github.aaronateataco.petsandpals.PetsInitializer.PET_RAFT_BLOCK.defaultBlockState()
                    .setValue(io.github.aaronateataco.petsandpals.mob.PetRaftBlock.STYLE, style)
                    .setValue(io.github.aaronateataco.petsandpals.mob.PetRaftBlock.CUSHION, cushion);
            this.raftPreview = raft;
        }
        return this.raftPreview;
    }

    /** Whether Dreams Menu is installed, whose title screen can show your pet (1.21.2+). */
    private static boolean dreamsMenu() {
        //? if >=1.21.2 {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dreamsmenu");
        //?} else {
        /*return false;
        *///?}
    }

    private Component titlePetLabel() {
        return Component.literal(Boolean.FALSE.equals(CONFIG.titlePet) ? "Title pet: OFF" : "Title pet: ON");
    }

    private Component livelyLabel() {
        if (dreamsMenu()) return Component.literal(Boolean.FALSE.equals(CONFIG.lifelike) ? "Lively: OFF" : "Lively: ON");
        return Component.literal(Boolean.FALSE.equals(CONFIG.lifelike) ? "Lively moods: OFF" : "Lively moods: ON");
    }

    private Component shareLabel() {
        return Component.literal(Boolean.TRUE.equals(CONFIG.sharePet) ? "Share my pet online: ON" : "Share my pet online: OFF");
    }

    private Component realPetLabel() {
        return Component.literal("stepaside".equals(CONFIG.realPetMode) ? "Real pets: Step aside" : "Real pets: Greet");
    }

    private Component petToggleLabel() {
        return Component.literal(Boolean.TRUE.equals(CONFIG.petOn) ? "Pet: ON" : "Pet: OFF");
    }

    private Component babyToggleLabel() {
        return Component.literal(CONFIG.isBaby ? "Baby" : "Adult");
    }


    /** The spawn egg for a species, or a name tag for pets the game has no egg for. */
    private ItemStack icon(Entry entry) {
        ItemStack cached = this.icons.get(entry.name());
        if (cached != null) return cached;
        ItemStack icon = stackOf(Items.NAME_TAG);
        if (!entry.isAddon()) {
            var egg = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                    net.minecraft.resources.Identifier.withDefaultNamespace(entry.name().toLowerCase(Locale.ROOT) + "_spawn_egg"));
            if (egg.isPresent() && egg.get() != Items.AIR) icon = stackOf(egg.get());
        }
        if (!icon.isEmpty()) this.icons.put(entry.name(), icon);
        return icon;
    }

    /**
     * An item stack, or an empty one where none can be made yet: NeoForge binds item components
     * only once a world's registries load, so from the title screen (its mod list's Config
     * button) {@code new ItemStack} throws. The Menagerie then just draws no item icons.
     */
    private static ItemStack stackOf(net.minecraft.world.level.ItemLike item) {
        try {
            return new ItemStack(item);
        } catch (NullPointerException e) {
            return ItemStack.EMPTY;
        }
    }

    // clicking a species applies it right away
    private void applySelected() {
        if (this.selected == null || !this.unlocked(this.selected)) return;
        CONFIG.activePet = this.selected.name();
        this.saveConfig();
        if (this.minecraft != null && this.minecraft.level != null && Boolean.TRUE.equals(CONFIG.petOn)) {
            Central.despawnPet();
            Central.summonPet();
            Central.refreshChatSuggestor(this.minecraft);
        }
    }

    private void summonSelected() {
        if (this.selected == null || !this.unlocked(this.selected)) return;
        CONFIG.activePet = this.selected.name();
        CONFIG.petOn = true;
        this.saveConfig();
        Central.despawnPet();
        Central.summonPet();
        if (this.petToggleButton != null) this.petToggleButton.setMessage(this.petToggleLabel());
        if (this.minecraft != null) {
            Central.refreshChatSuggestor(this.minecraft);
        }
        this.rebuildGrid();
        this.updateSummonState();
    }

    private void saveConfig() {
        AutoConfig.getConfigHolder(PetsConfig.class).save();
    }


    // ------------------------------------------------------------------ drawing

    // 1.21.6+ draws the screen background before render(), so render() draws the window itself;
    // between 1.20.2 and 1.21.6 render() starts with the background, so it goes in there
    //? if >=1.20.2 && <1.21.6 {
    /*@Override
    public void renderBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.drawWindow(graphics, mouseX, mouseY);
    }
    *///?}

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        this.drawWindow(graphics, mouseX, mouseY);
        super.extractRenderState(graphics);
    *///?} else if >=26.1 {
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.drawWindow(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    //?} else if >=1.21.6 {
    /*public void render(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.drawWindow(graphics, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    *///?} else if >=1.20 {
    /*public void render(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // the window is drawn by renderBackground, which super.render() calls first
        super.render(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    /*public void render(com.mojang.blaze3d.vertex.@NotNull PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        // before 1.20 a screen draws its own background (dirt, or the dimmed world)
        this.renderBackground(poseStack);
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(poseStack);
        this.drawWindow(graphics, mouseX, mouseY);
        super.render(poseStack, mouseX, mouseY, partialTick);
    *///?}
        // on top of the widgets: the search placeholder, then drag icons and fades
        if (!this.naming && this.tab == Tab.PETS && this.searchBox.getValue().isEmpty()
                && this.getFocused() != this.searchBox) {
            graphics.text(this.font, Component.literal("Search..."), this.colX + 5,
                    this.contentTop + 4, 0xFF8A8A8A, false);
        }
        this.renderOverlays(graphics, partialTick);
    }

    /** The whole window under the widgets: panel, stage, tabs and the active tab's content. */
    private void drawWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.panel(graphics, this.winX, this.winY, this.winW, this.winH);
        graphics.text(this.font, this.title, this.winX + 8, this.winY + 7, C_TEXT, false);
        Wardrobe.tryOn(!this.naming && this.tab == Tab.LOCKER ? this.locker.tryingOn(mouseX, mouseY) : null);
        this.drawStage(graphics, mouseX, mouseY);
        Wardrobe.tryOn(null); // only on the stage, not on the pet out in the world

        if (this.naming) {
            this.drawNamingPage(graphics, mouseX, mouseY);
            return;
        }

        // tabs: a segmented strip across the top of the right column
        int tabY = this.winY + 5;
        this.trough(graphics, this.colX, tabY, this.colW, 14);
        for (Tab t : Tab.values()) {
            int sx = this.tabX(t);
            int sw = this.tabW(t);
            boolean hover = in(mouseX, mouseY, sx, tabY, sw, 14);
            this.segment(graphics, sx, tabY, sw, 14, t.label, t == this.tab, hover, true);
        }

        switch (this.tab) {
            case PETS -> this.drawPetsTab(graphics, mouseX, mouseY);
            case LOCKER -> this.locker.draw(graphics, mouseX, mouseY);
            case STYLE -> {
                this.label(graphics, "Your pet", this.contentTop + 2);
                this.label(graphics, "Raft (on water)", this.contentTop + 60);
                this.note(graphics, "Hover a raft button to see it on the stage", this.contentTop + 96);
                if (this.selected == null || !this.selected.name().equals(CONFIG.activePet)) {
                    this.footerText(graphics, "Summon this pet to restyle it", C_TEXT_SOFT, this.colX);
                }
            }
            case BOND -> this.drawBondTab(graphics);
            case SETTINGS -> {
                this.label(graphics, "Behaviour", this.contentTop + 2);
                this.label(graphics, "More", this.contentTop + 82);
                this.note(graphics, "Names and skins are saved per pet", this.contentTop + 118);
            }
        }
    }

    /** Friendship level, a progress bar to the next level, and how to grow it. */
    private void drawBondTab(GuiGraphicsExtractor graphics) {
        int points = Friendship.points(CONFIG.activePet);
        int level = Friendship.levelFor(points);
        int next = Friendship.nextThreshold(level);
        this.label(graphics, "Your " + Central.activePetDisplayName() + " is your", this.contentTop + 2);
        graphics.text(this.font, Component.literal(Friendship.levelName(level)), this.colX, this.contentTop + 14,
                0xFFC0398F, false);
        // progress bar to the next level
        int barY = this.contentTop + 26;
        this.trough(graphics, this.colX, barY, this.colW, 8);
        int floor = Friendship.nextThreshold(level - 1 < 0 ? -1 : level - 1);
        if (level == 0) floor = 0;
        double frac = next < 0 ? 1.0 : (points - floor) / (double) Math.max(1, next - floor);
        int fill = (int) ((this.colW - 2) * Math.max(0.0, Math.min(1.0, frac)));
        if (fill > 0) graphics.fill(this.colX + 1, barY + 1, this.colX + 1 + fill, barY + 7, 0xFFE0559F);
        this.note(graphics, next < 0 ? "Inseparable!" : points + " / " + next + " to " + Friendship.levelName(level + 1),
                this.contentTop + 36);
        this.label(graphics, "Tricks", this.contentTop + 46);
        this.note(graphics, "Pet it, say hi (crouch 3x), offer treats", this.contentTop + 104);
        this.note(graphics, "Crouch + right-click: pet menu", this.contentTop + 114);
    }

    private void drawPetsTab(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // search box frame + habitat chips
        int chipsW = this.chipsWidth();
        int chipX = this.colX + this.colW - chipsW;
        this.trough(graphics, chipX, this.contentTop, chipsW, 16);
        String info = null;
        int x = chipX;
        for (Element el : Element.values()) {
            int w = this.font.width(elementLabel(el)) + 8;
            boolean open = this.elementOpen(el);
            boolean hover = in(mouseX, mouseY, x, this.contentTop, w, 16);
            this.segment(graphics, x, this.contentTop, w, 16, elementLabel(el), el == this.element, hover && open, open);
            if (hover && !open) info = elementLabel(el) + " pets are coming soon";
            x += w;
        }

        // the collection: one slot per pet, spawn eggs as icons, plus "any mob" at the end
        int start = this.page * this.pageSize();
        int hovered = this.slotAt(mouseX, mouseY);
        if (hovered < 0 && this.overAnyMobLabel(mouseX, mouseY)) hovered = this.filtered.size();
        for (int i = 0; i < this.pageSize() && start + i < this.slotCount(); i++) {
            int index = start + i;
            int sx = this.gridLeft + (i % this.columns) * SLOT;
            int sy = this.gridTop + (i / this.columns) * SLOT;
            this.slot(graphics, sx, sy);
            if (index == this.filtered.size()) {
                // "any mob": a green slot with a bold plus, and a label beside it when there's room
                graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFF4E8F34);
                graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + 2, 0xFF7CC458);
                graphics.fill(sx + 8, sy + 4, sx + 10, sy + 14, 0xFFFFFFFF);
                graphics.fill(sx + 4, sy + 8, sx + 14, sy + 10, 0xFFFFFFFF);
                int col = i % this.columns;
                String any = "Any mob...";
                if ((this.columns - col - 1) * SLOT >= this.font.width(any) + 6) {
                    graphics.text(this.font, Component.literal(any), sx + SLOT + 4, sy + 5,
                            index == hovered ? 0xFF2E6B1E : C_TEXT, false);
                }
                if (index == hovered) info = "Any mob, from any mod, as your pet";
            } else {
                Entry entry = this.filtered.get(index);
                graphics.item(this.icon(entry), sx + 1, sy + 1);
                boolean open = this.unlocked(entry);
                if (!open) graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xB0303030);
                if (entry.name().equals(CONFIG.activePet)) {
                    graphics.fill(sx + 12, sy + 1, sx + 17, sy + 6, 0xFF1D4F12);
                    graphics.fill(sx + 13, sy + 2, sx + 16, sy + 5, 0xFF7CFC5A);
                }
                if (entry.equals(this.selected)) {
                    this.frame(graphics, sx, sy, SLOT, SLOT, 0xFFFFFFFF);
                    this.frame(graphics, sx + 1, sy + 1, SLOT - 2, SLOT - 2, 0xFFFFE066);
                }
                if (index == hovered) {
                    String name = entry.getDisplayName().getString();
                    info = capitalize(name)
                            + (open ? "  \u00b7  " + entry.origin() : "  \u00b7  coming soon");
                }
            }
            if (index == hovered) graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0x80FFFFFF);
        }
        if (this.filtered.isEmpty()) {
            graphics.text(this.font, Component.literal("No pets match"), this.gridLeft + SLOT + 4,
                    this.gridTop + 5, C_TEXT_SOFT, false);
        }

        // footer: page arrows when there's more than one page, then what's under the mouse
        int textX = this.colX;
        if (this.pageCount() > 1) {
            boolean prevHover = in(mouseX, mouseY, this.colX, this.footerY + 3, 14, 14);
            this.segment(graphics, this.colX, this.footerY + 3, 14, 14, "<", false, prevHover && this.page > 0, this.page > 0);
            String pages = (this.page + 1) + "/" + this.pageCount();
            int pw = this.font.width(pages);
            graphics.text(this.font, Component.literal(pages), this.colX + 18, this.footerY + 6, C_TEXT, false);
            int nx = this.colX + 22 + pw;
            boolean more = this.page < this.pageCount() - 1;
            this.segment(graphics, nx, this.footerY + 3, 14, 14, ">", false,
                    in(mouseX, mouseY, nx, this.footerY + 3, 14, 14) && more, more);
            textX = nx + 20;
        }
        if (info == null) {
            long open = this.filtered.stream().filter(this::unlocked).count();
            info = this.filtered.size() + " pets" + (open < this.filtered.size() ? "  \u00b7  " + open + " ready" : "");
        }
        this.footerText(graphics, info, C_TEXT, textX);
    }

    /** One line of text in the footer row, clipped so it never runs under Done. */
    void footerText(GuiGraphicsExtractor graphics, String text, int color, int x) {
        int room = this.colX + this.colW - 64 - x;
        if (room <= 0) return;
        String clipped = this.font.plainSubstrByWidth(text, room);
        graphics.text(this.font, Component.literal(clipped), x, this.footerY + 6, color, false);
    }

    /** A soft grey hint line, only drawn when it clears the footer row. */
    private void note(GuiGraphicsExtractor graphics, String text, int y) {
        if (y + 10 > this.footerY) return;
        graphics.text(this.font, Component.literal(this.font.plainSubstrByWidth(text, this.colW)), this.colX, y,
                C_TEXT_SOFT, false);
    }

    void label(GuiGraphicsExtractor graphics, String text, int y) {
        graphics.text(this.font, Component.literal(text), this.colX, y, C_TEXT, false);
    }

    /** The diorama: a sky, a strip of grass, and the selected pet standing on it. */
    private void drawStage(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x0 = this.previewX;
        int y0 = this.previewY;
        int x1 = x0 + this.previewW;
        int y1 = y0 + this.previewH;
        // inset frame, like a slot
        graphics.fill(x0 - 1, y0 - 1, x1, y0, C_SLOT_DARK);
        graphics.fill(x0 - 1, y0, x0, y1, C_SLOT_DARK);
        graphics.fill(x0, y1, x1 + 1, y1 + 1, C_LIGHT);
        graphics.fill(x1, y0 - 1, x1 + 1, y1, C_LIGHT);
        // sky: a soft vertical gradient in bands
        int bands = 12;
        for (int i = 0; i < bands; i++) {
            int top = y0 + (this.groundY - y0) * i / bands;
            int bottom = y0 + (this.groundY - y0) * (i + 1) / bands;
            graphics.fill(x0, top, x1, bottom, lerpColor(0xFF6E9FDB, 0xFFC9E0F6, i / (float) (bands - 1)));
        }
        // ground: grass with a few tufts, then dirt
        graphics.fill(x0, this.groundY, x1, this.groundY + 3, 0xFF6AAE3E);
        graphics.fill(x0, this.groundY + 3, x1, this.groundY + 4, 0xFF4C8A2A);
        graphics.fill(x0, this.groundY + 4, x1, y1, 0xFF8A6243);
        for (int gx = x0 + 3; gx < x1 - 2; gx += 7) {
            int h = ((gx * 31) % 3) + 1;
            graphics.fill(gx, this.groundY - h, gx + 1, this.groundY, 0xFF6AAE3E);
            graphics.fill(gx + 2, this.groundY + 6 + (gx % 3), gx + 4, this.groundY + 7 + (gx % 3), 0xFF6E4C33);
        }

        String dirtText = null;
        int dirtColor = 0xFFF2E2C4;

        // hovering the raft/cushion buttons swaps the stage to the raft itself
        PetLook look = !this.naming && this.tab == Tab.LOCKER ? this.locker.lookAt(mouseX, mouseY) : null;
        boolean raftHover = !this.naming && this.tab == Tab.STYLE
                && ((this.raftWoodButton != null && this.raftWoodButton.isHovered())
                || (this.cushionButton != null && this.cushionButton.isHovered()));
        if (raftHover) {
            this.drawRaft(graphics, x0, y0, x1, this.groundY + 6);
            dirtText = "Raft";
        } else if (look != null) {
            // pointing at a saved look shows it here, full size
            this.locker.drawLook(graphics, look, x0 + 1, y0 + 30, x1 - 1, this.groundY + 1, 72.0F, mouseX, mouseY);
            this.nameplate(graphics, look.name, io.github.aaronateataco.petsandpals.locker.Locker.speciesName(look.species));
            dirtText = look.favourite ? "Favourite look" : "Saved look";
        } else if (this.selected != null) {
            AbstractPet pet = this.selectedPreview();
            if (pet != null && !pet.isRemoved()) {
                // the live pet hides while its spawn animation plays (and in orb form); with the
                // game paused behind this screen, Summon would otherwise leave the stage empty
                LivingEntity stage = this.stageEntity(pet);
                // a model that dangles below its feet (ghast tentacles) is stood on its lowest
                // point and sized by its full drawn height, so it stays inside the stage
                float hang = stage instanceof AbstractPet staged ? staged.modelHangBelow() : 0.0F;
                float h = Math.max(0.3F, stage.getBbHeight() + hang);
                float w = Math.max(0.3F, stage.getBbWidth());
                float availH = this.groundY - (y0 + 30);
                float availW = this.previewW - 40;
                int scale = (int) PetMath.clamp(Math.min(availH / h, availW / (w * 1.8F)), 8.0F, 72.0F);
                int standY = this.groundY - Math.round(hang * scale);
                boolean hidden = stage.isInvisible();
                if (hidden) stage.setInvisible(false);
                try {
                    this.drawOnGround(graphics, x0 + 1, y0 + 1, x1 - 1, standY + 1, scale, h - hang,
                            mouseX, mouseY, stage);
                } finally {
                    if (hidden) stage.setInvisible(true);
                }
                dirtText = String.format(Locale.ROOT, "%.1f m tall", pet.getBbHeight());
            } else {
                String msg = "Previews need a world";
                graphics.text(this.font, Component.literal(msg), (x0 + x1) / 2 - this.font.width(msg) / 2,
                        (y0 + this.groundY) / 2, 0xFF2E4A6E, false);
            }
            // the pet that's out says so even if the catalog still lists it as coming soon
            // (e.g. picked with /petspecies)
            if (this.selected.name().equals(CONFIG.activePet) && Boolean.TRUE.equals(CONFIG.petOn)) {
                dirtText = "Following you";
                dirtColor = 0xFFB6FF8F;
            } else if (!this.unlocked(this.selected)) {
                dirtText = "Coming soon";
                dirtColor = 0xFFFFE066;
            }

            this.nameplate(graphics, capitalize(this.selected.getDisplayName().getString()), this.selected.origin());
        }
        if (dirtText != null) {
            graphics.text(this.font, Component.literal(dirtText), (x0 + x1) / 2 - this.font.width(dirtText) / 2,
                    this.groundY + 7, dirtColor, true);
        }

        // browse arrows on the stage's sides
        if (!this.naming) {
            int ay = this.arrowY();
            this.stageArrow(graphics, x0 + 3, ay, "<", in(mouseX, mouseY, x0 + 3, ay, 12, 16));
            this.stageArrow(graphics, x1 - 15, ay, ">", in(mouseX, mouseY, x1 - 15, ay, 12, 16));
        }

        // dragging a name tag or dandelion over the stage lights it up
        if ((this.draggingTag || this.draggingDandelion) && this.overPetStage(this.dragMouseX, this.dragMouseY)) {
            this.frame(graphics, x0, y0, this.previewW, this.previewH, 0xFF55FF55);
        }
    }

    /** A name on a dark pill at the top of the stage, and a line underneath. */
    private void nameplate(GuiGraphicsExtractor graphics, String name, String sub) {
        int y0 = this.previewY;
        int cx = this.previewX + this.previewW / 2;
        int nw = this.font.width(name);
        graphics.fill(cx - nw / 2 - 4, y0 + 4, cx + nw / 2 + 4, y0 + 16, 0x90000000);
        graphics.text(this.font, Component.literal(name), cx - nw / 2, y0 + 6, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal(sub), cx - this.font.width(sub) / 2, y0 + 19, 0xFF34557F, false);
    }

    private int arrowY() {
        return this.previewY + 28 + (this.groundY - this.previewY - 28) / 2 - 8;
    }

    private void stageArrow(GuiGraphicsExtractor graphics, int x, int y, String glyph, boolean hover) {
        graphics.fill(x, y, x + 12, y + 16, hover ? 0xA0000000 : 0x50000000);
        graphics.text(this.font, Component.literal(glyph), x + 6 - this.font.width(glyph) / 2, y + 4, 0xFFFFFFFF, true);
    }

    /**
     * Draws {@code entity} with its feet on {@code groundY}. The inventory-entity helper centres the
     * mob in its box (1.20.2+) or stands it near the box's bottom (older), so the box is sized to match.
     */
    void drawOnGround(GuiGraphicsExtractor graphics, int left, int top, int right, int groundY,
                              int scale, float height, int mouseX, int mouseY, LivingEntity entity) {
        float yOffset = 0.0625F;
        //? if >=1.20.2 {
        int bottom = Math.round(2.0F * groundY - (height + 2.0F * yOffset) * scale) - top;
        //?} else {
        /*int bottom = Math.round((groundY + yOffset * scale - 0.1F * top) / 0.9F);
        *///?}
        ClientCompat.entityInInventory(graphics, left, top, right, bottom, scale, yOffset, mouseX, mouseY, entity);
    }

    private void drawRaft(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        var raft = this.raftPreview();
        if (raft == null || this.minecraft == null) return;
        //? if >=1.21.2 {
        @SuppressWarnings({"rawtypes", "unchecked"})
        net.minecraft.client.renderer.entity.EntityRenderer renderer =
                this.minecraft.getEntityRenderDispatcher().getRenderer(raft);
        @SuppressWarnings("unchecked")
        net.minecraft.client.renderer.entity.state.EntityRenderState state =
                renderer.createRenderState(raft, 1.0f);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        // slow turntable spin with a slight top-down tilt
        float spin = (System.currentTimeMillis() % 8000L) / 8000.0F * ((float) Math.PI * 2.0F);
        org.joml.Quaternionf tilt = new org.joml.Quaternionf().rotateX(-0.5F);
        org.joml.Quaternionf pose = new org.joml.Quaternionf().rotateZ((float) Math.PI)
                .mul(tilt).rotateY(spin);
        graphics.entity(state, (y1 - y0) * 0.55F,
                new org.joml.Vector3f(0.0F, 0.35F, 0.0F), pose, tilt,
                x0, y0, x1, y1);
        //?}
    }

    /** Anvil naming page, in the right column: type a name, then drag the tag onto the pet. */
    private void drawNamingPage(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, Component.literal("Name your pet"), this.colX, this.winY + 7, C_TEXT, false);
        this.slot(graphics, this.tagRestX - 1, this.tagRestY - 1);
        boolean overStage = this.overPetStage(mouseX, mouseY);
        String tagHint = this.draggingTag
                ? (overStage ? "Release to attach!" : "Drag onto your pet")
                : "Then drag the tag onto your pet";
        this.hint(graphics, tagHint, this.tagRestY + 22, overStage && this.draggingTag);

        if (CONFIG.isBaby) {
            this.slot(graphics, this.dandelionRestX - 1, this.dandelionRestY - 1);
            String hint;
            if (CONFIG.babyLocked) {
                hint = "Golden dandelion applied: stays a baby";
            } else if (this.draggingDandelion) {
                hint = overStage ? "Release to lock!" : "Drag onto your pet";
            } else {
                hint = "Drag the dandelion on to keep it a baby";
            }
            this.hint(graphics, hint, this.dandelionRestY + 22, overStage && this.draggingDandelion);
        }
    }

    private void hint(GuiGraphicsExtractor graphics, String text, int y, boolean good) {
        String clipped = this.font.plainSubstrByWidth(text, this.colW);
        graphics.text(this.font, Component.literal(clipped), this.colX, y, good ? 0xFF2E8B2E : C_TEXT_SOFT, false);
    }

    // --- vanilla-style shapes, from plain fills ---

    /** A container panel: black rim, white top-left bevel, dark bottom-right bevel, grey face. */
    private void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y, x + w - 1, y + h, C_BLACK);
        graphics.fill(x, y + 1, x + w, y + h - 1, C_BLACK);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, C_PANEL);
        graphics.fill(x + 1, y + 1, x + w - 3, y + 3, C_LIGHT);
        graphics.fill(x + 1, y + 1, x + 3, y + h - 3, C_LIGHT);
        graphics.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, C_SHADE);
        graphics.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, C_SHADE);
    }

    /** An inventory slot: dark top-left edge, light bottom-right edge. */
    void slot(GuiGraphicsExtractor graphics, int x, int y) {
        this.trough(graphics, x, y, SLOT, SLOT);
    }

    void trough(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, C_SLOT);
        graphics.fill(x, y, x + w - 1, y + 1, C_SLOT_DARK);
        graphics.fill(x, y, x + 1, y + h - 1, C_SLOT_DARK);
        graphics.fill(x + 1, y + h - 1, x + w, y + h, C_LIGHT);
        graphics.fill(x + w - 1, y + 1, x + w, y + h, C_LIGHT);
    }

    /** One cell of a segmented control: raised when selected, a light wash on hover. */
    void segment(GuiGraphicsExtractor graphics, int x, int y, int w, int h, String text,
                         boolean selected, boolean hover, boolean enabled) {
        int color;
        if (selected) {
            graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFDCDCDC);
            graphics.fill(x + 1, y + 1, x + w - 1, y + 2, C_LIGHT);
            graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, C_SHADE);
            color = 0xFF2A2A2A;
        } else {
            if (hover) graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x40FFFFFF);
            color = enabled ? 0xFFF4F4F4 : 0xFF5E5E5E;
        }
        graphics.text(this.font, Component.literal(text), x + (w - this.font.width(text) + 1) / 2,
                y + (h - 8) / 2, color, false);
    }

    void frame(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** First letter upper-cased; addon pets can have an empty display name. */
    static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ clicks

    /** Index (into filtered, or filtered.size() for "any mob") of the slot under the mouse, or -1. */
    private int slotAt(double mx, double my) {
        if (mx < this.gridLeft || my < this.gridTop) return -1;
        int col = (int) ((mx - this.gridLeft) / SLOT);
        int row = (int) ((my - this.gridTop) / SLOT);
        if (col >= this.columns || row >= this.rows) return -1;
        int index = this.page * this.pageSize() + row * this.columns + col;
        return index < this.slotCount() ? index : -1;
    }

    /** The "Any mob..." label drawn beside the any-mob slot, when it fits. */
    private boolean overAnyMobLabel(double mx, double my) {
        int i = this.filtered.size() - this.page * this.pageSize();
        if (i < 0 || i >= this.pageSize()) return false;
        int col = i % this.columns;
        int sx = this.gridLeft + col * SLOT;
        int sy = this.gridTop + (i / this.columns) * SLOT;
        int w = this.font.width("Any mob...") + 6;
        return (this.columns - col - 1) * SLOT >= w && in(mx, my, sx + SLOT, sy, w, SLOT);
    }

    void clickSound() {
        if (this.minecraft == null) return;
        //? if >=26.4 {
        /*this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        *///?} else {
        this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //?}
    }

    /** Clicks on the drawn parts of the window (tabs, chips, slots, arrows). True if used. */
    private boolean onPress(double x, double y, int button) {
        if (this.naming || button != 0) return this.onNamingPress(x, y, button);
        int ay = this.arrowY();
        if (in(x, y, this.previewX + 3, ay, 12, 16)) {
            this.cycleSelected(-1);
            this.clickSound();
            return true;
        }
        if (in(x, y, this.previewX + this.previewW - 15, ay, 12, 16)) {
            this.cycleSelected(1);
            this.clickSound();
            return true;
        }
        for (Tab t : Tab.values()) {
            int sx = this.tabX(t);
            int sw = this.tabW(t);
            if (in(x, y, sx, this.winY + 5, sw, 14)) {
                if (t != this.tab) {
                    this.switchTab(t);
                    this.clickSound();
                }
                return true;
            }
        }
        if (this.tab == Tab.LOCKER) return this.locker.press(x, y);
        if (this.tab != Tab.PETS) return false;

        int chipX = this.colX + this.colW - this.chipsWidth();
        for (Element el : Element.values()) {
            int w = this.font.width(elementLabel(el)) + 8;
            if (in(x, y, chipX, this.contentTop, w, 16)) {
                if (this.elementOpen(el) && el != this.element) {
                    this.element = el;
                    this.page = 0;
                    this.applyFilter();
                    this.clickSound();
                }
                return true;
            }
            chipX += w;
        }
        if (this.pageCount() > 1) {
            if (in(x, y, this.colX, this.footerY + 3, 14, 14) && this.page > 0) {
                this.page--;
                this.clickSound();
                return true;
            }
            int nx = this.colX + 22 + this.font.width((this.page + 1) + "/" + this.pageCount());
            if (in(x, y, nx, this.footerY + 3, 14, 14) && this.page < this.pageCount() - 1) {
                this.page++;
                this.clickSound();
                return true;
            }
        }
        int index = this.slotAt(x, y);
        if (index < 0 && this.overAnyMobLabel(x, y)) index = this.filtered.size();
        if (index < 0) return false;
        this.clickSound();
        if (index == this.filtered.size()) {
            this.openMobPicker();
            return true;
        }
        this.selected = this.filtered.get(index);
        this.applySelected();
        this.updateSummonState();
        return true;
    }

    /** Draws whatever floats above the normal layout: the dragged tag, the settling
     *  dangle animation, and the close fade - always last so nothing else covers them. */
    private void renderOverlays(@NotNull GuiGraphicsExtractor graphics, float partialTick) {
        if (this.naming) {
            graphics.item(stackOf(Items.NAME_TAG), this.tagDrawX(), this.tagDrawY());
            if (CONFIG.isBaby && !CONFIG.babyLocked) {
                graphics.item(stackOf(ClientCompat.GOLDEN_DANDELION),
                        this.dandelionDrawX(), this.dandelionDrawY());
            }
        }

        int cx = this.previewX + this.previewW / 2;
        if (this.lockFlashSeconds >= 0.0F) {
            float alpha = PetMath.clamp(1.0F - this.lockFlashSeconds / 1.5F, 0.0F, 1.0F);
            int color = 0x00FFFF55 | ((int) (alpha * 255.0F) << 24);
            String msg = "Locked in as a baby!";
            graphics.text(this.font, Component.literal(msg), cx - this.font.width(msg) / 2, this.groundY - 12, color);
        }

        if (this.dangleSeconds >= 0.0F && this.dangleName != null) {
            // a light spring-damper swing settling under the pet's head
            float t = this.dangleSeconds;
            float decay = (float) Math.exp(-t * 3.0);
            float swing = (float) Math.sin(t * 14.0) * 6.0F * decay;
            int ty = this.groundY - 12;
            //? if >=1.21.6 {
            graphics.pose().pushMatrix();
            graphics.pose().rotateAbout((float) Math.toRadians(swing), cx, ty);
            //?} else {
            /*graphics.pose().pushPose();
            graphics.pose().translate(cx, ty, 0.0F);
            graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(swing));
            graphics.pose().translate(-cx, -ty, 0.0F);
            *///?}
            String tag = this.dangleName;
            graphics.text(this.font, Component.literal(tag), cx - this.font.width(tag) / 2, ty, 0xFFFFFF55);
            //? if >=1.21.6 {
            graphics.pose().popMatrix();
            //?} else {
            /*graphics.pose().popPose();
            *///?}
        }

        if (this.closeFade >= 0.0F) {
            int alpha = (int) (PetMath.clamp(this.closeFade, 0.0F, 1.0F) * 255.0F) << 24;
            graphics.fill(0, 0, this.width, this.height, alpha);
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.locker.tick();
        if (this.dangleSeconds >= 0.0F) {
            this.dangleSeconds += 1.0F / 20.0F;
            if (this.dangleSeconds > 1.5F) {
                this.dangleSeconds = -1.0F;
                this.dangleName = null;
            }
        }
        if (this.lockFlashSeconds >= 0.0F) {
            this.lockFlashSeconds += 1.0F / 20.0F;
            if (this.lockFlashSeconds > 1.5F) {
                this.lockFlashSeconds = -1.0F;
            }
        }
        if (this.closeFade >= 0.0F) {
            this.closeFade += 1.0F / 8.0F;
            if (this.closeFade >= 1.0F) {
                this.finishClose();
            }
        }
    }

    @Override
    public void onClose() {
        // fade to black first, then actually swap screens - see finishClose()
        if (this.closeFade < 0.0F) {
            this.closeFade = 0.0F;
        }
    }

    /** The screen is going away, whether closed or replaced: let go of what only it needs. */
    @Override
    public void removed() {
        this.locker.close();
        super.removed();
    }

    private void finishClose() {
        this.saveConfig();
        AbstractPet.speedMultiplier = () -> CONFIG.petSpeed;
        if (this.minecraft != null) {
            ClientCompat.setScreen(this.minecraft, this.parent);
        }
    }

    /** Simple labeled value slider mapping 0..1 to [min, max]. */
    private static class PercentSlider extends AbstractSliderButton {
        private final String label;
        private final double min;
        private final double max;
        private final DoubleConsumer setter;

        PercentSlider(int x, int y, int width, int height, String label,
                      double min, double max, double current, DoubleConsumer setter) {
            super(x, y, width, height, Component.empty(), (current - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.setter = setter;
            this.updateMessage();
        }

        private double current() {
            return this.min + this.value * (this.max - this.min);
        }

        @Override
        protected void updateMessage() {
            // volume reads as a percentage, speed as a multiplier
            this.setMessage(Component.literal(this.max <= 1.0
                    ? String.format(Locale.ROOT, "%s: %d%%", this.label, Math.round(this.current() * 100))
                    : String.format(Locale.ROOT, "%s: %.2fx", this.label, this.current())));
        }

        @Override
        protected void applyValue() {
            this.setter.accept(this.current());
        }
    }
}
