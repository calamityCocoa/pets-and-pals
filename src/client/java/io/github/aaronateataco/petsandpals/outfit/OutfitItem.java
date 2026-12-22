package io.github.aaronateataco.petsandpals.outfit;

import java.util.ArrayList;
import java.util.List;

/** Something a pet can wear, and the friendship level that earns it. No Minecraft classes here. */
public enum OutfitItem {
    STRAW_HAT(Slot.HAT, "Straw hat", 1, true),
    FLOWER_CROWN(Slot.HAT, "Flower crown", 2, false),
    WINTER_HAT(Slot.HAT, "Winter hat", 2, true),
    TOP_HAT(Slot.HAT, "Top hat", 3, true),
    WIZARD_HAT(Slot.HAT, "Wizard hat", 4, true),
    CROWN(Slot.HAT, "Crown", 4, false),

    BELL_COLLAR(Slot.NECK, "Bell collar", 0, true),
    BANDANA(Slot.NECK, "Bandana", 1, true),
    SCARF(Slot.NECK, "Scarf", 2, true),
    BOW_TIE(Slot.NECK, "Bow tie", 3, true);

    public enum Slot { HAT, NECK }

    public final Slot slot;
    public final String label;
    public final int minLevel;
    /** Whether the dye changes how it looks. */
    public final boolean dyed;

    OutfitItem(Slot slot, String label, int minLevel, boolean dyed) {
        this.slot = slot;
        this.label = label;
        this.minLevel = minLevel;
        this.dyed = dyed;
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The winter hat is everyone's in December; the rest is earned. */
    public boolean unlocked(int level, boolean december) {
        return level >= this.minLevel || (this == WINTER_HAT && december);
    }

    public static List<OutfitItem> in(Slot slot) {
        List<OutfitItem> items = new ArrayList<>();
        for (OutfitItem item : values()) {
            if (item.slot == slot) items.add(item);
        }
        return items;
    }

    /** The item with this id if it goes in {@code slot}, or null. */
    public static OutfitItem find(Slot slot, String id) {
        for (OutfitItem item : values()) {
            if (item.slot == slot && item.id().equals(id)) return item;
        }
        return null;
    }

    /** What reaching {@code level} adds, as "Straw hat, Bandana", or null for nothing. */
    public static String unlockedAt(int level) {
        StringBuilder out = new StringBuilder();
        for (OutfitItem item : values()) {
            if (item.minLevel != level || level <= 0) continue;
            if (out.length() > 0) out.append(", ");
            out.append(item.label);
        }
        return out.length() == 0 ? null : out.toString();
    }
}
