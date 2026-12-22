package io.github.aaronateataco.petsandpals.locker;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetIds;
import io.github.aaronateataco.petsandpals.PetsConfig;
import io.github.aaronateataco.petsandpals.api.PetSpecies;
import io.github.aaronateataco.petsandpals.api.PetsAndPalsApi;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/** The pet locker: saved looks, and putting one on. The Menagerie's Locker tab draws it. */
public final class Locker {

    /** Plenty for anyone, and keeps a hand-edited config from filling the menu forever. */
    public static final int MAX_LOOKS = 100;

    private Locker() {
    }

    /** Every saved look, oldest first. Change it with the methods below. */
    public static List<PetLook> looks() {
        List<PetLook> looks = new ArrayList<>();
        if (CONFIG == null || CONFIG.looks == null) return looks;
        for (String saved : CONFIG.looks) {
            PetLook look = PetLook.parse(saved);
            if (look != null && looks.size() < MAX_LOOKS) looks.add(look);
        }
        return looks;
    }

    private static void store(List<PetLook> looks) {
        List<String> saved = new ArrayList<>();
        for (PetLook look : looks) saved.add(look.toString());
        CONFIG.looks = saved;
        AutoConfig.getConfigHolder(PetsConfig.class).save();
    }

    /** The pet exactly as it looks right now. */
    public static PetLook current() {
        PetLook.Age age = !CONFIG.isBaby ? PetLook.Age.ADULT : CONFIG.babyLocked ? PetLook.Age.FOREVER : PetLook.Age.BABY;
        return new PetLook(CONFIG.activePet, skin(CONFIG.activePet), age, Wardrobe.get(CONFIG.activePet),
                CONFIG.raftWood, CONFIG.cushionColor, false, "");
    }

    /** Where the current look is saved, or -1. */
    public static int wornIndex(List<PetLook> looks) {
        PetLook now = current();
        for (int i = 0; i < looks.size(); i++) {
            if (looks.get(i).sameAs(now)) return i;
        }
        return -1;
    }

    /** Saves the current look under a free name like "Fox 2"; returns its index, or -1 when full or already saved. */
    public static int saveCurrent() {
        List<PetLook> looks = looks();
        if (looks.size() >= MAX_LOOKS || wornIndex(looks) >= 0) return -1;
        looks.add(current().withName(freeName(speciesName(CONFIG.activePet), looks)));
        store(looks);
        return looks.size() - 1;
    }

    static String freeName(String base, List<PetLook> looks) {
        for (int n = 1; ; n++) {
            String name = n == 1 ? base : base + " " + n;
            boolean taken = false;
            for (PetLook look : looks) taken |= look.name.equalsIgnoreCase(name);
            if (!taken || n > MAX_LOOKS) return name;
        }
    }

    public static void replace(int index, PetLook look) {
        List<PetLook> looks = looks();
        if (index < 0 || index >= looks.size()) return;
        looks.set(index, look);
        store(looks);
    }

    /** Takes a look out and returns it, so it can be put back with {@link #insert}. */
    public static PetLook remove(int index) {
        List<PetLook> looks = looks();
        if (index < 0 || index >= looks.size()) return null;
        PetLook gone = looks.remove(index);
        store(looks);
        return gone;
    }

    public static void insert(int index, PetLook look) {
        List<PetLook> looks = looks();
        looks.add(Math.max(0, Math.min(index, looks.size())), look);
        store(looks);
    }

    /** False when this game doesn't have the look's pet (its mod or pet pack is gone). */
    public static boolean available(PetLook look) {
        return PetIds.isBuiltIn(look.species) || PetsAndPalsApi.getSpecies(look.species) != null;
    }

    /** Puts a look on, switching pets if it belongs to another one. */
    public static boolean wear(PetLook look) {
        if (!available(look)) return false;
        boolean swap = !look.species.equals(CONFIG.activePet);
        CONFIG.activePet = look.species;
        setSkin(look.species, look.skin);
        // a plain baby look over a golden dandelion baby lets it grow up again
        if (look.isBaby() != CONFIG.isBaby || look.age == PetLook.Age.BABY && CONFIG.babyLocked) Central.setPetBaby(look.isBaby());
        if (look.age == PetLook.Age.FOREVER) Central.applyGoldenDandelion();
        CONFIG.raftWood = look.raftWood;
        CONFIG.cushionColor = look.cushion;
        Wardrobe.set(look.species, look.outfit); // saves the config too
        Minecraft client = Minecraft.getInstance();
        if (swap) {
            Central.updateSuggestions(client);
            if (client.level != null && Boolean.TRUE.equals(CONFIG.petOn)) {
                Central.despawnPet();
                Central.summonPet();
            }
        }
        return true;
    }

    /** The look after the one that's on: goes round the favourites, or everything when there are none. */
    public static PetLook next() {
        List<PetLook> choices = new ArrayList<>();
        List<PetLook> looks = looks();
        for (PetLook look : looks) {
            if (look.favourite && available(look)) choices.add(look);
        }
        if (choices.isEmpty()) {
            for (PetLook look : looks) {
                if (available(look)) choices.add(look);
            }
        }
        return choices.isEmpty() ? null : choices.get((wornIndex(choices) + 1) % choices.size());
    }

    /** Wears the {@link #next} look and says what happened, for the Next Look key and the pet menu. */
    public static String wearNext() {
        PetLook look = next();
        if (look == null) return "No saved looks yet. Save one in the Menagerie's Locker tab";
        wear(look);
        return "Look: \u00a7a" + look.name;
    }

    /** "Copper golem", or an addon pet's own name. */
    public static String speciesName(String species) {
        PetSpecies addon = PetsAndPalsApi.getSpecies(species);
        String name = addon != null ? addon.displayName().getString() : species.replace('_', ' ');
        return name.isEmpty() ? "Pet" : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // --- skins, wherever the config keeps them ---

    public static String skin(String species) {
        PetSpecies addon = PetsAndPalsApi.getSpecies(species);
        if (addon != null) return PetsAndPalsApi.selectedSkin(addon);
        Field field = skinField(species);
        try {
            return field == null ? null : (String) field.get(CONFIG);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** Changes the setting without saving it. Null leaves it alone. */
    public static void setSkin(String species, String skin) {
        if (skin == null) return;
        if (PetsAndPalsApi.getSpecies(species) != null) {
            CONFIG.addonPetSkins.put(species, skin);
            return;
        }
        Field field = skinField(species);
        if (field == null) return;
        try {
            field.set(CONFIG, skin);
        } catch (IllegalAccessException ignored) {
            // can't happen: the config's fields are public
        }
    }

    /** Puts a skin in the config without saving, null included, and returns exactly what was there. */
    public static String swapSkin(String species, String skin) {
        if (PetsAndPalsApi.getSpecies(species) != null) {
            return skin == null ? CONFIG.addonPetSkins.remove(species) : CONFIG.addonPetSkins.put(species, skin);
        }
        Field field = skinField(species);
        if (field == null) return null;
        try {
            String before = (String) field.get(CONFIG);
            field.set(CONFIG, skin);
            return before;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** "copper_golem" is kept in {@code PetsConfig.copperGolemSkin}; null for pets without skins. */
    private static Field skinField(String species) {
        StringBuilder name = new StringBuilder();
        boolean upper = false;
        for (char c : species.toCharArray()) {
            if (c != '_') name.append(upper ? Character.toUpperCase(c) : c);
            upper = c == '_';
        }
        try {
            Field field = PetsConfig.class.getField(name + "Skin");
            return field.getType() == String.class ? field : null;
        } catch (NoSuchFieldException e) {
            return null;
        }
    }
}
