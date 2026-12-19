package io.github.aaronateataco.petsandpals;

import java.util.List;
import java.util.Locale;

/**
 * Pure helpers for pet ids, kept free of Minecraft classes so they can be unit tested.
 */
public final class PetIds {
    private PetIds() {}

    /** Every built-in species, as players type it (spaces, not underscores). */
    public static final List<String> BUILT_IN = List.of("allay", "armadillo",
            "axolotl", "bat", "bee", "blaze", "bogged",
            "breeze", "camel", "cat", "cave spider", "chicken",
            "cod", "copper golem", "cow",
            "creaking", "creeper",
            "dolphin", "donkey", "drowned",
            "elder guardian", "ender dragon", "enderman", "endermite", "evoker",
            "fox", "frog",
            "ghast", "goat", "guardian",
            "happy ghast", "hoglin", "horse",
            "husk", "iron golem",
            "llama",
            "magma cube",
            "mooshroom",
            "nautilus",
            "panda", "parched", "parrot", "phantom",
            "pig", "piglin", "pillager",
            "polar bear",
            "pufferfish", "rabbit",
            "ravager",
            "salmon",
            "sheep",
            "shulker",
            "silverfish", "skeleton", "slime", "sniffer", "snow golem",
            "spider", "squid", "stray", "strider", "tadpole",
            "tropical fish",
            "turtle",
            "vex", "villager", "vindicator", "wandering trader", "warden", "witch", "wither",
            "wither skeleton", "wolf", "zombie", "zombie villager", "sulfur cube");

    /** The species a config falls back to when its saved pet no longer exists. */
    public static final String FALLBACK = "fox";

    /** True if {@code activePet} (config form, e.g. {@code copper_golem}) is a built-in species. */
    public static boolean isBuiltIn(String activePet) {
        return activePet != null && BUILT_IN.contains(activePet.replace('_', ' '));
    }

    /**
     * Turns what a player typed into {@code /petentity} into a registry id:
     * {@code "Iron Golem"} becomes {@code minecraft:iron_golem}.
     */
    public static String normalizeEntityId(String typed) {
        String id = typed.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        return id.contains(":") ? id : "minecraft:" + id;
    }
}
