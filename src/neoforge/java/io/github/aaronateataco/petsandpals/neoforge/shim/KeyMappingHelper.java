package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Collects key mappings for NeoForge's RegisterKeyMappingsEvent (or adds them late, if it has passed). */
public final class KeyMappingHelper {
    public static final List<KeyMapping> PENDING = new ArrayList<>();
    public static boolean eventFired;

    public static KeyMapping registerKeyMapping(KeyMapping mapping) {
        if (!eventFired) {
            PENDING.add(mapping);
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                KeyMapping[] all = Arrays.copyOf(mc.options.keyMappings, mc.options.keyMappings.length + 1);
                all[all.length - 1] = mapping;
                mc.options.keyMappings = all;
            }
        }
        return mapping;
    }
}
