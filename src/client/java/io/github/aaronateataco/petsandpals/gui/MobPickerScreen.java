package io.github.aaronateataco.petsandpals.gui;

import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetMath;
import io.github.aaronateataco.petsandpals.api.EntityPets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Menagerie's "Any mob..." page: pick any mob in the game, from any mod, to be your
 * pet. The button-press version of {@code /petentity}, for players who'd rather not type
 * commands. Picking one switches to it and returns to the Menagerie, where it now lives.
 */
public class MobPickerScreen extends Screen {

    private static final int CELL_WIDTH = 120;
    private static final int CELL_HEIGHT = 20;
    private static final int GAP = 4;

    private final Screen menagerieParent;
    private final List<String> allIds = EntityPets.candidateIds();
    private List<String> filtered = this.allIds;
    private final List<Button> cells = new ArrayList<>();
    private EditBox searchBox;
    private Button prevButton;
    private Button nextButton;
    private String query = "";
    private int page = 0;
    private int columns = 3;
    private int rows = 6;
    private int gridLeft;
    private int gridTop = 56;

    /** @param menagerieParent the screen the Menagerie itself returns to */
    public MobPickerScreen(Screen menagerieParent) {
        super(Component.literal("Any mob as a pet"));
        this.menagerieParent = menagerieParent;
    }

    private static String displayName(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(id))
                .map(type -> type.getDescription().getString())
                .orElse(id);
    }

    @Override
    protected void init() {
        int searchWidth = Math.min(240, this.width - 40);
        this.searchBox = new EditBox(this.font, (this.width - searchWidth) / 2, 28, searchWidth, 18,
                Component.literal("Search"));
        this.searchBox.setValue(this.query);
        this.searchBox.setResponder(text -> {
            this.query = text;
            this.page = 0;
            this.applyFilter();
            this.rebuildGrid();
        });
        this.addRenderableWidget(this.searchBox);
        this.setInitialFocus(this.searchBox);

        this.columns = Math.max(1, (this.width - 24) / (CELL_WIDTH + GAP));
        this.rows = Math.max(1, (this.height - this.gridTop - 40) / (CELL_HEIGHT + GAP));
        this.gridLeft = (this.width - (this.columns * (CELL_WIDTH + GAP) - GAP)) / 2;

        int bottom = this.height - 28;
        this.prevButton = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            this.page--;
            this.rebuildGrid();
        }).bounds(12, bottom, 20, 20).build());
        this.nextButton = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            this.page++;
            this.rebuildGrid();
        }).bounds(36, bottom, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> this.onClose())
                .bounds(this.width - 112, bottom, 100, 20).build());

        this.applyFilter();
        this.rebuildGrid();
    }

    private void applyFilter() {
        String q = this.query.trim().toLowerCase(Locale.ROOT);
        this.filtered = q.isEmpty() ? this.allIds : this.allIds.stream()
                .filter(id -> id.contains(q) || displayName(id).toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    private void rebuildGrid() {
        this.cells.forEach(this::removeWidget);
        this.cells.clear();
        int pageSize = this.columns * this.rows;
        int maxPage = Math.max(0, (this.filtered.size() - 1) / pageSize);
        this.page = PetMath.clamp(this.page, 0, maxPage);
        int start = this.page * pageSize;
        for (int i = 0; i < pageSize && start + i < this.filtered.size(); i++) {
            String id = this.filtered.get(start + i);
            int x = this.gridLeft + (i % this.columns) * (CELL_WIDTH + GAP);
            int y = this.gridTop + (i / this.columns) * (CELL_HEIGHT + GAP);
            Button cell = Button.builder(Component.literal(displayName(id)), b -> this.pick(id))
                    .bounds(x, y, CELL_WIDTH, CELL_HEIGHT).build();
            // the id says which mod it's from, and is what /petentity takes
            cell.setTooltip(Tooltip.create(Component.literal(id)));
            this.cells.add(this.addRenderableWidget(cell));
        }
        this.prevButton.active = this.page > 0;
        this.nextButton.active = this.page < maxPage;
    }

    private void pick(String id) {
        EntityPets.adopt(id);
        this.onClose();
    }

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    *///?} else if >=26.1 {
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    //?} else if >=1.20 {
    /*public void render(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    /*public void render(com.mojang.blaze3d.vertex.@NotNull PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        // before 1.20 a screen draws its own background (dirt, or the dimmed world)
        this.renderBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, partialTick);
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(poseStack);
    *///?}
        graphics.text(this.font, this.title, this.width / 2 - this.font.width(this.title) / 2, 10, 0xFFFFFFFF);
        String hint = this.filtered.size() + " mobs  ·  it walks beside you, drawn with its own mod's model";
        graphics.text(this.font, Component.literal(hint), 62, this.height - 22, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            // a fresh Menagerie, so a newly picked mob is in its catalog
            ClientCompat.setScreen(this.minecraft, new MenagerieScreen(this.menagerieParent));
        }
    }
}
