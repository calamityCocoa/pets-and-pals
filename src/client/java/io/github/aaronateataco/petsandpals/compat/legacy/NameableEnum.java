package io.github.aaronateataco.petsandpals.compat.legacy;

import net.minecraft.network.chat.Component;

/** Stand-in for YACL's NameableEnum on versions without YACL (before 1.19.4). */
public interface NameableEnum {
    Component getDisplayName();
}
