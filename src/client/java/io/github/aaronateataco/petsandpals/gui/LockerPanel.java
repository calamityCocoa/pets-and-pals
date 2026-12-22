package io.github.aaronateataco.petsandpals.gui;

import io.github.aaronateataco.petsandpals.Friendship;
import io.github.aaronateataco.petsandpals.PetMath;
import io.github.aaronateataco.petsandpals.api.PetSpecies;
import io.github.aaronateataco.petsandpals.api.PetsAndPalsApi;
import io.github.aaronateataco.petsandpals.locker.Locker;
import io.github.aaronateataco.petsandpals.locker.PetLook;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.OutfitItem;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * The Menagerie's Locker tab. On top, the wardrobe: a slot for every hat and neck thing and a
 * strip of dyes; pointing at one tries it on the pet on the stage, clicking puts it on. Below,
 * the saved looks as cards with the pet standing in each; pointing at one shows it on the
 * stage, clicking wears it. Drawn with the Menagerie's own slots, troughs and stage.
 */
final class LockerPanel {

    private static final int SLOT = MenagerieScreen.SLOT;
    private static final int CARD_ICON = 11;

    private enum CardPart { BODY, STAR, RENAME, DELETE }

    private final MenagerieScreen screen;
    /** Null first ("nothing"), then every item for the slot. */
    private final List<OutfitItem> hats = choices(OutfitItem.Slot.HAT);
    private final List<OutfitItem> necks = choices(OutfitItem.Slot.NECK);

    private int x, w, top, bottom;
    private int neckX, neckY;
    private int dyeY, dyeW;
    private int looksY, cardsY, columns, rows, cardW, cardH;
    private int page;

    private List<PetLook> looks = new ArrayList<>();
    /** The look being renamed, or -1. */
    private int renaming = -1;
    /** The look deleted last, for Undo. */
    private PetLook deleted;
    private int deletedFrom;
    /** Pets that only exist to be drawn, by {@link PetLook#appearance}. */
    private final Map<String, AbstractPet> dolls = new HashMap<>();

    LockerPanel(MenagerieScreen screen) {
        this.screen = screen;
    }

    private static List<OutfitItem> choices(OutfitItem.Slot slot) {
        List<OutfitItem> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(OutfitItem.in(slot));
        return choices;
    }

    void layout(int x, int w, int top, int bottom) {
        this.x = x;
        this.w = w;
        this.top = top;
        this.bottom = bottom;
        int hatsW = this.hats.size() * SLOT;
        boolean oneRow = w >= hatsW + 8 + this.necks.size() * SLOT;
        // neckwear goes beside the hats, or under them in a small window
        this.neckX = oneRow ? x + hatsW + 8 : x;
        this.neckY = oneRow ? top + 10 : top + 10 + SLOT + 2;
        this.dyeY = this.neckY + SLOT + 4;
        this.dyeW = w / Outfit.DYES.size();
        this.looksY = this.dyeY + 17;
        this.cardsY = this.looksY + 11;
        this.columns = Math.max(2, w / 56);
        this.cardW = w / this.columns;
        int room = bottom - 2 - this.cardsY;
        this.rows = Math.max(1, room / 52);
        this.cardH = PetMath.clamp(room / this.rows, 40, 74);
        this.reload();
    }

    void reload() {
        this.looks = Locker.looks();
        this.page = PetMath.clamp(this.page, 0, this.pageCount() - 1);
    }

    /** Lets go of the preview pets; they hold on to the world otherwise. */
    void close() {
        this.stopRenaming();
        Wardrobe.tryOn(null);
        for (AbstractPet doll : this.dolls.values()) {
            Wardrobe.forget(doll);
            doll.discard();
        }
        this.dolls.clear();
    }

    // ------------------------------------------------------------------ what's under the mouse

    /** 0 is the first hat slot; neckwear follows the hats. -1 for none. */
    private int pieceAt(double mx, double my) {
        for (int i = 0; i < this.hats.size() + this.necks.size(); i++) {
            if (MenagerieScreen.in(mx, my, this.pieceX(i), this.pieceY(i), SLOT, SLOT)) return i;
        }
        return -1;
    }

    private int pieceX(int i) {
        return i < this.hats.size() ? this.x + i * SLOT : this.neckX + (i - this.hats.size()) * SLOT;
    }

