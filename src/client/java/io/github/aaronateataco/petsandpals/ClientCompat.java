package io.github.aaronateataco.petsandpals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Client calls whose API changes between Minecraft versions.
 * Version branches are picked by Stonecutter (see MULTIVERSION.md).
 */
public final class ClientCompat {

    /**
     * The left mouse button's number in a click event. GLFW calls it 0, but from 26.3 the
     * game's MouseButtonInfo counts from 1 (vanilla widgets test {@code button() == 1}).
     */
    //? if >=26.3 {
    /*public static final int LEFT_MOUSE = 1;
    *///?} else {
    public static final int LEFT_MOUSE = 0;
    //?}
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
        //?} else if >=1.17 {
        /*net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), message -> {});
        *///?} else {
        /*net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getWindow().getWidth(), client.getWindow().getHeight(), client.getMainRenderTarget(), message -> {});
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
        //? if >=26.4 && neoforge {
        /*// NeoForge keeps that registry frozen outside its own RegisterEvent
        io.github.aaronateataco.petsandpals.neoforge.shim.EntityRendererRegistry.register(type, provider);
        *///?} else if >=26.4 {
        /*net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                provider);
        *///?} else if >=1.21.2 {
        net.minecraft.client.renderer.entity.EntityRenderers.register(type, provider);
        //?} else if >=1.17 {
        /*net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type, provider);
        *///?} else {
        /*net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(type,
                (dispatcher, context) -> provider.create(new io.github.aaronateataco.petsandpals.compat.legacy116.EntityRendererProvider.Context(dispatcher)));
        *///?}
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

    /**
     * Brigadier suggestions for a fixed list, matching vanilla's rules (prefix of the
     * whole word or of any part after '_', '.', '/' or ' '). Kept here because
     * SharedSuggestionProvider moved in 26.4.
     */
    public static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            Iterable<String> candidates, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase(java.util.Locale.ROOT);
        for (String candidate : candidates) {
            if (matchesSubStr(input, candidate.toLowerCase(java.util.Locale.ROOT))) builder.suggest(candidate);
        }
        return builder.buildFuture();
    }

    public static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            String[] candidates, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        return suggest(java.util.Arrays.asList(candidates), builder);
    }

    public static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            java.util.stream.Stream<String> candidates, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        return suggest(candidates::iterator, builder);
    }

    static boolean matchesSubStr(String input, String candidate) {
        for (int i = 0; !candidate.startsWith(input, i); i++) {
            int next = -1;
            for (char c : new char[]{'_', '.', '/', ' '}) {
                int at = candidate.indexOf(c, i);
                if (at >= 0 && (next < 0 || at < next)) next = at;
            }
            if (next < 0) return false;
            i = next;
        }
        return true;
    }

    /** Whether a widget is shown; the field became private in 26.4. */
    public static boolean isVisible(net.minecraft.client.gui.components.AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }

    /** AbstractWidget.visible became private (isVisible/setVisible) in 26.4. */
    public static void setVisible(net.minecraft.client.gui.components.AbstractWidget widget, boolean visible) {
        //? if >=26.4 {
        /*widget.setVisible(visible);
        *///?} else {
        widget.visible = visible;
        //?}
    }

    /** Draws an entity in a GUI box, turning to follow the mouse. Moved to EntityPortraitWidget in 26.4. */
    public static void entityInInventory(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1,
                                         int scale, float yOffset, float mouseX, float mouseY,
                                         net.minecraft.world.entity.LivingEntity entity) {
        //? if >=26.4 {
        /*net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                graphics, x0, y0, x1, y1, (float) scale, yOffset, entity);
        *///?} else if >=26.1 {
        net.minecraft.client.gui.screens.inventory.InventoryScreen.extractEntityInInventoryFollowsMouse(
                graphics, x0, y0, x1, y1, scale, yOffset, mouseX, mouseY, entity);
        //?} else if >=1.20.2 {
        /*net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(
                graphics, x0, y0, x1, y1, scale, yOffset, mouseX, mouseY, entity);
        *///?} else if >=1.19.4 {
        /*// before 1.20.2 the entity is placed by its feet point, and looks at a mouse offset
        int x = (x0 + x1) / 2;
        int y = y1 - (int) ((y1 - y0) * 0.1F) - (int) (yOffset * scale);
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(
                graphics.pose(), x, y, scale, x - mouseX, y - (y1 - y0) / 2.0F - mouseY, entity);
        *///?} else {
        /*int x = (x0 + x1) / 2;
        int y = y1 - (int) ((y1 - y0) * 0.1F) - (int) (yOffset * scale);
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(
                x, y, scale, x - mouseX, y - (y1 - y0) / 2.0F - mouseY, entity);
        *///?}
    }

    /** The golden dandelion item arrived in 26.1; older versions show a plain dandelion. */
    public static final net.minecraft.world.item.Item GOLDEN_DANDELION =
            //? if >=26.1 {
            net.minecraft.world.item.Items.GOLDEN_DANDELION;
            //?} else {
            /*net.minecraft.world.item.Items.DANDELION;
            *///?}

    /** Shows a chat line to the player. Before 26.1 LocalPlayer had no sendSystemMessage. */
    public static void tell(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component message) {
        //? if >=26.1 {
        player.sendSystemMessage(message);
        //?} else {
        /*player.displayClientMessage(message, false);
        *///?}
    }
}
