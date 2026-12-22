package io.github.aaronateataco.petsandpals.outfit;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutfitTest {

    @Test
    void outfitsSurviveSaving() {
        Map<String, Outfit> all = new LinkedHashMap<>();
        all.put("wolf", new Outfit(OutfitItem.STRAW_HAT, OutfitItem.BANDANA, "light_blue"));
        all.put("coppergolem", new Outfit(null, OutfitItem.BOW_TIE, "black"));
        String saved = Outfit.writeAll(all);
        assertEquals("wolf=straw_hat-bandana-light_blue;coppergolem=none-bow_tie-black", saved);
        assertEquals(all, Outfit.parseAll(saved));
    }

    @Test
    void nonsenseIsJustNotWorn() {
        assertTrue(Outfit.parse(null).isEmpty());
        assertTrue(Outfit.parse("").isEmpty());
        assertTrue(Outfit.parse("jetpack-laser-red").isEmpty());
        // neckwear doesn't go on the head
        assertTrue(Outfit.parse("scarf-crown-red").isEmpty());
        assertEquals("red", Outfit.parse("crown-none-../../etc").dye);
        assertTrue(Outfit.parseAll(";;=;x").isEmpty());
    }

    @Test
    void outfitsAreEarned() {
        assertTrue(OutfitItem.BELL_COLLAR.unlocked(0, false));
        assertFalse(OutfitItem.CROWN.unlocked(3, true));
        assertTrue(OutfitItem.CROWN.unlocked(4, false));
        assertFalse(OutfitItem.WINTER_HAT.unlocked(0, false));
        assertTrue(OutfitItem.WINTER_HAT.unlocked(0, true));
        assertNull(OutfitItem.unlockedAt(0));
        for (int level = 1; level <= 4; level++) assertNotNull(OutfitItem.unlockedAt(level));
    }

    @Test
    void speciesNamesAllFindTheirFit() {
        assertNotNull(HeadFit.of("copper_golem"));
        assertEquals(HeadFit.of("copper golem"), HeadFit.of("clientcoppergolem"));
        assertNull(HeadFit.of("ghast"));
        assertNull(HeadFit.of(null));
    }

    /** Every face must point outwards (or it's invisible from outside) and use a sane bit of texture. */
    @Test
    void everyFaceFacesOut() {
        HeadFit.Head head = new HeadFit.Head(-2, -3, -2, 4, 3, 2);
        for (OutfitItem item : OutfitItem.values()) {
            Outfit outfit = Outfit.NONE.with(item.slot, item);
            Map<String, float[]> mesh = OutfitMesh.build(outfit, HeadFit.of("wolf"), head);
            assertFalse(mesh.isEmpty(), item.id());
            for (float[] v : mesh.values()) {
                assertEquals(0, v.length % (4 * OutfitMesh.VERTEX_FLOATS));
                for (int q = 0; q < v.length; q += 4 * OutfitMesh.VERTEX_FLOATS) {
                    int b = q + OutfitMesh.VERTEX_FLOATS, c = b + OutfitMesh.VERTEX_FLOATS;
                    float ax = v[b] - v[q], ay = v[b + 1] - v[q + 1], az = v[b + 2] - v[q + 2];
                    float bx = v[c] - v[b], by = v[c + 1] - v[b + 1], bz = v[c + 2] - v[b + 2];
                    float facing = (ay * bz - az * by) * v[q + 5] + (az * bx - ax * bz) * v[q + 6] + (ax * by - ay * bx) * v[q + 7];
                    assertTrue(facing > 0, item.id() + " has an inside-out face");
                }
                for (int i = 0; i < v.length; i += OutfitMesh.VERTEX_FLOATS) {
                    assertTrue(v[i + 3] >= 0 && v[i + 3] <= 1 && v[i + 4] >= 0 && v[i + 4] <= 1, item.id() + " leaves its texture");
                }
            }
        }
    }
}
