package io.github.aaronateataco.petsandpals;

import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.OutfitItem;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Your bond with each pet. Petting it, saying hi and spending time together earn points;
 * each new level unlocks a trick. Stored per pet in the config as {@code "fox=120;cat=30"}.
 */
public final class Friendship {

    /** Points needed for each level. */
    static final int[] THRESHOLDS = {0, 20, 60, 150, 300};
    static final String[] NAMES = {"New friend", "Pal", "Buddy", "Best friend", "Soulmate"};

    private Friendship() {
    }

    /** Hooks the pets up to the config; call once after the config has loaded. */
    public static void install() {
        AbstractPet.friendshipGain = Friendship::addToActive;
        AbstractPet.friendshipLevel = () -> levelFor(points(Central.CONFIG.activePet));
    }

    public static int levelFor(int points) {
        int level = 0;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (points >= THRESHOLDS[i]) level = i;
        }
        return level;
    }

    public static String levelName(int level) {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, level))];
    }

    /** Points needed for the next level, or -1 at the top. */
    public static int nextThreshold(int level) {
        return level + 1 < THRESHOLDS.length ? THRESHOLDS[level + 1] : -1;
    }

    public static int points(String pet) {
        if (pet == null || Central.CONFIG == null) return 0;
        Integer value = parse(Central.CONFIG.friendship).get(pet);
        return value == null ? 0 : value;
    }

    /** Adds points to the active pet, announcing and celebrating a new level. */
    public static void addToActive(int amount) {
        if (Central.CONFIG == null || Central.CONFIG.activePet == null || amount <= 0) return;
        String pet = Central.CONFIG.activePet;
        Map<String, Integer> all = parse(Central.CONFIG.friendship);
        int before = all.containsKey(pet) ? all.get(pet) : 0;
        int after = Math.min(before + amount, 100000);
        all.put(pet, after);
        Central.CONFIG.friendship = write(all);
        AutoConfig.getConfigHolder(PetsConfig.class).save();

        int oldLevel = levelFor(before);
        int newLevel = levelFor(after);
        if (newLevel > oldLevel) {
            Minecraft client = Minecraft.getInstance();
            String unlock = io.github.aaronateataco.petsandpals.mob.PetLife.Trick.unlockedAt(newLevel);
            String clothes = OutfitItem.unlockedAt(newLevel);
            if (client.player != null) {
                ClientCompat.tell(client.player, Component.literal("§b[Pets&Pals] §7Your " + Central.activePetDisplayName()
                        + " is now your §d" + levelName(newLevel) + "§7!"
                        + (unlock == null ? "" : " New trick: §a" + unlock + "§7.")
                        + (clothes == null || HeadFit.of(pet) == null ? "" : " New to wear: §a" + clothes)));
            }
            for (Entity entity : Central.summonedEntity) {
                if (entity instanceof AbstractPet p && !entity.isRemoved()) p.life().celebrateBond();
            }
        }
    }

    static Map<String, Integer> parse(String raw) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String part : raw.split(";")) {
            int eq = part.indexOf('=');
            if (eq <= 0) continue;
            try {
                map.put(part.substring(0, eq).trim(), Math.max(0, Integer.parseInt(part.substring(eq + 1).trim())));
            } catch (NumberFormatException ignored) {
                // a hand-edited typo shouldn't wipe the rest
            }
        }
        return map;
    }

    static String write(Map<String, Integer> map) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            if (out.length() > 0) out.append(';');
            out.append(e.getKey()).append('=').append(e.getValue());
        }
        return out.toString();
    }
}
