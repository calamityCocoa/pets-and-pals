package io.github.aaronateataco.petsandpals.outfit;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.Friendship;
import io.github.aaronateataco.petsandpals.PetsConfig;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Which pet wears what: yours from the config, friends' from what they shared. */
public final class Wardrobe {

    private Wardrobe() {
    }

    /** Friends' shared pets. By identity: an entity's hashCode follows its id, which changes. */
    private static final Map<Entity, Outfit> FRIENDS = new IdentityHashMap<>();

    private static String parsedFrom;
    private static Map<String, Outfit> parsed = Collections.emptyMap();

    private static Map<String, Outfit> all() {
        String raw = Central.CONFIG == null || Central.CONFIG.outfits == null ? "" : Central.CONFIG.outfits;
        if (!raw.equals(parsedFrom)) {
            parsed = Outfit.parseAll(raw);
            parsedFrom = raw;
        }
        return parsed;
    }

    /** What this player's pet of a species wears. */
    public static Outfit get(String species) {
        Outfit outfit = species == null ? null : all().get(HeadFit.key(species));
        return outfit == null ? Outfit.NONE : outfit;
    }

    public static void set(String species, Outfit outfit) {
        Map<String, Outfit> next = new java.util.LinkedHashMap<>(all());
        next.put(HeadFit.key(species), outfit);
        Central.CONFIG.outfits = Outfit.writeAll(next);
        AutoConfig.getConfigHolder(PetsConfig.class).save();
    }

    /** Marks a friend's pet and what it wears, so it never borrows this player's outfit. */
    public static void markFriend(Entity pet, Outfit outfit) {
        FRIENDS.keySet().removeIf(Entity::isRemoved);
        FRIENDS.put(pet, outfit);
    }

    /** What to draw on this pet. */
    public static Outfit worn(Entity pet) {
        Outfit friend = FRIENDS.get(pet);
        return friend != null ? friend : get(species(pet));
    }

    /** "clientwolf" for a wolf pet, the name {@link HeadFit} understands. */
    public static String species(Entity pet) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath();
    }

    /** The next thing this pet has earned for a slot, going round through "nothing". */
    public static OutfitItem next(String species, OutfitItem.Slot slot) {
        List<OutfitItem> choices = new ArrayList<>();
        choices.add(null);
        for (OutfitItem item : OutfitItem.in(slot)) {
            if (unlocked(species, item)) choices.add(item);
        }
        // the winter hat stays on after December, though it's no longer one of the choices
        int worn = Math.max(0, choices.indexOf(get(species).in(slot)));
        return choices.get((worn + 1) % choices.size());
    }

    public static boolean unlocked(String species, OutfitItem item) {
        return item.unlocked(Friendship.levelFor(Friendship.points(species)),
                java.time.LocalDate.now().getMonth() == java.time.Month.DECEMBER);
    }
}
