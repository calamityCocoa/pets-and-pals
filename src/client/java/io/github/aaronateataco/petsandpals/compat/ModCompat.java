package io.github.aaronateataco.petsandpals.compat;

import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.Set;
import java.util.function.Function;

/**
 * Keeps Pets&Pals out of the way of other mods.
 *
 * <ul>
 *   <li><b>Pets Mod</b> ({@code pets-mod}), the mod Pets&Pals grew out of, uses the same command
 *   names. When it's installed, Pets&Pals leaves {@code /pet}, {@code /petskin} and the rest to it,
 *   keeps everything under {@code /pals}, and says so once in chat.</li>
 *   <li><b>Entity Culling</b> would hide or freeze your pet while it's behind a block. Pets&Pals'
 *   own mobs are added to its whitelists, so your pet keeps walking and stays drawn.</li>
 * </ul>
 * Everything here is looked up by name, so none of these mods is needed to build or run.
 */
public final class ModCompat {

    public static final String PETS_MOD_ID = "pets-mod";
    public static final String ENTITY_CULLING_ID = "entityculling";

    private static final ClassValue<Boolean> OWN_CLASS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return isOwnClassName(type.getName());
        }
    };

    private static boolean warnedAboutPetsMod = false;
    private static boolean cullingHooked = false;

    private ModCompat() {}

    /** True for Pets&Pals' own classes (its pets, raft, orb and so on), cached per class. */
    public static boolean isOwnClass(Class<?> type) {
        return OWN_CLASS.get(type);
    }

    static boolean isOwnClassName(String name) {
        return name.startsWith("io.github.aaronateataco.petsandpals.");
    }

    public static boolean isPetsModLoaded() {
        return FabricLoader.getInstance().isModLoaded(PETS_MOD_ID);
    }

    /** Hooks everything up; called once from the client entrypoint. */
    public static void init() {
        if (isPetsModLoaded()) {
            PetsInitializer.LOGGER.warn("[Pets&Pals] Pets Mod is installed too. Its commands keep their names; "
                    + "Pets&Pals' commands are under /pals. Running both gives you two pets.");
            ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
                if (warnedAboutPetsMod || client.player == null) return;
                warnedAboutPetsMod = true;
                ClientCompat.tell(client.player, Component.literal(
                        "§b[Pets&Pals] §ePets Mod is installed too, so you may see two pets. "
                                + "Pets&Pals' commands are under §l/pals§r§e (try /pals help), "
                                + "or turn one pet off with /pals pet off."));
            }));
        }
        if (FabricLoader.getInstance().isModLoaded(ENTITY_CULLING_ID)) {
            // Entity Culling fills its lists on its own first tick, so add ours on a later one
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!cullingHooked && client.level != null) {
                    cullingHooked = true;
                    hookEntityCulling();
                }
            });
        }
    }

    /**
     * Stops Entity Culling from hiding Pets&Pals' pets behind blocks (render culling) and from
     * freezing them while they're out of sight (tick culling).
     */
    @SuppressWarnings("unchecked")
    static void hookEntityCulling() {
        try {
            Class<?> base = Class.forName("dev.tr7zw.entityculling.EntityCullingModBase");
            Object instance = base.getField("instance").get(null);
            if (instance == null) return;
            // addon pets count too: they extend AbstractPet from their own packages
            Function<Entity, Boolean> ours = entity -> entity instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet
                    || isOwnClass(entity.getClass());
            base.getMethod("addDynamicEntityWhitelist", Function.class).invoke(instance, ours);
            Object tickList = base.getField("tickCullWhitelists").get(instance);
            if (tickList instanceof Set<?> set) {
                for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                    if (PetsInitializer.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) {
                        ((Set<EntityType<?>>) set).add(type);
                    }
                }
            }
            PetsInitializer.LOGGER.info("[Pets&Pals] Told Entity Culling to leave pets alone.");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // another Entity Culling version: pets may hide behind walls, but nothing breaks
            PetsInitializer.LOGGER.info("[Pets&Pals] Couldn't hook Entity Culling ({}); pets may be culled behind blocks.", e.toString());
        }
    }
}
