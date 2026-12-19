package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Collects default attributes until NeoForge's EntityAttributeCreationEvent asks for them. */
public final class FabricDefaultAttributeRegistry {
    public static final Map<EntityType<? extends LivingEntity>, AttributeSupplier> PENDING = new LinkedHashMap<>();

    public static void register(EntityType<? extends LivingEntity> type, AttributeSupplier attributes) {
        PENDING.put(type, attributes);
    }

    public static void register(EntityType<? extends LivingEntity> type, AttributeSupplier.Builder attributes) {
        register(type, attributes.build());
    }
}
