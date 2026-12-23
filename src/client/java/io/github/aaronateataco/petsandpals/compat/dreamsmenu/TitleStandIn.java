package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.rendering.OutfitLayer;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/**
 * Dreams Menu's own wolf or fox as your wolf or fox: it keeps everything it does and only gets
 * your pet's skin, outfit and size.
 */
public final class TitleStandIn {

    private TitleStandIn() {}

    private static final OutfitLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> OUTFIT = new OutfitLayer<>(null, null);
    private static OutfitLayer.Worn worn;
    private static ModelPart model;
    private static boolean fitted, scaled, broken;
    private static Identifier skin, asleep;

    /** Which of the menu's animals your pet is: "wolf", "fox" or null for neither. */
    static String kind() {
        if (!TitlePet.wanted()) return null;
        String pet = Central.CONFIG.activePet;
        if (pet.startsWith("minecraft:")) pet = pet.substring(10);
        return pet.equals("wolf") || pet.equals("fox") ? pet : null;
    }

    private static boolean isMine(Identifier texture) {
        String kind = kind();
        return !broken && kind != null && texture.getPath().contains(kind);
    }

    /** The texture an animal is drawn with: your pet's, if it's the same kind. */
    public static Identifier skin(Identifier texture) {
        if (!isMine(texture) || texture.getPath().contains("collar")) return texture;
        try {
            Identifier mine = petSkin();
            if (mine == null) return texture;
            // eyes shut, asleep or in a blink
            return texture.getPath().contains("sleep") ? asleep(mine, texture) : mine;
        } catch (RuntimeException | LinkageError e) {
            broken(e);
            return texture;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Identifier petSkin() {
        EntityRenderer renderer = TitlePet.rendererOf(TitlePet.typeOf(Central.CONFIG.activePet));
        if (!(renderer instanceof PetRenderer living)) return null; // a plain vanilla one looks like the menu's
        return ((LivingEntityRenderer) living).getTextureLocation((LivingEntityRenderState) living.createRenderState());
    }

    private static Identifier asleep(Identifier awake, Identifier fallback) {
        if (!awake.equals(skin)) {
            skin = awake;
            asleep = fallback;
            String path = awake.getPath();
            for (String name : new String[]{path.replace(".png", "_sleep.png"), path.replace("fox_snow.png", "fox_sleep_snow.png")}) {
                Identifier shut = Identifier.fromNamespaceAndPath(awake.getNamespace(), name);
                if (!name.equals(path) && Minecraft.getInstance().getResourceManager().getResource(shut).isPresent()) asleep = shut;
            }
        }
        return asleep;
    }

    /** Before an animal is drawn. False to leave this part of it out. */
    public static boolean begin(PoseStack stack, Object animal, ModelPart part, Identifier texture) {
        fitted = scaled = false;
        PoseWatch.model = null;
        if (!isMine(texture)) return true;
        // your wolf wears what you gave it, not the menu's red collar
        if (texture.getPath().contains("collar")) return petSkinOrNull() == null;
        try {
            if (Central.CONFIG.isBaby) {
                Vector3f feet = (Vector3f) TitlePet.get(animal, "pos");
                stack.pushPose();
                scaled = true;
                stack.translate(feet.x, feet.y, feet.z);
                stack.scale(0.5F, 0.5F, 0.5F);
                stack.translate(-feet.x, -feet.y, -feet.z);
            }
            worn = PetRenderer.worn(Central.CONFIG.activePet);
            if (worn != null) {
                model = part;
                PoseWatch.model = part;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
        }
        return true;
    }

    private static Identifier petSkinOrNull() {
        try {
            return petSkin();
        } catch (RuntimeException | LinkageError e) {
            broken(e);
            return null;
        }
    }

    /** The model is about to be drawn, posed and in place. */
    static void fit() {
        try {
            fitted = OUTFIT.fit(model, worn, PoseWatch.where);
        } catch (RuntimeException | LinkageError e) {
            broken(e);
        }
    }

    /** After the animal itself: its hat and neckwear. */
    public static void end(PoseStack stack, Object buffers) {
        PoseWatch.model = null;
        if (scaled) stack.popPose();
        scaled = false;
        if (!fitted) return;
        fitted = false;
        try {
            OUTFIT.draw(PoseWatch.where, PoseWatch.light, TitlePet.buffers(buffers)::get);
        } catch (RuntimeException | LinkageError e) {
            broken(e);
        }
    }

    private static void broken(Throwable e) {
        broken = true;
        PetsInitializer.LOGGER.warn("[Pets&Pals] Can't dress up Dreams Menu's animals", e);
    }
}
