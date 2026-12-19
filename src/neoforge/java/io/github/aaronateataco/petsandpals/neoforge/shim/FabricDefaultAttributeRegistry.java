package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Collects default attributes until NeoForge's EntityAttributeCreationEvent asks for them. The
 * build script turns {@code register(type, x.build())} into {@code register(type, () -> x.build())}:
 * NeoForge's own attributes aren't registered yet when our initializer runs.
 */
public final class FabricDefaultAttributeRegistry {
    public static final Map<EntityType<? extends LivingEntity>, Supplier<AttributeSupplier>> PENDING = new LinkedHashMap<>();

    public static void register(EntityType<? extends LivingEntity> type, Supplier<AttributeSupplier> attributes) {
        PENDING.put(type, attributes);
    }
}
