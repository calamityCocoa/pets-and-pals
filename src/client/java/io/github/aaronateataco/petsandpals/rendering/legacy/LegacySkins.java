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
            } else if (skin instanceof net.minecraft.world.entity.monster.Creeper) {
                skin.getEntityData().set(net.minecraft.world.entity.monster.Creeper.DATA_IS_POWERED, "charged".equals(c.creeperSkin));
            } else if (skin instanceof net.minecraft.world.entity.monster.Slime) {
                // magma cubes are slimes too
                String size = skin instanceof net.minecraft.world.entity.monster.MagmaCube ? c.magmaCubeSkin : c.slimeSkin;
                int id = indexOf(size, "small", "medium", "", "large");
                if (id >= 0) skin.getEntityData().set(net.minecraft.world.entity.monster.Slime.ID_SIZE, id + 1);
            } else if (skin instanceof net.minecraft.world.entity.animal.SnowGolem) {
                ((net.minecraft.world.entity.animal.SnowGolem) skin).setPumpkin(!"pumpkin_off".equals(c.snowGolemSkin));
            } else if (skin instanceof net.minecraft.world.entity.animal.TropicalFish) {
                int id = indexOf(c.tropicalFishSkin, FISH_NAMES);
                if (id >= 0) skin.getEntityData().set(net.minecraft.world.entity.animal.TropicalFish.DATA_ID_TYPE_VARIANT, FISH_PACKED[id]);
            } else {
                newerVariants(skin, c);
            }
        } catch (RuntimeException e) {
            // a skin the game can't show just keeps the default look
        }
    }

    /** Vanilla's named tropical fish: size | pattern << 8 | body colour << 16 | pattern colour << 24. */
    private static final String[] FISH_NAMES = {"cichlid", "clownfish", "cotton_candy_betta", "goatfish", "parrotfish",
            "queen_angelfish", "red_lipped_blenny", "tomato_clownfish", "triggerfish", "yellowtail_parrotfish"};
    private static final int[] FISH_PACKED = {
            fish(0, 1, 11, 7), fish(0, 0, 1, 0), fish(0, 5, 6, 3), fish(0, 5, 0, 4), fish(0, 3, 9, 6),
            fish(0, 4, 5, 3), fish(0, 2, 7, 14), fish(0, 0, 14, 0), fish(0, 1, 7, 0), fish(0, 3, 9, 4)};

    private static int fish(int size, int pattern, int body, int patternColour) {
        return size | pattern << 8 | body << 16 | patternColour << 24;
    }

    /** A skin that is really another vanilla mob, or null. */
    static net.minecraft.world.entity.EntityType<?> swapType(String petPath) {
        PetsConfig c = Central.CONFIG;
        if (c == null) return null;
        String path = petPath.startsWith("client") ? petPath.substring("client".length()) : petPath;
        String swap = null;
        if (path.equals("horse") && ("zombie".equals(c.horseSkin) || "skeleton".equals(c.horseSkin))) swap = c.horseSkin + "_horse";
        if (path.equals("squid") && "glow_squid".equals(c.squidSkin)) swap = "glow_squid";
        if (swap == null) return null;
        return BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(swap)).orElse(null);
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

    /** Fox, horse, shulker and axolotl only got public variant setters in 1.19.4; wolves got variants in 1.20.5. */
    private static void newerVariants(LivingEntity skin, PetsConfig c) {
        //? if >=1.20.5 {
        if (skin instanceof net.minecraft.world.entity.animal.Wolf) {
            String key = c.wolfSkin == null ? "pale" : c.wolfSkin.replace("spotty", "spotted");
            skin.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.WOLF_VARIANT)
                    .getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WOLF_VARIANT, new ResourceLocation(key)))
                    .ifPresent(((net.minecraft.world.entity.animal.Wolf) skin)::setVariant);
            return;
        }
        //?}
        //? if <1.19.4 {
        /*if (skin instanceof net.minecraft.world.entity.animal.Fox) {
            skin.getEntityData().set(net.minecraft.world.entity.animal.Fox.DATA_TYPE_ID, "snow".equals(c.foxSkin) ? 1 : 0);
        } else if (skin instanceof net.minecraft.world.entity.animal.horse.Horse) {
            int id = indexOf(c.horseSkin, "white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown");
            int old = skin.getEntityData().get(net.minecraft.world.entity.animal.horse.Horse.DATA_ID_TYPE_VARIANT);
            if (id >= 0) skin.getEntityData().set(net.minecraft.world.entity.animal.horse.Horse.DATA_ID_TYPE_VARIANT, (old & 0xFF00) | id);
        } else if (skin instanceof net.minecraft.world.entity.monster.Shulker) {
            DyeColor dye = dye(c.shulkerSkin);
            skin.getEntityData().set(net.minecraft.world.entity.monster.Shulker.DATA_COLOR_ID, (byte) (dye == null ? 16 : dye.getId()));
        }
        *///?}
        //? if >=1.17 && <1.19.4 {
        /*if (skin instanceof net.minecraft.world.entity.animal.axolotl.Axolotl) {
            int id = indexOf(c.axolotlSkin, "pink", "brown", "gold", "cyan", "blue");
            if (id >= 0) skin.getEntityData().set(net.minecraft.world.entity.animal.axolotl.Axolotl.DATA_VARIANT, id);
        }
        *///?}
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
