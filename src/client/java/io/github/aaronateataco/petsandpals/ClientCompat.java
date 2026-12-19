package io.github.aaronateataco.petsandpals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Client calls whose API changes between Minecraft versions.
 * Version branches are picked by Stonecutter (see MULTIVERSION.md).
 */
public final class ClientCompat {
    private ClientCompat() {}

    /** Screen management moved from Minecraft onto Gui in 26.2. */
    public static void setScreen(Minecraft client, Screen screen) {
        //? if >=26.2 {
        client.gui.setScreen(screen);
        //?} else {
        /*client.setScreen(screen);
        *///?}
    }

    public static Screen screen(Minecraft client) {
        //? if >=26.2 {
        return client.gui.screen();
        //?} else {
        /*return client.screen;
        *///?}
    }

    public static void screenshot(Minecraft client) {
        //? if >=26.2 {
        net.minecraft.client.Screenshot.grab(client, false);
        //?} else {
        /*net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), message -> {});
        *///?}
    }

    /** PoseStack.mulPose(Quaternion) became rotate(Quaternion) in 26.3. */
    public static void rotate(com.mojang.blaze3d.vertex.PoseStack poseStack, org.joml.Quaternionf rotation) {
        //? if >=26.3 {
        /*poseStack.rotate(rotation);
        *///?} else {
        poseStack.mulPose(rotation);
        //?}
    }

    /** Entity renderers moved into a client registry in 26.4. */
    public static <T extends net.minecraft.world.entity.Entity> void registerRenderer(
            net.minecraft.world.entity.EntityType<? extends T> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        //? if >=26.4 {
        /*net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                provider);
        *///?} else {
        net.minecraft.client.renderer.entity.EntityRenderers.register(type, provider);
        //?}
    }

    /** Opens a web link. Util.OS.openUri went away in 26.3. */
    public static void openUri(String uri) {
        //? if >=26.3 {
        /*com.mojang.blaze3d.Blaze3D.openUri(java.net.URI.create(uri));
        *///?} else {
        net.minecraft.util.Util.getPlatform().openUri(uri);
        //?}
    }

    /** Swings the player's arm. 26.3 added an explicit swing animation. */
    public static void swing(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        //? if >=26.3 {
        /*player.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        *///?} else {
        player.swing(hand);
        //?}
    }

    /**
     * Vanilla's texture tint for each dye colour (DyeColor.getTextureDiffuseColor,
     * which 26.4 removed). Same values on every version.
     */
    public static int dyeTint(net.minecraft.world.item.DyeColor color) {
        return switch (color) {
            case WHITE -> 0xFFF9FFFE;
            case ORANGE -> 0xFFF9801D;
            case MAGENTA -> 0xFFC74EBD;
            case LIGHT_BLUE -> 0xFF3AB3DA;
            case YELLOW -> 0xFFFED83D;
            case LIME -> 0xFF80C71F;
            case PINK -> 0xFFF38BAA;
            case GRAY -> 0xFF474F52;
            case LIGHT_GRAY -> 0xFF9D9D97;
            case CYAN -> 0xFF169C9C;
            case PURPLE -> 0xFF8932B8;
            case BLUE -> 0xFF3C44AA;
            case BROWN -> 0xFF835432;
            case GREEN -> 0xFF5E7C16;
            case RED -> 0xFFB02E26;
            case BLACK -> 0xFF1D1D21;
        };
    }
}
