package io.github.aaronateataco.petsandpals.compat;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * Registers each Pets&Pals command twice: once under {@code /pals} (for example
 * {@code /pals skin}), which no server or other mod uses, and once under its short name
 * (for example {@code /petskin}).
 *
 * <p>Client commands hide server commands of the same name, and many servers run pet plugins
 * with their own {@code /pet} or {@code /petname}. So the short names can be switched off
 * (the "Short command names" box in Advanced settings, or {@code /pals shortnames}), and they're left out on their
 * own when Pets Mod is installed, since it uses the same names. {@code /pals} always works.
 */
public final class PalsCommands {

    public static final String ROOT = "pals";

    private PalsCommands() {}

    /** Registers {@code /pals shortnames <on|off>}; takes effect the next time you join a world or server. */
    public static void registerShortNamesToggle() {
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal(ROOT).then(ClientCommands.literal("shortnames")
                        .then(ClientCommands.literal("on").executes(context -> setShortNames(context.getSource(), true)))
                        .then(ClientCommands.literal("off").executes(context -> setShortNames(context.getSource(), false))))));
    }

    private static int setShortNames(FabricClientCommandSource source, boolean on) {
        CONFIG.shortCommands = on;
        me.shedaniel.autoconfig.AutoConfig.getConfigHolder(io.github.aaronateataco.petsandpals.PetsConfig.class).save();
        source.sendFeedback(Component.literal(on
                ? "§b[Pets&Pals] §aShort command names (/pet, /petskin, ...) come back next time you join a world or server."
                : "§b[Pets&Pals] §aShort command names are off from the next time you join; use /pals for everything."));
        if (on && ModCompat.isPetsModLoaded()) {
            source.sendFeedback(Component.literal("§b[Pets&Pals] §ePets Mod is installed, so the short names stay with it."));
        }
        return 1;
    }

    /** Whether the short names ({@code /pet}, {@code /petskin}, ...) should be registered. */
    public static boolean shortNamesEnabled(boolean configOn, boolean petsModLoaded) {
        return configOn && !petsModLoaded;
    }

    /** Registers {@code command} as {@code /pals <palsName>}, and under its own name if short names are on. */
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, String palsName,
                                LiteralArgumentBuilder<FabricClientCommandSource> command) {
        boolean configOn = CONFIG == null || CONFIG.shortCommands == null || CONFIG.shortCommands;
        register(dispatcher, palsName, command, shortNamesEnabled(configOn, ModCompat.isPetsModLoaded()));
    }

    /** The logic behind {@link #register(CommandDispatcher, String, LiteralArgumentBuilder)}, with the choice made. */
    public static <S> void register(CommandDispatcher<S> dispatcher, String palsName,
                                    LiteralArgumentBuilder<S> command, boolean withShortName) {
        LiteralArgumentBuilder<S> sub = LiteralArgumentBuilder.<S>literal(palsName);
        for (CommandNode<S> child : command.getArguments()) {
            sub.then(child);
        }
        if (command.getCommand() != null) {
            sub.executes(command.getCommand());
        }
        dispatcher.register(LiteralArgumentBuilder.<S>literal(ROOT).then(sub));
        if (withShortName) {
            dispatcher.register(command);
        }
    }
}
