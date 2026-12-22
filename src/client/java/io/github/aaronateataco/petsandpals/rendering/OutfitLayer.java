package io.github.aaronateataco.petsandpals.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.OutfitMesh;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Draws a pet's hat and neckwear, fitted to whatever its model uses as a head. */
public class OutfitLayer<U extends LivingEntityRenderState, K extends EntityModel<? super U>> extends RenderLayer<U, K> {

    /** What a state's pet wears. */
    public static final class Worn {
        final Outfit outfit;
        final HeadFit fit;

        public Worn(Outfit outfit, HeadFit fit) {
            this.outfit = outfit;
            this.fit = fit;
        }
    }

    private final Function<U, Worn> worn;
    /** The parts from the model's root down to the head, and the head's box. */
    private List<ModelPart> chain;
    private HeadFit.Head head;
    private Worn builtFor;
    private Map<String, float[]> mesh;

    public OutfitLayer(RenderLayerParent<U, K> renderer, Function<U, Worn> worn) {
        super(renderer);
        this.worn = worn;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, U state, float yRot, float xRot) {
        Worn wearing = this.worn.apply(state);
        if (wearing == null || state.isInvisible) return;
        K model = this.getParentModel();
        if (this.chain == null) this.findHead(model.root());
        if (this.head == null) return;
        if (this.builtFor == null || this.builtFor.fit != wearing.fit || !this.builtFor.outfit.equals(wearing.outfit)) {
            this.mesh = OutfitMesh.build(wearing.outfit, wearing.fit, this.head);
            this.builtFor = wearing;
        }
        // the model is shared by every pet of this kind, so pose it for this one first
        model.setupAnim(state);
        poseStack.pushPose();
        for (ModelPart part : this.chain) part.translateAndRotate(poseStack);
        for (Map.Entry<String, float[]> e : this.mesh.entrySet()) {
            Identifier texture = Identifier.withDefaultNamespace("textures/block/" + e.getKey() + ".png");
            //? if >=26.1 {
            RenderType type = RenderTypes.entityCutout(texture);
            //?} else {
            /*RenderType type = RenderTypes.entityCutoutNoCull(texture);
            *///?}
            float[] vertices = e.getValue();
            collector.submitCustomGeometry(poseStack, type, (pose, consumer) -> emit(pose, consumer, vertices, light));
        }
        poseStack.popPose();
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer consumer, float[] v, int light) {
        for (int i = 0; i < v.length; i += OutfitMesh.VERTEX_FLOATS) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2])
                    .setColor(255, 255, 255, 255)
                    .setUv(v[i + 3], v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    /** The head is the biggest box in or under a part called "head"; a bee has none, so its body does. */
    private void findHead(ModelPart root) {
        this.chain = new ArrayList<>();
        Object[] best = {null, null};
        float[] bestSize = {0.0F, 0.0F};
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            boolean isHead = path.contains("/head");
            if (!isHead && !path.endsWith("/body")) return;
            int kind = isHead ? 0 : 1;
            float size = (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
            if (size <= bestSize[kind]) return;
            bestSize[kind] = size;
            best[kind] = new Object[]{path, new HeadFit.Head(cube.minX, cube.minY, cube.minZ, cube.maxX, cube.maxY, cube.maxZ)};
        });
        Object[] found = (Object[]) (best[0] != null ? best[0] : best[1]);
        if (found == null) return;
        ModelPart part = root;
        this.chain.add(part);
        for (String name : ((String) found[0]).split("/")) {
            if (name.isEmpty()) continue;
            part = part.getChild(name);
            this.chain.add(part);
        }
        this.head = (HeadFit.Head) found[1];
        io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER.debug("[Pets&Pals] Outfits for {} sit on {} ({}..{}, {}..{}, {}..{})",
                this.getParentModel().getClass().getSimpleName(), found[0], this.head.x0, this.head.x1,
                this.head.y0, this.head.y1, this.head.z0, this.head.z1);
    }
}
