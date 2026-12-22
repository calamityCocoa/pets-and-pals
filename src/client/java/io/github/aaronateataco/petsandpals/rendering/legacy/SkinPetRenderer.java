package io.github.aaronateataco.petsandpals.rendering.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.rendering.BodyPose;
import io.github.aaronateataco.petsandpals.rendering.CameraClearance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renderer for every built-in pet on versions before render states (1.21.2). Instead of a
 * hand-written model per mob, each pet keeps a "skin": a copy of the real vanilla mob that
 * is never added to the world. Every frame the skin is moved and posed like the pet, then
 * drawn by the game's own renderer for that mob, so animations and textures come for free.
 */
public class SkinPetRenderer extends EntityRenderer<AbstractPet> {

    /** Mobs a pet is named after that this Minecraft version doesn't have yet. */
    private static final Map<String, String> STAND_INS = Map.ofEntries(
            Map.entry("happy_ghast", "ghast"), Map.entry("copper_golem", "iron_golem"),
            Map.entry("creaking", "stray"), Map.entry("nautilus", "squid"),
            Map.entry("parched", "husk"), Map.entry("sulphur_cube", "slime"),
            Map.entry("armadillo", "rabbit"), Map.entry("breeze", "blaze"),
            Map.entry("bogged", "skeleton"), Map.entry("allay", "vex"),
            Map.entry("frog", "rabbit"), Map.entry("tadpole", "cod"),
            Map.entry("warden", "iron_golem"), Map.entry("camel", "llama"),
            Map.entry("sniffer", "panda"), Map.entry("axolotl", "tropical_fish"),
            Map.entry("goat", "sheep"), Map.entry("glow_squid", "squid"));

    /** Pet ids whose vanilla name has an underscore (or a typo) the id leaves out. */
    private static final Map<String, String> SPELLINGS = Map.ofEntries(
            Map.entry("cavespider", "cave_spider"), Map.entry("elderguardian", "elder_guardian"),
            Map.entry("enderdragon", "ender_dragon"), Map.entry("irongolem", "iron_golem"),
            Map.entry("magmacube", "magma_cube"), Map.entry("polarbear", "polar_bear"),
            Map.entry("snowgolem", "snow_golem"), Map.entry("tropicalfish", "tropical_fish"),
            Map.entry("wanderingtrader", "wandering_trader"), Map.entry("wandeinrgtrader", "wandering_trader"),
            Map.entry("witherskeleton", "wither_skeleton"), Map.entry("zombievillager", "zombie_villager"),
            Map.entry("happyghast", "happy_ghast"), Map.entry("coppergolem", "copper_golem"));

    private static final Map<AbstractPet, LivingEntity> SKINS = new WeakHashMap<>();
    private static final Map<AbstractPet, Integer> LAST_TICK = new WeakHashMap<>();

