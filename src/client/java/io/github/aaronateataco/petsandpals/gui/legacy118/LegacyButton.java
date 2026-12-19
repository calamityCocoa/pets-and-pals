package io.github.aaronateataco.petsandpals.gui.legacy118;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Button.builder and Tooltip arrived in 1.19.3. On older versions Stonecutter points the menus'
 * {@code Button.builder(...)} and {@code Tooltip.create(...)} calls here instead.
 */
public final class LegacyButton {
    private LegacyButton() {}

    public static Builder builder(Component message, Button.OnPress onPress) {
        return new Builder(message, onPress);
    }

    /** A tooltip's text; only buttons made through {@link Builder#tooltip} show it. */
    public static Component tooltip(Component text) {
        return text;
    }

    /** Widgets had no tooltip setter before 1.19.3; the hint is simply not shown there. */
    public static void setTooltip(AbstractWidget widget, Component tooltip) {
    }

    public static final class Builder {
        private final Component message;
        private final Button.OnPress onPress;
        private int x, y, width = 150, height = 20;
        private Component tooltip;

        private Builder(Component message, Button.OnPress onPress) {
            this.message = message;
            this.onPress = onPress;
        }

        public Builder bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder pos(int x, int y) {
            this.x = x;
            this.y = y;
            return this;
        }

        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder width(int width) {
            this.width = width;
            return this;
        }

        public Builder tooltip(Component tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public Button build() {
            if (this.tooltip == null) {
                return new Button(this.x, this.y, this.width, this.height, this.message, this.onPress);
            }
            Component text = this.tooltip;
            return new Button(this.x, this.y, this.width, this.height, this.message, this.onPress,
                    (button, poseStack, mouseX, mouseY) -> {
                        var screen = Minecraft.getInstance().screen;
                        if (screen != null) screen.renderTooltip(poseStack, text, mouseX, mouseY);
                    });
        }
    }
}
