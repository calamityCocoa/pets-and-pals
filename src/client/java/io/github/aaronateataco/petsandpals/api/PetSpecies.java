package io.github.aaronateataco.petsandpals.api;

import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * One pet species that an addon adds to Pets&Pals. Build one with {@link #builder(String)}
 * and hand it to {@link PetsAndPalsApi#registerSpecies(PetSpecies)}.
 *
 * <p>The species id is namespaced ({@code "myaddon:fennec_fox"}) so two addons can never
 * clash with each other or with a built-in pet. Names and skins the player picks are stored
 * under this id in the config, so keep it stable between releases of your addon.
 *
 * @since 0.35.0
 */
public final class PetSpecies {

    /** Where a pet lives, matching the Menagerie's Land / Sky / Sea tabs. */
    public enum Habitat { LAND, SKY, SEA }

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private final String id;
    private final Component displayName;
    private final Function<ClientLevel, ? extends AbstractPet> factory;
    private final List<String> skins;
    private final Habitat habitat;
    private final @Nullable String defaultName;

    private PetSpecies(Builder builder) {
        this.id = builder.id;
        this.displayName = builder.displayName != null
                ? builder.displayName
                : Component.literal(prettify(builder.id.substring(builder.id.indexOf(':') + 1)));
        this.factory = Objects.requireNonNull(builder.factory, "PetSpecies " + builder.id + " has no factory");
        this.skins = List.copyOf(builder.skins);
        this.habitat = builder.habitat;
        this.defaultName = builder.defaultName;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    /** The namespaced id, e.g. {@code "myaddon:fennec_fox"}. */
    public String id() { return id; }

    /** The name shown to players in commands and menus. */
    public Component displayName() { return displayName; }

    /** The skins a player can pick with {@code /petskin}. Empty if the species has one look. */
    public List<String> skins() { return skins; }

    public Habitat habitat() { return habitat; }

    /** The name a fresh pet of this species gets before the player names it, or null for none. */
    public @Nullable String defaultName() { return defaultName; }

    /** Builds a new, not yet spawned pet in {@code level}. Pets&Pals spawns and tames it. */
    public AbstractPet create(ClientLevel level) {
        return factory.apply(level);
    }

    /** What a player types after {@code /petspecies}: the path part, with spaces for underscores. */
    public String commandName() {
        return id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    private static String prettify(String path) {
        String spaced = path.replace('_', ' ');
        return spaced.isEmpty() ? spaced : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    public static final class Builder {
        private final String id;
        private @Nullable Component displayName;
        private @Nullable Function<ClientLevel, ? extends AbstractPet> factory;
        private List<String> skins = List.of();
        private Habitat habitat = Habitat.LAND;
        private @Nullable String defaultName;

        private Builder(String id) {
            if (id == null || !ID_PATTERN.matcher(id).matches()) {
                throw new IllegalArgumentException("Pet species id must look like \"namespace:path\" in lowercase, got: " + id);
            }
            if (id.startsWith("pets-and-pals:")) {
                throw new IllegalArgumentException("The pets-and-pals namespace is reserved for built-in pets: " + id);
            }
            this.id = id;
        }

        /** Required: makes a new pet in the given level, e.g. {@code level -> new MyFox(MY_FOX_TYPE, level)}. */
        public Builder factory(Function<ClientLevel, ? extends AbstractPet> factory) {
            this.factory = factory;
            return this;
        }

        public Builder displayName(Component displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder skins(String... skins) {
            this.skins = List.of(skins);
            return this;
        }

        public Builder skins(List<String> skins) {
            this.skins = List.copyOf(skins);
            return this;
        }

        public Builder habitat(Habitat habitat) {
            this.habitat = Objects.requireNonNull(habitat);
            return this;
        }

        public Builder defaultName(String defaultName) {
            this.defaultName = defaultName;
            return this;
        }

        public PetSpecies build() {
            return new PetSpecies(this);
        }
    }
}
