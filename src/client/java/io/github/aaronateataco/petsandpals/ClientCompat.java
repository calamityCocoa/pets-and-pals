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
}
