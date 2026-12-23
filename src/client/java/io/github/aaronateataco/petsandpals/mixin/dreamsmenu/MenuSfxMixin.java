package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A pet in the wolf's place doesn't yelp like a wolf. */
@Mixin(targets = "dreamsmenu.audio.MenuSfx", remap = false)
public abstract class MenuSfxMixin {

    @Inject(method = "event", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void petsandpals$voice(SoundEvent sound, String name, float volume, float pitch, double x, double y, double z,
                                          CallbackInfoReturnable<Boolean> cir) {
        Boolean played = TitlePet.voice(sound, name, volume, pitch, x, y, z);
        if (played != null) cir.setReturnValue(played);
    }
}
