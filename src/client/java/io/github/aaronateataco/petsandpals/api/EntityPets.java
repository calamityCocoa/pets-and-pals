package io.github.aaronateataco.petsandpals.api;

import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.compat.PalsCommands;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsConfig;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import me.shedaniel.autoconfig.AutoConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * "Any mod's mob as a pet": {@code /petentity <id>} turns any living mob in the game,
 * from any mod, into a pet species, with no addon needed. The mob is drawn by its own
 * renderer through a {@link MimicPet} stand-in. Chosen mobs are remembered in
 * {@code entityPets} in the config and show up in the Menagerie like any other pet.
 *
 * @since 0.37.0
 */
public final class EntityPets {

    private EntityPets() {}

    /** Re-registers the mobs the player picked in earlier sessions. Called once at startup. */
    public static void registerSaved() {
        if (CONFIG.entityPets == null) CONFIG.entityPets = new java.util.ArrayList<>();
        for (String id : List.copyOf(CONFIG.entityPets)) {
            EntityType<?> type = lookup(id);
            if (type != null) register(id, type);
        }
    }

    /** The mob's type if it can be a pet: a known living entity that isn't already one of ours. */
    public static @Nullable EntityType<?> lookup(String id) {
        Identifier key = Identifier.tryParse(id);
        if (key == null || PetsInitializer.MOD_ID.equals(key.getNamespace())) return null;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        if (type == null || (type.getCategory() == MobCategory.MISC && !isUncategorisedMob(type, key.getPath()))) return null;
        return type;
    }

    /**
     * MISC is mostly things like arrows and boats, but iron golems, snow golems and villagers are
     * in there too. Having attributes (health, speed) tells the living ones apart.
     */
    private static boolean isUncategorisedMob(EntityType<?> type, String path) {
        return net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type)
                && !path.equals("player") && !path.equals("mannequin") && !path.equals("armor_stand");
    }

    private static PetSpecies register(String id, EntityType<?> type) {
        PetSpecies existing = PetsAndPalsApi.getSpecies(id);
        if (existing != null) return existing; // an addon (or an earlier call) already covers it
        PetSpecies species = PetSpecies.builder(id)
                .displayName(type.getDescription())
                .factory(level -> MimicPet.create(PetsInitializer.MIMIC_PET, level, type))
                .build();
        PetsAndPalsApi.registerSpecies(species);
        String suggestion = Central.PETS_LIST.contains(species.commandName()) ? species.id() : species.commandName();
        if (!Central.PETS_LIST.contains(suggestion)) Central.PETS_LIST.add(suggestion);
        return species;
    }

    /** Every mob id that {@link #adopt} would accept, sorted, for pickers and tab completion. */
    public static List<String> candidateIds() {
        return BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                .map(Identifier::toString)
                .filter(id -> lookup(id) != null)
                .sorted()
                .toList();
    }

    /**
     * Makes the mob {@code id} a pet species (remembered across sessions) and makes it the
     * active pet. Used by both {@code /petentity} and the Menagerie's "Any mob" picker.
     *
     * @return the species, or null if that mob can't be a pet
     */
    public static @Nullable PetSpecies adopt(String id) {
        EntityType<?> type = lookup(id);
        if (type == null || !canBuildOnClient(type)) return null;
        PetSpecies species = register(id, type);
        if (!CONFIG.entityPets.contains(id)) CONFIG.entityPets.add(id);
        CONFIG.activePet = species.id();
        Central.summonedEntity.clear();
        AutoConfig.getConfigHolder(PetsConfig.class).save();
        if (Boolean.TRUE.equals(CONFIG.petOn)) {
            Central.despawnPet();
            Central.summonPet();
        }
        Central.updateSuggestions(Minecraft.getInstance());
        return species;
    }

    /** Registers {@code /petentity <mob id>}. */
    public static void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> PalsCommands.register(dispatcher, "entity",
                ClientCommands.literal("petentity").then(ClientCommands.argument("mob", StringArgumentType.greedyString())
                        .suggests((context, builder) -> ClientCompat.suggest(candidateIds(), builder))
                        .executes(context -> {
                            String id = io.github.aaronateataco.petsandpals.PetIds.normalizeEntityId(
                                    StringArgumentType.getString(context, "mob"));
                            PetSpecies species = adopt(id);
                            if (species == null) {
                                context.getSource().sendFeedback(Component.literal(
                                        "§b[Pets&Pals] §cThat isn't a mob that can be a pet. (Unknown input \"" + id + "\")"));
                                return 0;
                            }
                            context.getSource().sendFeedback(Component.literal(
                                    "§b[Pets&Pals] §aYour pet is now a " + species.displayName().getString()
                                            + ". It's in the Menagerie too, so you can switch back to it any time."));
                            return 1;
                        }))));
    }

    /**
     * Test-builds the mob once in the current world. Some modded entity types aren't living
     * mobs or can't exist without a server; adopting those used to leave an invisible pet
     * and a success message.
     */
    private static boolean canBuildOnClient(EntityType<?> type) {
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return true; // no world to test in; MimicPet still copes on its own
        try {
            net.minecraft.world.entity.Entity created = type.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            boolean ok = created instanceof net.minecraft.world.entity.LivingEntity
                    && !(created instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet);
            if (created != null) created.discard();
            return ok;
        } catch (RuntimeException | LinkageError e) {
            PetsInitializer.LOGGER.warn("Mob {} can't be built on the client, so it can't be a pet", type, e);
            return false;
        }
    }
}
