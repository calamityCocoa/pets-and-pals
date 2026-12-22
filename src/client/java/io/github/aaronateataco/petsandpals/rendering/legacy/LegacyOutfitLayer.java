package io.github.aaronateataco.petsandpals.rendering.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.OutfitMesh;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.ParrotModel;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Outfits before 1.21.2: one extra layer on the game's own renderer for the mob, which only draws
 * while that renderer is drawing one of our pets. These versions' models don't say what their
 * parts are called or how big they are, so the heads (unchanged from 1.16.5 to 1.20.6) are listed here.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
final class LegacyOutfitLayer extends RenderLayer {

    private static final Map<String, HeadFit.Head> HEADS = new HashMap<>();
    /** How a baby's model is drawn: head scale, head y and z shift; 0 scale means it's drawn like the body. */
    private static final Map<String, float[]> BABIES = new HashMap<>();

    static {
        HEADS.put("wolf", new HeadFit.Head(-2, -3, -2, 4, 3, 2));
        HEADS.put("fox", new HeadFit.Head(-3, -2, -5, 5, 4, 1));
        HEADS.put("cat", new HeadFit.Head(-2.5F, -2, -3, 2.5F, 2, 2));
        HEADS.put("bee", new HeadFit.Head(-3.5F, -4, -5, 3.5F, 3, 5));
        HEADS.put("rabbit", new HeadFit.Head(-2.5F, -4, -5, 2.5F, 0, 0));
        HEADS.put("parrot", new HeadFit.Head(-1, -1.5F, -1, 1, 1.5F, 1));
        HEADS.put("axolotl", new HeadFit.Head(-4, -3, -5, 4, 2, 0));
        HEADS.put("chicken", new HeadFit.Head(-2, -6, -2, 2, 0, 1));
        HEADS.put("panda", new HeadFit.Head(-6.5F, -5, -4, 6.5F, 5, 5));
        BABIES.put("wolf", new float[]{1, 5, 2});
        BABIES.put("chicken", new float[]{1, 5, 2});
        BABIES.put("fox", new float[]{0.75F, 8, 3.35F});
        BABIES.put("cat", new float[]{0.75F, 10, 4});
        BABIES.put("panda", new float[]{1.5F / 2.7F, 23, 4.8F});
    }

    private static final Set<Object> DRESSED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<String, Object[]> MESHES = new HashMap<>();
    /** The pet being drawn right now, or null. */
    private static AbstractPet current;

    private LegacyOutfitLayer(RenderLayerParent parent) {
        super(parent);
    }

    /** Call right before the mob's renderer draws the pet, and {@link #end} right after. */
    static void begin(EntityRenderer<?> renderer, AbstractPet pet) {
        String species = HeadFit.key(Wardrobe.species(pet));
        if (!HEADS.containsKey(species) || !(renderer instanceof LivingEntityRenderer) || Wardrobe.worn(pet).isEmpty()) return;
        if (DRESSED.add(renderer)) ((LivingEntityRenderer) renderer).addLayer(new LegacyOutfitLayer((RenderLayerParent) renderer));
        current = pet;
    }

    static void end() {
        current = null;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, net.minecraft.world.entity.Entity entity,
                       float limbSwing, float limbAmount, float partialTick, float age, float headYaw, float headPitch) {
        AbstractPet pet = current;
        if (pet == null || entity.isInvisible()) return;
        String species = HeadFit.key(Wardrobe.species(pet));
        Outfit outfit = Wardrobe.worn(pet);
        poseStack.pushPose();
        boolean baby = entity instanceof LivingEntity && ((LivingEntity) entity).isBaby();
        if (toHead(species, this.getParentModel(), baby, poseStack)) {
            for (Map.Entry<String, float[]> e : mesh(species, outfit).entrySet()) {
                draw(poseStack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(
                        new ResourceLocation("textures/block/" + e.getKey() + ".png"))), e.getValue(), light);
            }
        }
        poseStack.popPose();
    }

    private static Map<String, float[]> mesh(String species, Outfit outfit) {
        Object[] cached = MESHES.get(species);
        if (cached == null || !cached[0].equals(outfit)) {
            cached = new Object[]{outfit, OutfitMesh.build(outfit, HeadFit.of(species), HEADS.get(species))};
            MESHES.put(species, cached);
        }
        return (Map<String, float[]>) cached[1];
    }

    /** Moves the pose stack to the head the way the model itself does when drawing. */
    private static boolean toHead(String species, EntityModel model, boolean baby, PoseStack poseStack) {
        if (model instanceof RabbitModel) {
            float scale = baby ? 0.56666666F : 0.6F;
            poseStack.scale(scale, scale, scale);
            if (baby) poseStack.translate(0.0, 1.375, 0.125);
            else poseStack.translate(0.0, 1.0, 0.0);
            ((RabbitModel) model).head.translateAndRotate(poseStack);
            return true;
        }
        if (model instanceof ParrotModel) {
            ((ParrotModel) model).head.translateAndRotate(poseStack);
            return true;
        }
        if (!(model instanceof AgeableListModel)) return false;
        AgeableListModel ageable = (AgeableListModel) model;
        float[] young = BABIES.get(species);
        Iterator<ModelPart> parts = (young != null ? ageable.headParts() : ageable.bodyParts()).iterator();
        if (!parts.hasNext()) return false;
        if (baby && young != null) {
            poseStack.scale(young[0], young[0], young[0]);
            poseStack.translate(0.0, young[1] / 16.0, young[2] / 16.0);
        } else if (baby) {
            poseStack.scale(0.5F, 0.5F, 0.5F);
            poseStack.translate(0.0, 1.5, 0.0);
        }
        ModelPart part = parts.next();
        part.translateAndRotate(poseStack);
        //? if >=1.17 {
        if (species.equals("axolotl")) part.getChild("head").translateAndRotate(poseStack);
        //?}
        return true;
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer consumer, float[] v, int light) {
        for (int i = 0; i < v.length; i += OutfitMesh.VERTEX_FLOATS) {
            consumer.vertex(pose.pose(), v[i], v[i + 1], v[i + 2])
                    .color(255, 255, 255, 255)
                    .uv(v[i + 3], v[i + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    //? if >=1.20.5 {
                    .normal(pose, v[i + 5], v[i + 6], v[i + 7])
                    //?} else {
                    /*.normal(pose.normal(), v[i + 5], v[i + 6], v[i + 7])
                    *///?}
                    .endVertex();
        }
    }
}