    private int pieceY(int i) {
        return i < this.hats.size() ? this.top + 10 : this.neckY;
    }

    private OutfitItem piece(int i) {
        return i < this.hats.size() ? this.hats.get(i) : this.necks.get(i - this.hats.size());
    }

    private OutfitItem.Slot slotOf(int i) {
        return i < this.hats.size() ? OutfitItem.Slot.HAT : OutfitItem.Slot.NECK;
    }

    private int dyeAt(double mx, double my) {
        if (!MenagerieScreen.in(mx, my, this.x, this.dyeY, this.dyeW * Outfit.DYES.size(), 12)) return -1;
        return (int) ((mx - this.x) / this.dyeW);
    }

    /** Card 0 is "Save this look"; look n is card n + 1. */
    private int cardAt(double mx, double my) {
        for (int i = 0; i < this.pageSize(); i++) {
            int card = this.page * this.pageSize() + i;
            if (card > this.looks.size()) return -1;
            if (MenagerieScreen.in(mx, my, this.cardX(i), this.cardY(i), this.cardW - 2, this.cardH - 2)) return card;
        }
        return -1;
    }

    private int cardX(int onPage) {
        return this.x + (onPage % this.columns) * this.cardW;
    }

    private int cardY(int onPage) {
        return this.cardsY + (onPage / this.columns) * this.cardH;
    }

    private CardPart partAt(int card, double mx, double my) {
        int onPage = card - this.page * this.pageSize();
        int cx = this.cardX(onPage);
        int cy = this.cardY(onPage) + 1;
        int right = cx + this.cardW - 3;
        if (MenagerieScreen.in(mx, my, cx + 1, cy, CARD_ICON, CARD_ICON)) return CardPart.STAR;
        if (MenagerieScreen.in(mx, my, right - CARD_ICON, cy, CARD_ICON, CARD_ICON)) return CardPart.DELETE;
        if (MenagerieScreen.in(mx, my, right - 2 * CARD_ICON, cy, CARD_ICON, CARD_ICON)) return CardPart.RENAME;
        return CardPart.BODY;
    }

    private int pageSize() {
        return this.columns * this.rows;
    }

    private int pageCount() {
        return this.looks.size() / Math.max(1, this.pageSize()) + 1;
    }

    /** Whether the pet out can wear things, and is the one on the stage. */
    private boolean canDress() {
        return this.screen.petOnStageIsOut() && HeadFit.of(CONFIG.activePet) != null;
    }

    /** What the pet on the stage tries on for the mouse position; null for its own outfit. */
    Outfit tryingOn(double mx, double my) {
        if (!this.canDress()) return null;
        Outfit worn = Wardrobe.get(CONFIG.activePet);
        int piece = this.pieceAt(mx, my);
        if (piece >= 0) return worn.with(this.slotOf(piece), this.piece(piece));
        int dye = this.dyeAt(mx, my);
        return dye >= 0 ? worn.withDye(Outfit.DYES.get(dye)) : null;
    }

    /** The saved look under the mouse, for the stage to show. */
    PetLook lookAt(double mx, double my) {
        int card = this.cardAt(mx, my);
        return card > 0 ? this.looks.get(card - 1) : null;
    }

    // ------------------------------------------------------------------ drawing

    void draw(GuiGraphicsExtractor graphics, int mx, int my) {
        String info = this.drawWardrobe(graphics, mx, my);
        String cardInfo = this.drawLooks(graphics, mx, my);
        if (this.renaming >= 0) return; // the name box sits in the footer
        if (cardInfo != null) info = cardInfo;
        if (info == null && this.deleted != null) {
            info = "Deleted " + this.deleted.name + ". Click to undo";
            boolean hover = this.overUndo(mx, my);
            this.screen.footerText(graphics, info, hover ? 0xFF2E6B1E : 0xFF8B2E2E, this.x);
            return;
        }
        if (info == null) {
            info = this.looks.isEmpty() ? "Dress up your pet, then save the look"
                    : this.looks.size() + (this.looks.size() == 1 ? " look saved" : " looks saved");
        }
        this.screen.footerText(graphics, info, MenagerieScreen.C_TEXT, this.x);
    }

