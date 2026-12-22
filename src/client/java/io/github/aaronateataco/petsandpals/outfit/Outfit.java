package io.github.aaronateataco.petsandpals.outfit;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What one pet wears: a hat, something round the neck, and a dye. Written as
 * {@code straw_hat-bandana-red}, with {@code none} for an empty slot.
 */
public final class Outfit {

    public static final List<String> DYES = Collections.unmodifiableList(Arrays.asList(
            "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue",
            "purple", "magenta", "pink", "white", "light_gray", "gray", "black", "brown"));
    public static final Outfit NONE = new Outfit(null, null, "red");

    public final OutfitItem hat;
    public final OutfitItem neck;
    public final String dye;

    public Outfit(OutfitItem hat, OutfitItem neck, String dye) {
        this.hat = hat;
        this.neck = neck;
        this.dye = DYES.contains(dye) ? dye : "red";
    }

    public boolean isEmpty() {
        return this.hat == null && this.neck == null;
    }

    public OutfitItem in(OutfitItem.Slot slot) {
        return slot == OutfitItem.Slot.HAT ? this.hat : this.neck;
    }

    public Outfit with(OutfitItem.Slot slot, OutfitItem item) {
        return slot == OutfitItem.Slot.HAT ? new Outfit(item, this.neck, this.dye) : new Outfit(this.hat, item, this.dye);
    }

    public Outfit withDye(String dye) {
        return new Outfit(this.hat, this.neck, dye);
    }

    /** Reads {@code hat-neck-dye}; anything unknown (a newer version's item, a typo) is left off. */
    public static Outfit parse(String text) {
        if (text == null) return NONE;
        String[] parts = text.split("-");
        if (parts.length != 3) return NONE;
        return new Outfit(OutfitItem.find(OutfitItem.Slot.HAT, parts[0]),
                OutfitItem.find(OutfitItem.Slot.NECK, parts[1]), parts[2]);
    }

    @Override
    public String toString() {
        return (this.hat == null ? "none" : this.hat.id()) + "-" + (this.neck == null ? "none" : this.neck.id()) + "-" + this.dye;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Outfit && this.toString().equals(other.toString());
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.hat, this.neck, this.dye);
    }

    /** Every pet's outfit, stored as {@code wolf=straw_hat-bandana-red;cat=...}. */
    public static Map<String, Outfit> parseAll(String raw) {
        Map<String, Outfit> all = new LinkedHashMap<>();
        if (raw == null) return all;
        for (String part : raw.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) all.put(part.substring(0, eq).trim(), parse(part.substring(eq + 1).trim()));
        }
        return all;
    }

    public static String writeAll(Map<String, Outfit> all) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Outfit> e : all.entrySet()) {
            if (out.length() > 0) out.append(';');
            out.append(e.getKey()).append('=').append(e.getValue());
        }
        return out.toString();
    }
}
