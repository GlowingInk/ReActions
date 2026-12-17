package fun.reactions.model.activators.type;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.naming.Named;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Describes a registered activator type, handling instantiation and activator lifecycle hooks.
 */
// TODO Some kind of activator creation scheme
public interface ActivatorType extends Named {
    /**
     * Starts a builder for a {@link Typed} activator type backed by a {@link ContextSchema}
     * using {@link Activator.Matchable#matches(Object)} as the matcher.
     */
    static <A extends Activator & Activator.Matchable<C>, C> @NotNull Builder<A, C> builder(
            @NotNull Class<A> type,
            @NotNull String name,
            @NotNull BiFunction<Logic, Parameters, ? extends A> creator
    ) {
        return new Builder<>(type, name, creator, Activator.Matchable::matches);
    }

    /**
     * Starts a builder for a {@link Typed} activator type backed by a {@link ContextSchema}.
     */
    static <A extends Activator, C> @NotNull Builder<A, C> builder(
            @NotNull Class<A> type,
            @NotNull String name,
            @NotNull BiFunction<Logic, Parameters, ? extends A> creator,
            @NotNull BiPredicate<A, C> matcher
    ) {
        return new Builder<>(type, name, creator, matcher);
    }

    /**
     * Basically an ID of activator type
     * @return name of activator type
     */
    @Override
    @NotNull String getName();

    // TODO Module name?

    /**
     * Get producing Activator class of this ActivatorType
     * @return producing class
     */
    @NotNull Class<? extends Activator> getActivatorClass();

    /**
     * Create a new Activator from given base and parameters
     * @param logic base of activator
     * @param params parameters of activator
     * @return a new Activator, or null, if given parameters are invalid
     */
    @Nullable Activator createActivator(@NotNull Logic logic, @NotNull Parameters params);

    /**
     * Load an Activator from given base and config
     * @param logic base of activator
     * @param cfg config of activator
     * @return an Activator, or null, if given config is invalid
     */
    default @Nullable Activator loadActivator(@NotNull Logic logic, @NotNull ConfigurationSection cfg) {
        return createActivator(logic, Parameters.fromConfiguration(cfg, Logic::isReservedKey));
    }

    /**
     * Lifecycle hook invoked when an activator of this type is registered.
     */
    default void include(@NotNull Activator activator) { }

    /**
     * Lifecycle hook invoked when an activator of this type is unregistered.
     */
    default void discard(@NotNull Activator activator) { }

    /**
     * Activator type bound to a context value {@code C}, providing matching and variable mapping
     * without allocating per-activation context wrappers.
     */
    interface Typed<A extends Activator, C> extends ActivatorType {
        @Override
        @NotNull Class<A> getActivatorClass();

        /**
         * Schema mapping {@code C} to player, async state, and local variables.
         */
        @NotNull ContextSchema<C> getContextSchema();

        /**
         * Tests whether {@code activator} should execute for {@code context}.
         */
        boolean matches(@NotNull A activator, @NotNull C context);
    }

    final class Builder<A extends Activator, C> {
        private final Class<A> activatorClass;
        private final String name;
        private final BiFunction<Logic, Parameters, ? extends A> creator;
        private final BiPredicate<A, C> matcher;
        private ContextSchema<C> schema = ContextSchema.empty();

        Builder(
                @NotNull Class<A> activatorClass,
                @NotNull String name,
                @NotNull BiFunction<Logic, Parameters, ? extends A> creator,
                @NotNull BiPredicate<A, C> matcher
        ) {
            this.activatorClass = activatorClass;
            this.name = name;
            this.creator = creator;
            this.matcher = matcher;
        }

        public @NotNull Builder<A, C> schema(@NotNull ContextSchema<C> schema) {
            this.schema = schema;
            return this;
        }

        public @NotNull Typed<A, C> build() {
            return new BuiltType<>(activatorClass, name, creator, matcher, schema);
        }

        private record BuiltType<A extends Activator, C>(
                @NotNull Class<A> activatorClass,
                @NotNull String name,
                @NotNull BiFunction<Logic, Parameters, ? extends A> creator,
                @NotNull BiPredicate<A, C> matcher,
                @NotNull ContextSchema<C> schema
        ) implements Typed<A, C> {
            @Override
            public @NotNull String getName() {
                return name;
            }

            @Override
            public @NotNull Class<A> getActivatorClass() {
                return activatorClass;
            }

            @Override
            public @Nullable Activator createActivator(@NotNull Logic logic, @NotNull Parameters params) {
                return creator.apply(logic, params);
            }

            @Override
            public @NotNull ContextSchema<C> getContextSchema() {
                return schema;
            }

            @Override
            public boolean matches(@NotNull A activator, @NotNull C context) {
                return matcher.test(activator, context);
            }
        }
    }
}
