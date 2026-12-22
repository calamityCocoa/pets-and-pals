package io.github.aaronateataco.petsandpals.locker;

import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.OutfitItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetLookTest {

    private static PetLook snowFox(String name) {
        return new PetLook("fox", "snow", PetLook.Age.ADULT, new Outfit(OutfitItem.STRAW_HAT, OutfitItem.SCARF, "red"),
                "spruce", "none", true, name);
    }

    @Test
    void looksSurviveSaving() {
        String saved = snowFox("Snow day").toString();
        assertEquals("fox;snow;adult;straw_hat-scarf-red;spruce;none;fav;Snow day", saved);
        PetLook read = PetLook.parse(saved);
        assertEquals(saved, read.toString());
        assertTrue(read.favourite);
    }

    @Test
    void namesMayContainAnything() {
        PetLook read = PetLook.parse(snowFox("a;b = c; \u2605").toString());
        assertEquals("a;b = c; \u2605", read.name);
        // colour codes and new lines would break the menu, and long names the cards
        assertEquals("cred x", snowFox("\u00a7cred\nx").name);
        assertEquals(PetLook.MAX_NAME, snowFox("abcdefghijklmnopqrstuvwxyz0123456789").name.length());
    }

    @Test
    void petsWithoutSkinsAndAddonPets() {
        PetLook read = PetLook.parse("mymod:fennec_fox;;forever;none-none-red;oak;blue;;Tiny");
        assertEquals("mymod:fennec_fox", read.species);
        assertNull(read.skin);
        assertTrue(read.isBaby());
        assertFalse(read.favourite);
    }

    @Test
    void nonsenseIsSkipped() {
        assertNull(PetLook.parse(null));
        assertNull(PetLook.parse(""));
        assertNull(PetLook.parse("fox;snow"));
        assertNull(PetLook.parse(";;;;;;;"));
    }

    @Test
    void sameLookWhateverItsCalled() {
        assertTrue(snowFox("One").sameAs(snowFox("Two").withFavourite(false)));
        assertFalse(snowFox("One").sameAs(PetLook.parse("fox;red;adult;straw_hat-scarf-red;spruce;none;fav;One")));
        assertFalse(snowFox("One").sameAs(PetLook.parse("fox;snow;adult;straw_hat-scarf-red;oak;none;fav;One")));
        // drawn alike, but one of them will grow up
        PetLook baby = PetLook.parse("fox;snow;baby;none-none-red;oak;none;;A");
        PetLook forever = PetLook.parse("fox;snow;forever;none-none-red;oak;none;;A");
        assertEquals(baby.appearance(), forever.appearance());
        assertFalse(baby.sameAs(forever));
    }
}
