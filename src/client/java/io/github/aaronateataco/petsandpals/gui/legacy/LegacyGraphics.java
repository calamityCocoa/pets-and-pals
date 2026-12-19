package io.github.aaronateataco.petsandpals.gui.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Minecraft before 1.20 had no GuiGraphics: menus drew through a PoseStack and GuiComponent's
 * static helpers. This adapter offers the few GuiGraphics calls the Pets&Pals menus use, so the
 * menus keep one codebase (Stonecutter swaps GuiGraphics for this class on those versions).
 */
public final class LegacyGraphics {
    private final PoseStack pose;

    public LegacyGraphics(PoseStack pose) {
        this.pose = pose;
    }

    public PoseStack pose() {
        return this.pose;
    }

    /** Text with a drop shadow, like GuiGraphics.drawString. */
    public int drawString(Font font, Component text, int x, int y, int color) {
        return font.drawShadow(this.pose, text, x, y, color);
    }

    /** Text with or without a drop shadow, like GuiGraphics.drawString(..., dropShadow). */
    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(this.pose, text, x, y, color) : font.draw(this.pose, text, x, y, color);
    }

    public int drawString(Font font, String text, int x, int y, int color) {
        return font.drawShadow(this.pose, text, x, y, color);
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        GuiComponent.fill(this.pose, x0, y0, x1, y1, color);
    }

    /** A one-pixel frame around the box at (x, y) of the given size. */
    public void renderOutline(int x, int y, int width, int height, int color) {
        this.fill(x, y, x + width, y + 1, color);
        this.fill(x, y + height - 1, x + width, y + height, color);
        this.fill(x, y + 1, x + 1, y + height - 1, color);
        this.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        //? if >=1.19.4 {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(this.pose, stack, x, y);
        //?} else {
        /*Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
        *///?}
    }
}
