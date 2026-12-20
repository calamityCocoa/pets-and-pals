package io.github.aaronateataco.petsandpals.compat;

import io.github.aaronateataco.petsandpals.PetsInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;

/**
 * ViaFabricPlus: when connected to a 1.8 (protocol 47) or older server, riding pets need
 * a small offset. Renderers ask every frame, so the answer is cached for a second and a
 * failed lookup is logged once instead of every frame.
 */
public class ViaFabricPlusCompat {
    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("viafabricplus");
    private static boolean cached;
    private static long cachedAt = Long.MIN_VALUE;
    private static boolean warned;

    public static boolean isViaFabricPlusPresent() {
        return PRESENT;
    }

    public static boolean shouldUpdateThingy() {
        if (!PRESENT) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - cachedAt < 1000L) {
            return cached;
        }
        cachedAt = now;
        cached = lookUp();
        return cached;
    }

    private static boolean lookUp() {
        try {
            Class<?> viaFabricPlus = Class.forName("com.viaversion.viafabricplus.ViaFabricPlusImpl");
            Object instance = viaFabricPlus.getField("INSTANCE").get(null);
            if (instance == null) return false;
            Object protocolVersion = viaFabricPlus.getMethod("getTargetVersion").invoke(instance);
            if (protocolVersion == null) return false;
            Method getVersionMethod = protocolVersion.getClass().getMethod("getVersion");
            Object raw = getVersionMethod.invoke(protocolVersion);
            if (!(raw instanceof Number)) return false;
            int version = ((Number) raw).intValue();
            return version == 47 || version == 4;
        } catch (Exception e) {
            if (!warned) {
                warned = true;
                PetsInitializer.LOGGER.warn("[Pets&Pals] Couldn't read ViaFabricPlus's target version; old-server riding offsets are off", e);
            }
            return false;
        }
    }
}
