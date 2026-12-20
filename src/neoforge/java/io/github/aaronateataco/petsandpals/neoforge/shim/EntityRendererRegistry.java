package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 26.4+: entity renderers live in a client registry, which NeoForge only opens during its own
 * RegisterEvent. ClientCompat.registerRenderer parks them here until then.
 */
public final class EntityRendererRegistry {
    public static final Map<EntityType<?>, EntityRendererProvider<?>> PENDING = new LinkedHashMap<>();

    public static <T extends net.minecraft.world.entity.Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
        PENDING.put(type, provider);
    }
}
