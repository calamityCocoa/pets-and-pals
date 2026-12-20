package io.github.aaronateataco.petsandpals.rendering.legacy;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.DyeColor;

/**
 * Gives the vanilla look-alike drawn by {@link SkinPetRenderer} the pet's chosen skin
 * (wool colour, cat breed, villager job...). Before this every skin looked like the
 * default mob on 1.16.5 to 1.20.6 (found by the self-test).
 */
final class LegacySkins {

    private LegacySkins() {
    }

    static void apply(LivingEntity skin) {
        PetsConfig c = Central.CONFIG;
        if (c == null) return;
        try {
            if (skin instanceof Sheep) {
                DyeColor dye = dye(c.sheepSkin);
                if (dye != null) ((Sheep) skin).setColor(dye);
            } else if (skin instanceof Panda) {
                String gene = c.pandaSkin == null ? "normal" : c.pandaSkin.replace("agressive", "aggressive");
                Panda panda = (Panda) skin;
                panda.setMainGene(Panda.Gene.byName(gene));
                panda.setHiddenGene(Panda.Gene.byName(gene));
            } else if (skin instanceof Villager) {
                Villager villager = (Villager) skin;
                villager.setVillagerData(villager.getVillagerData().setProfession(profession(c.villagerSkin)));
            } else if (skin instanceof ZombieVillager) {
                ZombieVillager villager = (ZombieVillager) skin;
                villager.setVillagerData(villager.getVillagerData().setProfession(profession(c.zombieVillagerSkin)));
            } else if (skin instanceof Cat) {
                cat((Cat) skin, c.catSkin);
            } else if (skin instanceof Rabbit) {
                int id = indexOf(c.rabbitSkin, "brown", "white", "black", "splotched", "gold", "salt");
                if ("killer".equals(c.rabbitSkin)) id = 99;
                if (id >= 0) rabbit((Rabbit) skin, id);
            } else if (skin instanceof Parrot) {
                int id = indexOf(c.parrotSkin, "red", "blue", "green", "cyan", "gray");
                if (id >= 0) parrot((Parrot) skin, id);
            } else if (skin instanceof Llama) {
                int id = indexOf(c.llamaSkin, "creamy", "white", "brown", "gray");
                if (id >= 0) llama((Llama) skin, id);
            } else {
                newerVariants(skin, c);
            }
        } catch (RuntimeException e) {
            // a skin the game can't show just keeps the default look
        }
    }

    private static DyeColor dye(String name) {
        return name == null ? null : DyeColor.byName(name.replace(' ', '_'), null);
    }

    private static int indexOf(String value, String... names) {
        for (int i = 0; i < names.length; i++) if (names[i].equals(value)) return i;
        return -1;
    }

    private static net.minecraft.world.entity.npc.VillagerProfession profession(String job) {
        String key = job == null || job.equals("unemployed") ? "none" : job;
        return BuiltInRegistries.VILLAGER_PROFESSION.get(new ResourceLocation(key));
    }

    private static void cat(Cat cat, String skin) {
        String key = skin == null || skin.equals("tuxedo") ? "black" : skin;
        //? if >=1.20.5 {
        cat.setVariant(BuiltInRegistries.CAT_VARIANT.wrapAsHolder(BuiltInRegistries.CAT_VARIANT.get(new ResourceLocation(key))));
        //?}
        //? if >=1.19 && <1.20.5 {
        /*cat.setVariant(BuiltInRegistries.CAT_VARIANT.get(new ResourceLocation(key)));
        *///?}
        //? if <1.19 {
        /*int id = indexOf(key, "tabby", "black", "red", "siamese", "british_shorthair", "calico", "persian", "ragdoll", "white", "jellie", "all_black");
        if (id >= 0) cat.setCatType(id);
        *///?}
    }

    private static void rabbit(Rabbit rabbit, int id) {
        //? if >=1.19.4 {
        rabbit.setVariant(Rabbit.Variant.byId(id));
        //?} else {
        /*rabbit.setRabbitType(id);
        *///?}
    }

    private static void parrot(Parrot parrot, int id) {
        //? if >=1.19.4 {
        parrot.setVariant(Parrot.Variant.byId(id));
        //?} else {
        /*parrot.setVariant(id);
        *///?}
    }

    private static void llama(Llama llama, int id) {
        //? if >=1.19.4 {
        llama.setVariant(Llama.Variant.byId(id));
        //?} else {
        /*llama.setVariant(id);
        *///?}
    }

    /** Fox, horse, shulker and axolotl only got public variant setters in 1.19.4. */
    private static void newerVariants(LivingEntity skin, PetsConfig c) {
        //? if >=1.19.4 {
        if (skin instanceof net.minecraft.world.entity.animal.Fox) {
            ((net.minecraft.world.entity.animal.Fox) skin).setVariant(net.minecraft.world.entity.animal.Fox.Type.byName(c.foxSkin == null ? "red" : c.foxSkin));
        } else if (skin instanceof net.minecraft.world.entity.animal.horse.Horse) {
            int id = indexOf(c.horseSkin, "white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown");
            if (id >= 0) ((net.minecraft.world.entity.animal.horse.Horse) skin).setVariant(net.minecraft.world.entity.animal.horse.Variant.byId(id));
        } else if (skin instanceof net.minecraft.world.entity.monster.Shulker) {
            ((net.minecraft.world.entity.monster.Shulker) skin).setVariant(java.util.Optional.ofNullable(dye(c.shulkerSkin)));
        } else if (skin instanceof net.minecraft.world.entity.animal.axolotl.Axolotl) {
            int id = indexOf(c.axolotlSkin, "pink", "brown", "gold", "cyan", "blue");
            if (id >= 0) ((net.minecraft.world.entity.animal.axolotl.Axolotl) skin).setVariant(net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.byId(id));
        }
        //?}
    }
}
