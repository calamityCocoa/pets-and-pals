package io.github.aaronateataco.petsandpals;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu entry point. The Menagerie is the mod's front door; "Advanced settings" is the
 * YACL screen ({@link YaclConfigScreen}) where YACL exists (1.19.4+), and Cloth Config's
 * generated screen on older versions.
 */
public class PetsConfigScreen implements ModMenuApi {

    private static final PetsConfigScreen INSTANCE = new PetsConfigScreen();

    public static PetsConfigScreen getInstance() {
        return INSTANCE;
    }

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return io.github.aaronateataco.petsandpals.gui.MenagerieScreen::new;
    }

    public ConfigScreenFactory<?> getAdvancedConfigScreenFactory() {
        //? if >=1.19.4 {
        return YaclConfigScreen.getInstance().getAdvancedConfigScreenFactory();
        //?} else {
        /*return parent -> me.shedaniel.autoconfig.AutoConfig.getConfigScreen(PetsConfig.class, parent).get();
        *///?}
    }
}
