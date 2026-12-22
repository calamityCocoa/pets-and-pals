package io.github.aaronateataco.petsandpals.locker;

import io.github.aaronateataco.petsandpals.outfit.Outfit;

import java.util.Objects;

/**
 * One saved look in the locker: which pet, its skin and age, what it wears and the raft it
 * rides. The pet's own name and its bond stay with the pet, so they aren't part of a look.
 * Written as {@code fox;snow;adult;straw_hat-scarf-red;spruce;none;fav;Snow day}. No Minecraft
 * classes here.
 */
public final class PetLook {

    /** How old the pet is; {@code FOREVER} is a baby that a golden dandelion keeps small. */
    public enum Age { ADULT, BABY, FOREVER }

    public static final int MAX_NAME = 24;

    public final String species;
    /** As the config stores it, or null for a pet without skins. */
    public final String skin;
    public final Age age;
    public final Outfit outfit;
    public final String raftWood;
    public final String cushion;
    public final boolean favourite;
    public final String name;

    public PetLook(String species, String skin, Age age, Outfit outfit, String raftWood, String cushion,
                   boolean favourite, String name) {
        this.species = species;
        this.skin = skin == null || skin.isEmpty() ? null : skin;
        this.age = age;
        this.outfit = outfit;
        this.raftWood = raftWood;
        this.cushion = cushion;
        this.favourite = favourite;
        this.name = clean(name);
    }

    public PetLook withName(String name) {
        return new PetLook(this.species, this.skin, this.age, this.outfit, this.raftWood, this.cushion, this.favourite, name);
    }

    public PetLook withFavourite(boolean favourite) {
        return new PetLook(this.species, this.skin, this.age, this.outfit, this.raftWood, this.cushion, favourite, this.name);
    }

    public boolean isBaby() {
        return this.age != Age.ADULT;
    }

    /** Everything you can see on the pet itself; two looks with the same one are drawn the same. */
    public String appearance() {
        return this.describe(this.isBaby() ? "baby" : "adult");
    }

    private String describe(String age) {
        return this.species + ";" + (this.skin == null ? "" : this.skin) + ";" + age + ";" + this.outfit;
    }

    /** Whether wearing the other look instead would change nothing. */
    public boolean sameAs(PetLook other) {
        return other != null && this.age == other.age && this.appearance().equals(other.appearance())
                && Objects.equals(this.raftWood, other.raftWood) && Objects.equals(this.cushion, other.cushion);
    }

    private static String clean(String name) {
        String text = name == null ? "" : name.replace('\n', ' ').replace('\r', ' ').replace("\u00a7", "");
        return text.length() > MAX_NAME ? text.substring(0, MAX_NAME) : text;
    }

    @Override
    public String toString() {
        return this.describe(this.age.name().toLowerCase(java.util.Locale.ROOT)) + ";" + this.raftWood + ";" + this.cushion + ";" + (this.favourite ? "fav" : "") + ";" + this.name;
    }

    /** Reads a saved look, or null if it isn't one. The name comes last, so it may contain anything. */
    public static PetLook parse(String text) {
        if (text == null) return null;
        String[] parts = text.split(";", 8);
        if (parts.length != 8 || parts[0].trim().isEmpty()) return null;
        Age age = Age.ADULT;
        for (Age a : Age.values()) {
            if (a.name().equalsIgnoreCase(parts[2])) age = a;
        }
        return new PetLook(parts[0], parts[1], age, Outfit.parse(parts[3]), parts[4], parts[5], "fav".equals(parts[6]), parts[7]);
    }
}
