package io.github.aaronateataco.petsandpals.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Adds the Dreams Menu hook only when it can do something: Dreams Menu is installed and this
 * Minecraft version has render states. The mixin isn't listed in its config file, because
 * versions before that don't contain it at all.
 */
public class DreamsMenuMixinPlugin implements IMixinConfigPlugin {

    @Override
    public List<String> getMixins() {
        //? if <1.21.2 {
        /*return Collections.emptyList();
        *///?} else if neoforge {
        /*// NeoForge's mod list isn't ready this early. The config isn't required, so without
        // Dreams Menu the mixin simply finds no target.
        return java.util.Arrays.asList("MenuSceneMixin", "MenuFxMixin", "MenuAnimalsMixin", "MenuSfxMixin", "MenuModelMixin");
        *///?} else {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dreamsmenu")
                ? java.util.Arrays.asList("MenuSceneMixin", "MenuFxMixin", "MenuAnimalsMixin", "MenuSfxMixin", "MenuModelMixin") : Collections.<String>emptyList();
        //?}
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
