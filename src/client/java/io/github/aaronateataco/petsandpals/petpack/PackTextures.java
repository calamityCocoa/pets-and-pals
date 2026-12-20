package io.github.aaronateataco.petsandpals.petpack;

import io.github.aaronateataco.petsandpals.PetsInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/** Uploads pack textures to the GPU the first time a pack pet is drawn. Render thread only. */
public final class PackTextures {
    private PackTextures() {}

    private static final Map<String, Identifier> LOADED = new HashMap<>();
    private static final Identifier MISSING = Identifier.withDefaultNamespace("textures/misc/white.png");
    private static int counter = 0;

    /** The texture for a pack pet in its selected skin (or the default for null), uploading it if needed. */
    public static Identifier get(PackPetDef pet, PackPetDef.Loaded data, String skin) {
        byte[] bytes = skin != null ? data.skinTextures.get(skin) : null;
        String key = bytes != null ? pet.id + "#" + skin : pet.id;
        if (bytes == null) bytes = data.texture;
        Identifier existing = LOADED.get(key);
        if (existing != null) return existing;
        Identifier id = MISSING;
        try {
            // the header was already checked, so this can't be a giant image
            com.mojang.blaze3d.platform.NativeImage image = com.mojang.blaze3d.platform.NativeImage.read(new ByteArrayInputStream(bytes));
            id = Identifier.fromNamespaceAndPath(PetsInitializer.MOD_ID, "petpack/" + (counter++));
            //? if >=26.4 {
            /*Minecraft.getInstance().getTextureManager().registerProvider(id, new net.minecraft.client.renderer.texture.ExternalTextureProvider(
                    net.minecraft.client.renderer.texture.TextureResources.from2dImage(() -> "pets-and-pals pet pack", image)));
            *///?} else if >=1.21.5 {
            Minecraft.getInstance().getTextureManager().register(id,
                    new net.minecraft.client.renderer.texture.DynamicTexture(() -> "pets-and-pals pet pack", image));
            //?} else {
            /*Minecraft.getInstance().getTextureManager().register(id, new net.minecraft.client.renderer.texture.DynamicTexture(image));
            *///?}
        } catch (Exception e) {
            PetsInitializer.LOGGER.warn("[Pet packs] texture for {} can't be decoded", pet.id, e);
        }
        LOADED.put(key, id);
        return id;
    }

    /** Frees every uploaded pack texture (after a reload). */
    public static void clear() {
        if (LOADED.isEmpty()) return;
        for (Identifier id : LOADED.values()) {
            if (id != MISSING) Minecraft.getInstance().getTextureManager().release(id);
        }
        LOADED.clear();
    }
}
