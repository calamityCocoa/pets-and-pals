package io.github.aaronateataco.petsandpals.api;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The public entry point for Pets&Pals addons.
 *
 * <p>Addons add species through the {@code "pets-and-pals"} entrypoint (see
 * {@link PetsAndPalsAddon}) instead of mixing into {@code Central}. Species registered here
 * get {@code /petspecies}, {@code /petskin} and {@code /petname} support, and per-species
 * names and skins in the config, with no other work.
 *
 * @since 0.35.0
 */
public final class PetsAndPalsApi {

    /** Bumped when the API changes in a way addons may need to check for. */
    public static final int API_VERSION = 1;

    private static final Logger LOGGER = LoggerFactory.getLogger("pets-and-pals/api");
    private static final Map<String, PetSpecies> SPECIES = new LinkedHashMap<>();
    private static boolean addonsLoaded = false;

    private PetsAndPalsApi() {}

    /** What an addon's entrypoint is given to register its species with. */
    @FunctionalInterface
    public interface Registrar {
        void register(PetSpecies species);
    }

    /**
     * Registers a species. Prefer doing this from a {@link PetsAndPalsAddon} entrypoint.
     *
     * @throws IllegalStateException if a species with the same id is already registered
     */
    public static synchronized void registerSpecies(PetSpecies species) {
        PetSpecies existing = SPECIES.putIfAbsent(species.id(), species);
        if (existing != null) {
            throw new IllegalStateException("Pet species " + species.id() + " is already registered");
        }
    }

    /** Looks up a species by its full id, e.g. {@code "myaddon:fennec_fox"}. */
    public static synchronized @Nullable PetSpecies getSpecies(String id) {
        return id == null ? null : SPECIES.get(id);
    }

    /**
     * Looks up a species by what a player typed: its full id, or just the path with spaces
     * or underscores ({@code "fennec fox"}). Returns null if nothing or more than one matches.
     */
    public static synchronized @Nullable PetSpecies findByCommandName(String typed) {
        if (typed == null) return null;
        String input = typed.trim().toLowerCase(Locale.ROOT);
        PetSpecies exact = SPECIES.get(input);
        if (exact != null) return exact;
        String spaced = input.replace('_', ' ');
        PetSpecies match = null;
        for (PetSpecies species : SPECIES.values()) {
            if (species.commandName().equals(spaced)) {
                if (match != null) return null; // two addons share a path: make the player type the full id
                match = species;
            }
        }
        return match;
    }

    /** Every addon species, in registration order. */
    public static synchronized Collection<PetSpecies> allSpecies() {
        return Collections.unmodifiableCollection(new java.util.ArrayList<>(SPECIES.values()));
    }

    /**
     * The skin the player picked for {@code species} with {@code /petskin}, or its first skin
     * if they never picked one, or null if it has no skins. Read this from your renderer.
     */
    public static @Nullable String selectedSkin(PetSpecies species) {
        var config = io.github.aaronateataco.petsandpals.Central.CONFIG;
        String picked = config == null || config.addonPetSkins == null ? null : config.addonPetSkins.get(species.id());
        if (picked != null && species.skins().contains(picked)) return picked;
        return species.skins().isEmpty() ? null : species.skins().get(0);
    }

    /** Runs every {@code "pets-and-pals"} entrypoint once. Called by Pets&Pals itself. */
    public static synchronized void loadAddons() {
        if (addonsLoaded) return;
        addonsLoaded = true;
        for (EntrypointContainer<PetsAndPalsAddon> container :
                FabricLoader.getInstance().getEntrypointContainers("pets-and-pals", PetsAndPalsAddon.class)) {
            String modId = container.getProvider().getMetadata().getId();
            try {
                container.getEntrypoint().registerPets(species -> {
                    try {
                        registerSpecies(species);
                    } catch (IllegalStateException e) {
                        // a duplicate id (two addons, or one addon twice) skips just that
                        // species instead of throwing away the rest of the addon's pets
                        LOGGER.warn("Pets&Pals addon {}: {}", modId, e.getMessage());
                    }
                });
            } catch (Throwable t) {
                // One broken addon shouldn't take the whole mod (or the game) down with it.
                LOGGER.error("Pets&Pals addon {} failed to register its pets", modId, t);
            }
        }
        if (!SPECIES.isEmpty()) {
            LOGGER.info("Pets&Pals loaded {} addon pet species", SPECIES.size());
        }
    }
}