    public SkinPetRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    /** The vanilla mob type a pet looks like, or null if there is none. */
    static EntityType<?> vanillaTypeFor(AbstractPet pet) {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath();
        if (path.startsWith("client")) path = path.substring("client".length());
        path = SPELLINGS.getOrDefault(path, path);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(path)).orElse(null);
        if (type == null && STAND_INS.containsKey(path)) {
            type = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(STAND_INS.get(path))).orElse(null);
        }
        return type;
    }

    /** The look-alike for a pet whose own mob this version lacks or has switched off. */
    static EntityType<?> standInFor(AbstractPet pet) {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath();
        if (path.startsWith("client")) path = path.substring("client".length());
        path = SPELLINGS.getOrDefault(path, path);
        String standIn = STAND_INS.get(path);
        return standIn == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(standIn)).orElse(null);
    }

    private static LivingEntity skinFor(AbstractPet pet) {
        LivingEntity skin = SKINS.get(pet);
        // some skins are a different vanilla mob (zombie horse, glow squid)
        EntityType<?> swap = LegacySkins.swapType(BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath());
        if (skin != null && skin.level() == pet.level() && (swap == null || skin.getType() == swap)
                && (swap != null || skin.getType() == vanillaTypeFor(pet) || skin.getType() == standInFor(pet))) return skin;
        EntityType<?> type = swap != null ? swap : vanillaTypeFor(pet);
        if (type == null) return null;
        try {
            Entity created = type.create(pet.level());
            // mobs that exist only behind an experimental toggle (camel in 1.19.4, breeze in
            // 1.20.6) can't be created: use the stand-in then (found by the self-test)
            if (created == null) {
                EntityType<?> standIn = standInFor(pet);
                if (standIn != null) created = standIn.create(pet.level());
            }
            if (!(created instanceof LivingEntity living)) return null;
            living.setSilent(true);
            living.setNoGravity(true);
            SKINS.put(pet, living);
            return living;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Moves and poses the skin exactly like the pet. */
    private static void copyPose(AbstractPet pet, LivingEntity skin) {
        skin.setPos(pet.getX(), pet.getY(), pet.getZ());
        skin.xo = pet.xo;
        skin.yo = pet.yo;
        skin.zo = pet.zo;
        skin.xOld = pet.xOld;
        skin.yOld = pet.yOld;
        skin.zOld = pet.zOld;
        skin.setYRot(pet.getYRot());
        skin.yRotO = pet.yRotO;
        skin.setXRot(pet.getXRot());
        skin.xRotO = pet.xRotO;
        skin.yBodyRot = pet.yBodyRot;
        skin.yBodyRotO = pet.yBodyRotO;
        skin.yHeadRot = pet.yHeadRot;
        skin.yHeadRotO = pet.yHeadRotO;
        skin.setOnGround(pet.onGround());
        skin.setInvisible(pet.isInvisible());
        skin.setPose(pet.getPose());
        skin.setCustomName(pet.getCustomName());
        skin.setCustomNameVisible(pet.isCustomNameVisible());
        if (skin instanceof Mob mob) mob.setBaby(pet.isBaby() || AbstractPet.babyMode.getAsBoolean());
        if (skin instanceof TamableAnimal tame) tame.setInSittingPose(pet.isInSittingPose());
        // stand-ins (a sheep standing in for a goat) keep their default look
        if (skin.getType() != standInFor(pet)) LegacySkins.apply(skin);
        // walk cycle: advance once per game tick by the pet's own stride
        Integer last = LAST_TICK.get(pet);
        if (last == null || last != pet.tickCount) {
            LAST_TICK.put(pet, pet.tickCount);
            skin.tickCount = pet.tickCount;
            //? if >=1.19.4 {
            skin.walkAnimation.update(pet.walkAnimation.speed(), 1.0F);
            //?} else {
            /*skin.animationSpeedOld = pet.animationSpeedOld;
            skin.animationSpeed = pet.animationSpeed;
            skin.animationPosition = pet.animationPosition;
            *///?}
        }
    }

    @Override
    public void render(AbstractPet pet, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        LivingEntity skin = skinFor(pet);
        if (skin == null) return;
        copyPose(pet, skin);
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(skin);
        float scale = pet.renderScale();
        poseStack.pushPose();
        if (scale != 1.0F) poseStack.scale(scale, scale, scale);
        // body language works in the pet's own directions: turn to face its way, pose, turn back
        float bodyYaw = net.minecraft.util.Mth.rotLerp(partialTick, pet.yBodyRotO, pet.yBodyRot);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - bodyYaw));
        BodyPose.of(pet, partialTick).apply(poseStack);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(bodyYaw - 180.0F));
        // the vanilla renderer draws the name tag too: don't let it tumble along in a flip
        if (pet.body().isFlipping()) skin.setCustomNameVisible(false);
        // a stand-in (a tropical fish for an axolotl) has a different head, so it goes without
        if (skin.getType() != standInFor(pet)) LegacyOutfitLayer.begin(renderer, pet);
        try {
            renderer.render(skin, yaw, partialTick, poseStack, buffers, light);
        } finally {
            LegacyOutfitLayer.end();
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(AbstractPet pet, Frustum frustum, double camX, double camY, double camZ) {
        if (CameraClearance.hideFor(pet, camX, camY, camZ)) return false;
        return super.shouldRender(pet, frustum, camX, camY, camZ);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractPet pet) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