    private boolean overUndo(double mx, double my) {
        return this.deleted != null && this.renaming < 0
                && MenagerieScreen.in(mx, my, this.x, this.bottom, this.w - 64, 20);
    }

    private String drawWardrobe(GuiGraphicsExtractor graphics, int mx, int my) {
        boolean dress = this.canDress();
        Outfit worn = Wardrobe.get(CONFIG.activePet);
        String info = null;
        this.screen.label(graphics, this.neckY == this.top + 10 ? "Hats" : "Hats and neckwear", this.top);
        if (this.neckY == this.top + 10) {
            graphics.text(this.screen.textFont(), Component.literal("Neckwear"), this.neckX, this.top, MenagerieScreen.C_TEXT, false);
        }
        int hovered = this.pieceAt(mx, my);
        for (int i = 0; i < this.hats.size() + this.necks.size(); i++) {
            OutfitItem item = this.piece(i);
            int sx = this.pieceX(i);
            int sy = this.pieceY(i);
            this.screen.slot(graphics, sx, sy);
            OutfitIcons.draw(graphics, item, sx + 2, sy + 3, worn.dye);
            boolean open = dress && (item == null || Wardrobe.unlocked(CONFIG.activePet, item));
            if (!open) graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xB0303030);
            if (dress && worn.in(this.slotOf(i)) == item) this.screen.frame(graphics, sx, sy, SLOT, SLOT, 0xFFFFE066);
            if (i == hovered) {
                graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0x50FFFFFF);
                String name = item != null ? item.label : this.slotOf(i) == OutfitItem.Slot.HAT ? "No hat" : "No neckwear";
                info = open || !dress ? name : name + ": earned as " + Friendship.levelName(item.minLevel);
            }
        }

        // dyes: one strip, the one in use framed
        int stripW = this.dyeW * Outfit.DYES.size();
        this.screen.trough(graphics, this.x, this.dyeY, stripW, 12);
        int hoveredDye = this.dyeAt(mx, my);
        for (int i = 0; i < Outfit.DYES.size(); i++) {
            String dye = Outfit.DYES.get(i);
            int dx = this.x + i * this.dyeW;
            graphics.fill(dx + 1, this.dyeY + 1, dx + this.dyeW - 1, this.dyeY + 11, OutfitIcons.dyeColor(dye));
            if (!dress) graphics.fill(dx + 1, this.dyeY + 1, dx + this.dyeW - 1, this.dyeY + 11, 0xB0303030);
            if (dress && dye.equals(worn.dye)) this.screen.frame(graphics, dx, this.dyeY, this.dyeW, 12, 0xFFFFE066);
            else if (i == hoveredDye) this.screen.frame(graphics, dx, this.dyeY, this.dyeW, 12, 0xFFFFFFFF);
            if (i == hoveredDye) info = MenagerieScreen.capitalize(dye.replace('_', ' ')) + " dye";
        }
        if (info != null && !dress) {
            info = this.screen.petOnStageIsOut() ? "Outfits don't fit this pet yet" : "Summon this pet to dress it up";
        }
        return info;
    }

    private String drawLooks(GuiGraphicsExtractor graphics, int mx, int my) {
        this.screen.label(graphics, "Saved looks", this.looksY);
        if (this.pageCount() > 1) {
            int right = this.x + this.w;
            String pages = (this.page + 1) + "/" + this.pageCount();
            int pagesW = this.screen.textFont().width(pages);
            this.arrow(graphics, right - 11, ">", this.page < this.pageCount() - 1, mx, my);
            graphics.text(this.screen.textFont(), Component.literal(pages), right - 15 - pagesW, this.looksY, MenagerieScreen.C_TEXT, false);
            this.arrow(graphics, right - 30 - pagesW, "<", this.page > 0, mx, my);
        }
        String info = null;
        int worn = Locker.wornIndex(this.looks);
        int hovered = this.cardAt(mx, my);
        for (int i = 0; i < this.pageSize(); i++) {
            int card = this.page * this.pageSize() + i;
            if (card > this.looks.size()) break;
            int cx = this.cardX(i);
            int cy = this.cardY(i);
            boolean hover = card == hovered;
            if (card == 0) {
                boolean open = worn < 0 && this.looks.size() < Locker.MAX_LOOKS;
                this.drawSaveCard(graphics, cx, cy, open, hover);
                if (hover) info = open ? "Save how your pet looks now" : worn >= 0 ? "This look is already saved" : "The locker is full";
                continue;
            }
            PetLook look = this.looks.get(card - 1);
            this.drawCard(graphics, look, cx, cy, card - 1 == worn, hover, mx, my);
            if (hover) info = this.cardInfo(look, this.partAt(card, mx, my), card - 1 == worn);
        }
        return info;
    }

    private String cardInfo(PetLook look, CardPart part, boolean worn) {
        switch (part) {
            case STAR: return look.favourite ? "Remove from favourites" : "Favourite: the Next Look key uses these";
            case RENAME: return "Rename " + look.name;
            case DELETE: return "Delete " + look.name;
            default:
                if (!Locker.available(look)) return "This pet's mod or pack isn't here";
                return worn ? "Wearing " + look.name : "Wear " + look.name;
        }
    }

    private void arrow(GuiGraphicsExtractor graphics, int ax, String glyph, boolean enabled, int mx, int my) {
        boolean hover = enabled && MenagerieScreen.in(mx, my, ax, this.looksY - 2, 11, 11);
        this.screen.trough(graphics, ax, this.looksY - 2, 11, 11);
        this.screen.segment(graphics, ax, this.looksY - 2, 11, 11, glyph, false, hover, enabled);
    }

    private void drawSaveCard(GuiGraphicsExtractor graphics, int cx, int cy, boolean open, boolean hover) {
        int cw = this.cardW - 2;
        int ch = this.cardH - 2;
        this.screen.trough(graphics, cx, cy, cw, ch);
        graphics.fill(cx + 1, cy + 1, cx + cw - 1, cy + ch - 1, open ? hover ? 0xFF5FA843 : 0xFF4E8F34 : 0xFF7A7A7A);
        int midX = cx + cw / 2;
        int midY = cy + (ch - 11) / 2;
        int plus = open ? 0xFFFFFFFF : 0xFFB4B4B4;
        graphics.fill(midX - 1, midY - 6, midX + 1, midY + 6, plus);
        graphics.fill(midX - 6, midY - 1, midX + 6, midY + 1, plus);
        this.cardName(graphics, "Save look", cx, cy, plus);
    }

    private void drawCard(GuiGraphicsExtractor graphics, PetLook look, int cx, int cy, boolean worn, boolean hover, int mx, int my) {
        int cw = this.cardW - 2;
        int ch = this.cardH - 2;
        int ground = cy + ch - 15;
        // a small copy of the stage: sky, grass, and the name on a dark strip
        this.screen.trough(graphics, cx, cy, cw, ch);
        int half = cy + (ground - cy) / 2;
        graphics.fill(cx + 1, cy + 1, cx + cw - 1, half, hover ? 0xFF8DB8EC : 0xFF7DA9DF);
        graphics.fill(cx + 1, half, cx + cw - 1, ground, hover ? 0xFFC9E0F6 : 0xFFB3D0EF);
        graphics.fill(cx + 1, ground, cx + cw - 1, ground + 3, 0xFF6AAE3E);
        graphics.fill(cx + 1, ground + 3, cx + cw - 1, cy + ch - 1, 0xFF3B3B3B);
        if (!this.drawLook(graphics, look, cx + 2, cy + 4, cx + cw - 2, ground + 1, 34.0F, mx, my)) {
            this.screen.speciesIcon(graphics, look.species, cx + cw / 2 - 8, ground - 18);
        }
        if (!Locker.available(look)) graphics.fill(cx + 1, cy + 1, cx + cw - 1, ground + 3, 0xB0303030);
        if (worn) {
            this.screen.frame(graphics, cx, cy, cw, ch, 0xFF1D4F12);
            this.screen.frame(graphics, cx + 1, cy + 1, cw - 2, ch - 2, 0xFF7CFC5A);
        } else if (hover) {
            this.screen.frame(graphics, cx, cy, cw, ch, 0xFFFFFFFF);
        }
        this.cardName(graphics, look.name, cx, cy, worn ? 0xFFB6FF8F : 0xFFFFFFFF);

        CardPart part = hover ? this.partAt(this.looks.indexOf(look) + 1, mx, my) : null;
        int right = cx + cw - 1;
        if (hover || look.favourite) this.cardIcon(graphics, cx + 1, cy + 1, "\u2605", look.favourite ? 0xFFFFD94A : 0xFFB8B8B8, part == CardPart.STAR);
        if (hover) {
            this.cardIcon(graphics, right - 2 * CARD_ICON, cy + 1, "\u270e", 0xFFFFFFFF, part == CardPart.RENAME);
            this.cardIcon(graphics, right - CARD_ICON, cy + 1, "x", 0xFFFF9A8A, part == CardPart.DELETE);
        }
    }

    private void cardIcon(GuiGraphicsExtractor graphics, int ix, int iy, String glyph, int color, boolean hover) {
        graphics.fill(ix, iy, ix + CARD_ICON, iy + CARD_ICON, hover ? 0xE0000000 : 0x80000000);
        graphics.text(this.screen.textFont(), Component.literal(glyph), ix + (CARD_ICON - this.screen.textFont().width(glyph) + 1) / 2, iy + 2, color, false);
    }

    private void cardName(GuiGraphicsExtractor graphics, String name, int cx, int cy, int color) {
        String text = this.screen.textFont().plainSubstrByWidth(name, this.cardW - 8);
        graphics.text(this.screen.textFont(), Component.literal(text), cx + (this.cardW - 2 - this.screen.textFont().width(text)) / 2,
                cy + this.cardH - 12, color, false);
    }

    /**
     * Draws a look's pet standing on {@code groundY}. False when there's no pet to draw: no world
     * is loaded, or its mod is gone.
     */
    boolean drawLook(GuiGraphicsExtractor graphics, PetLook look, int left, int top, int right, int groundY,
                     float maxScale, int mx, int my) {
        AbstractPet doll = this.doll(look);
        if (doll == null) return false;
        LivingEntity body = this.screen.stageEntity(doll);
        float hang = body == doll ? doll.modelHangBelow() : 0.0F;
        float height = Math.max(0.3F, body.getBbHeight() + hang);
        float width = Math.max(0.3F, body.getBbWidth());
        // hats need some room above the head
        float tall = look.outfit.hat == null ? height : height * 1.35F;
        int scale = (int) PetMath.clamp(Math.min((groundY - top) / tall, (right - left) / (width * 1.6F)), 4.0F, maxScale);
        // older versions read the skin and age from the config while drawing; newer ones do too
        // while reading the pet, and PetShare covers the drawing that follows later
        boolean baby = CONFIG.isBaby;
        String skin = Locker.skin(look.species);
        CONFIG.isBaby = look.isBaby();
        Locker.setSkin(look.species, look.skin);
        try {
            this.screen.drawOnGround(graphics, left, top, right, groundY - Math.round(hang * scale), scale, height - hang, mx, my, body);
        } finally {
            CONFIG.isBaby = baby;
            Locker.setSkin(look.species, skin);
        }
        return true;
    }

    private AbstractPet doll(PetLook look) {
        AbstractPet doll = this.dolls.get(look.appearance());
        if (doll != null) return doll;
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !Locker.available(look)) return null;
        try {
            PetSpecies addon = PetsAndPalsApi.getSpecies(look.species);
            if (addon != null) {
                doll = addon.create(level);
            } else {
                AbstractPet model = MenagerieScreen.previewPet(look.species);
                if (model == null) return null;
                net.minecraft.world.entity.Entity created = model.getType().create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
                doll = created instanceof AbstractPet ? (AbstractPet) created : null;
            }
        } catch (RuntimeException | LinkageError e) {
            io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER.warn("[Pets&Pals] No locker preview for {}", look.species, e);
        }
        if (doll == null) return null;
        Wardrobe.markFriend(doll, look.outfit);
        //? if >=1.21.2 {
        io.github.aaronateataco.petsandpals.share.PetShare.markPreview(doll, look.species, look.skin, look.isBaby());
        //?}
        this.dolls.put(look.appearance(), doll);
        return doll;
    }

    /** Keeps the little pets breathing. */
    void tick() {
        for (AbstractPet doll : this.dolls.values()) doll.tickCount++;
    }

    // ------------------------------------------------------------------ clicks

    /** True if the click was used. */
    boolean press(double mx, double my) {
        if (this.renaming >= 0) {
            if (this.screen.overRenameBox(mx, my)) return false;
            this.stopRenaming();
        }
        int piece = this.pieceAt(mx, my);
        if (piece >= 0) {
            OutfitItem item = this.piece(piece);
            if (this.canDress() && (item == null || Wardrobe.unlocked(CONFIG.activePet, item))) {
                Wardrobe.set(CONFIG.activePet, Wardrobe.get(CONFIG.activePet).with(this.slotOf(piece), item));
                this.screen.clickSound();
            }
            return true;
        }
        int dye = this.dyeAt(mx, my);
        if (dye >= 0) {
            if (this.canDress()) {
                Wardrobe.set(CONFIG.activePet, Wardrobe.get(CONFIG.activePet).withDye(Outfit.DYES.get(dye)));
                this.screen.clickSound();
            }
            return true;
        }
        if (this.pageCount() > 1 && this.pressArrows(mx, my)) return true;
        int card = this.cardAt(mx, my);
        if (card >= 0) {
            this.screen.clickSound();
            if (card == 0) this.save();
            else this.pressCard(card - 1, this.partAt(card, mx, my));
            return true;
        }
        if (this.overUndo(mx, my)) {
            Locker.insert(this.deletedFrom, this.deleted);
            this.deleted = null;
            this.reload();
            this.screen.clickSound();
            return true;
        }
        return false;
    }

    private boolean pressArrows(double mx, double my) {
        int right = this.x + this.w;
        int pagesW = this.screen.textFont().width((this.page + 1) + "/" + this.pageCount());
        int step = MenagerieScreen.in(mx, my, right - 11, this.looksY - 2, 11, 11) ? 1
                : MenagerieScreen.in(mx, my, right - 30 - pagesW, this.looksY - 2, 11, 11) ? -1 : 0;
        if (step == 0) return false;
        int next = PetMath.clamp(this.page + step, 0, this.pageCount() - 1);
        if (next != this.page) {
            this.page = next;
            this.screen.clickSound();
        }
        return true;
    }

    private void save() {
        int index = Locker.saveCurrent();
        if (index < 0) return;
        this.deleted = null;
        this.reload();
        this.page = (index + 1) / this.pageSize();
        // straight on to naming it; clicking anywhere else keeps "Fox 2"
        this.startRenaming(index);
    }

    private void pressCard(int index, CardPart part) {
        PetLook look = this.looks.get(index);
        switch (part) {
            case STAR:
                Locker.replace(index, look.withFavourite(!look.favourite));
                break;
            case RENAME:
                this.startRenaming(index);
                return;
            case DELETE:
                this.deleted = Locker.remove(index);
                this.deletedFrom = index;
                break;
            default:
                if (Locker.wear(look)) this.screen.onLookWorn();
                break;
        }
        this.reload();
    }

    private void startRenaming(int index) {
        this.renaming = index;
        this.screen.showRenameBox(this.looks.get(index).name);
    }

    /** Keeps what was typed (an empty box keeps the old name) and puts the box away. */
    void stopRenaming() {
        if (this.renaming < 0) return;
        String typed = this.screen.renameText().trim();
        if (!typed.isEmpty() && this.renaming < this.looks.size()) {
            Locker.replace(this.renaming, this.looks.get(this.renaming).withName(typed));
        }
        this.renaming = -1;
        this.reload();
        this.screen.hideRenameBox();
    }

    boolean isRenaming() {
        return this.renaming >= 0;
    }

    /** For the in-game tests: the middle of "save", "look <n>" (from 0, on this page), "piece <n>" or "dye <n>". */
    int[] spot(String what) {
        String[] parts = what.split(" ");
        int n = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        switch (parts[0]) {
            case "piece": return new int[]{this.pieceX(n) + SLOT / 2, this.pieceY(n) + SLOT / 2};
            case "dye": return new int[]{this.x + n * this.dyeW + this.dyeW / 2, this.dyeY + 6};
            case "look": return new int[]{this.cardX(n + 1) + this.cardW / 2, this.cardY(n + 1) + this.cardH / 2};
            default: return new int[]{this.cardX(0) + this.cardW / 2, this.cardY(0) + this.cardH / 2};
        }
    }
}
