package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Collects model layers for NeoForge's EntityRenderersEvent.RegisterLayerDefinitions. */
public final class ModelLayerRegistry {
    public static final Map<ModelLayerLocation, Supplier<LayerDefinition>> PENDING = new LinkedHashMap<>();

    @FunctionalInterface
    public interface TexturedLayerDefinitionProvider {
        LayerDefinition createModelData();
    }

    public static void registerModelLayer(ModelLayerLocation layer, TexturedLayerDefinitionProvider provider) {
        PENDING.put(layer, provider::createModelData);
    }
}
