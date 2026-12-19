package io.github.aaronateataco.petsandpals.rendering.legacy;

import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/**
 * Renderers for versions before render states (1.21.2): every built-in pet is drawn by
 * {@link SkinPetRenderer} as its real vanilla mob, plus the orb and raft.
 */
public final class LegacyPetRenderers {
    private LegacyPetRenderers() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerAll() {
        ClientCompat.registerRenderer(PetsInitializer.PET_ORB, LegacyPetOrbRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PET_RAFT,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new LegacyPetRaftRenderer(context));
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(PetsInitializer.MOD_ID)) continue;
            String path = id.getPath();
            if (type == PetsInitializer.MIMIC_PET) continue;
            if (path.startsWith("client") || path.equals("sulphur_cube")) {
                ClientCompat.registerRenderer((EntityType<AbstractPet>) type, SkinPetRenderer::new);
            }
        }
    }
}
