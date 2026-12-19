package io.github.aaronateataco.petsandpals.compat;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsConfig;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import me.shedaniel.autoconfig.AutoConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * Plays nicely with real pets: your tamed wolves and cats, and pets from other mods
 * (Mochi Pets and the like) that are real, server-side, owned mobs.
 *
 * <p>Two modes, picked with {@code /petcompanions}:
 * <ul>
 *   <li><b>greet</b> (default): when one of your real pets comes close, your Pets&Pals
 *   pet turns to look at it and shows a few hearts, once a minute per real pet.</li>
 *   <li><b>stepaside</b>: your Pets&Pals pet steps out while a real pet of yours is
 *   nearby, so the two never crowd you, and comes back once it's gone.</li>
 * </ul>
 * Works with any mod whose pets use the game's own ownership ({@link OwnableEntity}),
 * which is how tamed mobs from almost every pet mod are built. Nothing is sent anywhere:
 * the game already tells your client who owns which mob.
 */
public final class RealPetCompanions {

    private static final double GREET_RANGE = 6.0;
    private static final double STEP_ASIDE_RANGE = 16.0;
    private static final long GREET_COOLDOWN_MS = 60_000L;

    private static final Map<UUID, Long> lastGreeted = new HashMap<>();
    private static boolean steppedAside = false;
    private static @Nullable LivingEntity lookTarget;
    private static int lookTicks = 0;

    private RealPetCompanions() {}

    /** True while the Pets&Pals pet should stay put away because a real pet is near. */
    public static boolean isSteppedAside() {
        return steppedAside;
    }

    /** Your own real, owned pets near you. Pets&Pals' own entities never count. */
    public static List<LivingEntity> nearbyRealPets(Player player, double range) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), entity -> {
            // The server only hands out positive ids; zero or negative ids are client-only
            // entities (other client-side pet mods, the mimic skins), which aren't real pets.
            if (entity.getId() <= 0) return false;
            if (entity instanceof AbstractPet || !(entity instanceof OwnableEntity ownable) || !entity.isAlive()) {
                return false;
            }
            try {
                return ownable.getOwner() == player;
            } catch (RuntimeException e) {
                return false; // a modded owner lookup that only works on the server
            }
        });
    }

    /** Called every tick from Central's tick watcher. */
    public static void tick(Minecraft client, int tickCount) {
        Player player = client.player;
        if (player == null || client.level == null) {
            steppedAside = false;
            return;
        }
        // keep turning toward the pet being greeted for a moment
        if (lookTicks > 0 && lookTarget != null) {
            lookTicks--;
            Mob pet = activePet();
            if (pet != null && !lookTarget.isRemoved()) {
                pet.getLookControl().setLookAt(lookTarget, 30.0F, 30.0F);
            }
        }
        if (tickCount % 10 != 0) return;

        boolean stepAside = "stepaside".equals(CONFIG.realPetMode);
        if (stepAside) {
            // hysteresis: a real pet pacing right at the edge made the pet flicker in and out,
            // so it steps aside within the range but only comes back once they're further off
            double range = steppedAside ? STEP_ASIDE_RANGE + 4 : STEP_ASIDE_RANGE;
            boolean near = !nearbyRealPets(player, range).isEmpty();
            if (near) {
                steppedAside = true;
                // also catches a pet summoned by hand (Menagerie, /petspecies) meanwhile
                if (!Central.summonedEntity.isEmpty()) {
                    Central.despawnPet();
                    Central.summonedEntity.clear();
                }
            } else {
                // the tick watcher summons the pet again on its own once this is false
                steppedAside = false;
            }
            return;
        }
        steppedAside = false;

        Mob pet = activePet();
        if (pet == null) return;
        long now = System.currentTimeMillis();
        for (LivingEntity real : nearbyRealPets(player, GREET_RANGE)) {
            Long last = lastGreeted.get(real.getUUID());
            if (last != null && now - last < GREET_COOLDOWN_MS) continue;
            lastGreeted.put(real.getUUID(), now);
            lookTarget = real;
            lookTicks = 40;
            for (int i = 0; i < 3; i++) {
                client.level.addParticle(ParticleTypes.HEART,
                        pet.getX() + (pet.getRandom().nextDouble() - 0.5) * pet.getBbWidth(),
                        pet.getY() + pet.getBbHeight() + 0.3,
                        pet.getZ() + (pet.getRandom().nextDouble() - 0.5) * pet.getBbWidth(),
                        0.0, 0.05, 0.0);
            }
            break; // one greeting at a time
        }
        lastGreeted.values().removeIf(time -> now - time > GREET_COOLDOWN_MS * 5);
    }

    private static @Nullable Mob activePet() {
        for (Entity entity : Central.summonedEntity) {
            if (entity instanceof Mob mob && !mob.isRemoved()) return mob;
        }
        return null;
    }

    /** Flips between "greet" and "stepaside" and saves; used by the Menagerie's button. */
    public static void toggleMode() {
        CONFIG.realPetMode = "stepaside".equals(CONFIG.realPetMode) ? "greet" : "stepaside";
        AutoConfig.getConfigHolder(PetsConfig.class).save();
    }

    /** Registers {@code /petcompanions <greet|stepaside>}. */
    public static void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> PalsCommands.register(dispatcher, "companions",
                ClientCommands.literal("petcompanions").then(ClientCommands.argument("mode", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(new String[]{"greet", "stepaside"}, builder))
                        .executes(context -> {
                            String mode = StringArgumentType.getString(context, "mode");
                            if (!mode.equals("greet") && !mode.equals("stepaside")) {
                                context.getSource().sendFeedback(Component.literal(
                                        "§b[Pets&Pals] §cUse \"greet\" or \"stepaside\"."));
                                return 0;
                            }
                            CONFIG.realPetMode = mode;
                            AutoConfig.getConfigHolder(PetsConfig.class).save();
                            context.getSource().sendFeedback(Component.literal(mode.equals("greet")
                                    ? "§b[Pets&Pals] §aYour pet will say hi to your real pets when they're close."
                                    : "§b[Pets&Pals] §aYour pet will step aside while one of your real pets is nearby."));
                            return 1;
                        }))));
    }
}
