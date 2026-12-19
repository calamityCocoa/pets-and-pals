package io.github.aaronateataco.petsandpals.api;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PetSpeciesTest {

    private static PetSpecies.Builder valid(String id) {
        return PetSpecies.builder(id).factory(level -> null);
    }

    @Test
    void acceptsNamespacedLowercaseIds() {
        assertEquals("myaddon:fennec_fox", valid("myaddon:fennec_fox").build().id());
        assertEquals("friendsandfoes:moobloom", valid("friendsandfoes:moobloom").build().id());
    }

    @Test
    void rejectsIdsWithoutNamespaceOrWithCapitals() {
        assertThrows(IllegalArgumentException.class, () -> PetSpecies.builder("fennec_fox"));
        assertThrows(IllegalArgumentException.class, () -> PetSpecies.builder("MyAddon:Fox"));
        assertThrows(IllegalArgumentException.class, () -> PetSpecies.builder(null));
    }

    @Test
    void reservesTheBuiltInNamespace() {
        assertThrows(IllegalArgumentException.class, () -> PetSpecies.builder("pets-and-pals:duck"));
    }

    @Test
    void requiresAFactory() {
        assertThrows(NullPointerException.class, () -> PetSpecies.builder("myaddon:no_factory").build());
    }

    @Test
    void commandNameIsThePathWithSpaces() {
        assertEquals("fennec fox", valid("myaddon:fennec_fox").build().commandName());
    }

    @Test
    void displayNameDefaultsToAPrettifiedPath() {
        assertEquals("Fennec fox", valid("myaddon:fennec_fox").build().displayName().getString());
        assertEquals("Sandy", valid("myaddon:fox").displayName(Component.literal("Sandy")).build().displayName().getString());
    }

    @Test
    void defaultsToLandWithNoSkins() {
        PetSpecies species = valid("myaddon:plain").build();
        assertEquals(PetSpecies.Habitat.LAND, species.habitat());
        assertTrue(species.skins().isEmpty());
        assertNull(species.defaultName());
    }

    @Test
    void skinListIsACopy() {
        List<String> skins = new java.util.ArrayList<>(List.of("desert", "snow"));
        PetSpecies species = valid("myaddon:copied").skins(skins).build();
        skins.add("swamp");
        assertEquals(List.of("desert", "snow"), species.skins());
    }
}
