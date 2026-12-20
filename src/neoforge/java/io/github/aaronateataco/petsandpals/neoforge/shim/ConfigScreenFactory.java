package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.gui.screens.Screen;

/** Mod Menu's screen factory shape; NeoForge's mod list gets it through IConfigScreenFactory. */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
