package io.github.aaronateataco.petsandpals;

import io.github.aaronateataco.petsandpals.enums.PetList;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PetIdsTest {

    @Test
    void builtInListHasNoDuplicates() {
        assertEquals(PetIds.BUILT_IN.size(), new HashSet<>(PetIds.BUILT_IN).size());
    }

    @Test
    void everyBuiltInPetHasASpeciesDropdownEntry() {
        // Advanced settings looks pets up in PetList; a missing constant breaks that screen
        for (String pet : PetIds.BUILT_IN) {
            assertDoesNotThrow(() -> PetList.valueOf(pet.replace(' ', '_')), pet);
        }
    }

    @Test
    void fallbackIsABuiltInPet() {
        assertTrue(PetIds.isBuiltIn(PetIds.FALLBACK));
    }

    @Test
    void recognisesBuiltInsInConfigForm() {
        assertTrue(PetIds.isBuiltIn("fox"));
        assertTrue(PetIds.isBuiltIn("copper_golem"));
        assertTrue(PetIds.isBuiltIn("wither_skeleton"));
    }

    @Test
    void rejectsPetsThatNoLongerExist() {
        // shelved legacy species, addon ids and nonsense must all fall back instead of
        // leaving the summon loop with nothing to summon
        for (String gone : List.of("duck", "racoon", "penguin", "minecraft:moobloom", "", "Fox")) {
            assertFalse(PetIds.isBuiltIn(gone), gone);
        }
        assertFalse(PetIds.isBuiltIn(null));
    }

    @Test
    void normalisesWhatPlayersTypeIntoPetentity() {
        assertEquals("minecraft:iron_golem", PetIds.normalizeEntityId("Iron Golem"));
        assertEquals("minecraft:fox", PetIds.normalizeEntityId("  fox "));
        assertEquals("friendsandfoes:moobloom", PetIds.normalizeEntityId("FriendsAndFoes:Moobloom"));
        assertEquals("minecraft:wolf", PetIds.normalizeEntityId("minecraft:wolf"));
        assertEquals("minecraft:wither_skeleton", PetIds.normalizeEntityId("Wither Skeleton"));
    }

    @Test
    void speciesDropdownFallsBackForAddonAndAnyMobPets() {
        assertEquals(PetList.fox, PetsConfigScreen.petListOrFox("minecraft:moobloom"));
        assertEquals(PetList.fox, PetsConfigScreen.petListOrFox(null));
        assertEquals(PetList.copper_golem, PetsConfigScreen.petListOrFox("copper_golem"));
        assertEquals(PetList.cave_spider, PetsConfigScreen.petListOrFox("cave spider"));
    }
}
