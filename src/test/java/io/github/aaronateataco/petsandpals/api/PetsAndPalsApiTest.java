package io.github.aaronateataco.petsandpals.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The registry is global, so every test uses ids of its own ("apitest_<test>:...") to stay
 * independent of the others and of test order.
 */
class PetsAndPalsApiTest {

    private static PetSpecies species(String id, String... skins) {
        return PetSpecies.builder(id).factory(level -> null).skins(skins).build();
    }

    @Test
    void registeredSpeciesCanBeLookedUp() {
        PetSpecies fox = species("apitest_lookup:fennec_fox");
        PetsAndPalsApi.registerSpecies(fox);
        assertSame(fox, PetsAndPalsApi.getSpecies("apitest_lookup:fennec_fox"));
        assertTrue(PetsAndPalsApi.allSpecies().contains(fox));
        assertNull(PetsAndPalsApi.getSpecies("apitest_lookup:missing"));
        assertNull(PetsAndPalsApi.getSpecies(null));
    }

    @Test
    void duplicateIdsAreRejected() {
        PetsAndPalsApi.registerSpecies(species("apitest_dupe:otter"));
        assertThrows(IllegalStateException.class,
                () -> PetsAndPalsApi.registerSpecies(species("apitest_dupe:otter")));
    }

    @Test
    void playersCanTypeTheIdOrThePath() {
        PetSpecies axolittle = species("apitest_typed:pygmy_goat");
        PetsAndPalsApi.registerSpecies(axolittle);
        assertSame(axolittle, PetsAndPalsApi.findByCommandName("apitest_typed:pygmy_goat"));
        assertSame(axolittle, PetsAndPalsApi.findByCommandName("pygmy goat"));
        assertSame(axolittle, PetsAndPalsApi.findByCommandName("  Pygmy_Goat "));
        assertNull(PetsAndPalsApi.findByCommandName("goat"));
        assertNull(PetsAndPalsApi.findByCommandName(null));
    }

    @Test
    void ambiguousPathsNeedTheFullId() {
        PetsAndPalsApi.registerSpecies(species("apitest_ambiguous_a:snow_hare"));
        PetsAndPalsApi.registerSpecies(species("apitest_ambiguous_b:snow_hare"));
        assertNull(PetsAndPalsApi.findByCommandName("snow hare"));
        assertNotNull(PetsAndPalsApi.findByCommandName("apitest_ambiguous_b:snow_hare"));
    }

    @Test
    void selectedSkinFallsBackToTheFirstSkin() {
        // no config loaded in unit tests, so nothing was ever picked
        assertEquals("desert", PetsAndPalsApi.selectedSkin(species("apitest_skin:fox", "desert", "snow")));
        assertNull(PetsAndPalsApi.selectedSkin(species("apitest_skin:plain")));
    }
}
