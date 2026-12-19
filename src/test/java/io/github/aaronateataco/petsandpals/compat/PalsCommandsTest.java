package io.github.aaronateataco.petsandpals.compat;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The /pals aliases and the switch for short command names, run on a bare Brigadier dispatcher. */
class PalsCommandsTest {

    private final List<String> calls = new ArrayList<>();
    private final Object source = new Object();

    private LiteralArgumentBuilder<Object> petskin() {
        return LiteralArgumentBuilder.<Object>literal("petskin").then(
                RequiredArgumentBuilder.<Object, String>argument("skin", StringArgumentType.greedyString())
                        .executes(context -> {
                            calls.add("skin " + StringArgumentType.getString(context, "skin"));
                            return 1;
                        }));
    }

    private LiteralArgumentBuilder<Object> pethelp() {
        return LiteralArgumentBuilder.<Object>literal("pethelp").executes(context -> {
            calls.add("help");
            return 1;
        });
    }

    @Test
    void palsAliasRunsTheSameCommand() throws CommandSyntaxException {
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        PalsCommands.register(dispatcher, "skin", petskin(), true);
        dispatcher.execute("pals skin snowy tabby", source);
        dispatcher.execute("petskin red", source);
        assertEquals(List.of("skin snowy tabby", "skin red"), calls);
    }

    @Test
    void commandsWithoutArgumentsGetAnAliasToo() throws CommandSyntaxException {
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        PalsCommands.register(dispatcher, "help", pethelp(), true);
        dispatcher.execute("pals help", source);
        assertEquals(List.of("help"), calls);
    }

    @Test
    void shortNamesCanBeLeftOut() throws CommandSyntaxException {
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        PalsCommands.register(dispatcher, "skin", petskin(), false);
        assertNull(dispatcher.getRoot().getChild("petskin"), "/petskin should be left for the server or Pets Mod");
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("petskin red", source));
        dispatcher.execute("pals skin red", source);
        assertEquals(List.of("skin red"), calls);
    }

    @Test
    void severalCommandsShareOnePalsRoot() throws CommandSyntaxException {
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        PalsCommands.register(dispatcher, "skin", petskin(), true);
        PalsCommands.register(dispatcher, "help", pethelp(), true);
        assertEquals(2, dispatcher.getRoot().getChild("pals").getChildren().size());
        dispatcher.execute("pals help", source);
        dispatcher.execute("pals skin blue", source);
        assertEquals(List.of("help", "skin blue"), calls);
    }

    @Test
    void shortNamesStepAsideForPetsModOrWhenSwitchedOff() {
        assertTrue(PalsCommands.shortNamesEnabled(true, false));
        assertFalse(PalsCommands.shortNamesEnabled(true, true), "Pets Mod owns the short names");
        assertFalse(PalsCommands.shortNamesEnabled(false, false));
        assertFalse(PalsCommands.shortNamesEnabled(false, true));
    }

    @Test
    void onlyOurOwnClassesCountAsOurs() {
        assertTrue(ModCompat.isOwnClassName("io.github.aaronateataco.petsandpals.mob.vanilla.neutral.ClientWolf"));
        assertFalse(ModCompat.isOwnClassName("net.minecraft.world.entity.animal.wolf.Wolf"));
        assertFalse(ModCompat.isOwnClassName("com.example.petsandpalsaddon.Fennec"));
        assertTrue(ModCompat.isOwnClass(PalsCommands.class));
        assertFalse(ModCompat.isOwnClass(String.class));
    }
}
