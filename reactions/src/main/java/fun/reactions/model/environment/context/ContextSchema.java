package fun.reactions.model.environment.context;

import fun.reactions.ReActions;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.variables.*;
import fun.reactions.util.item.ItemManager;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import ink.glowing.utils.hash.CaseInsensitive;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.function.*;

/**
 * Static schema mapping a context {@code C} to player, async state, and local variables via direct getters/setters.
 */
public final class ContextSchema<C> {
    public static final String CANCEL_EVENT = "cancel_event";

    private static final ContextSchema<?> EMPTY = ContextSchema.builder().build();

    private final Function<C, @Nullable Player> player;
    private final Predicate<C> async;
    private final Map<String, Entry<C>> accessors;
    private final Map<String, Entry<C>> primaryAccessors;
    private final Map<String, String> aliases;
    private final @Nullable DynamicContextVars<C> dynamic;

    private ContextSchema(
            @NotNull Function<C, @Nullable Player> player,
            @NotNull Predicate<C> async,
            @NotNull Map<String, Entry<C>> primaryAccessors,
            @NotNull Map<String, String> aliases,
            @Nullable DynamicContextVars<C> dynamic
    ) {
        this.player = player;
        this.async = async;
        this.primaryAccessors = CaseInsensitive.newMap(primaryAccessors);
        this.aliases = CaseInsensitive.newMap(aliases);
        Map<String, Entry<C>> all = CaseInsensitive.newMap(primaryAccessors);
        for (var entry : aliases.entrySet()) {
            Entry<C> target = all.get(entry.getValue());
            if (target != null) all.put(entry.getKey(), target);
        }
        this.accessors = Collections.unmodifiableMap(all);
        this.dynamic = dynamic;
    }

    @SuppressWarnings("unchecked")
    public static <C> @NotNull ContextSchema<C> empty() {
        return (ContextSchema<C>) EMPTY;
    }

    public static <C> @NotNull Builder<C> builder() {
        return new Builder<>();
    }

    public @Nullable Player player(@NotNull C context) {
        return player.apply(context);
    }

    public boolean async(@NotNull C context) {
        return async.test(context);
    }

    /**
     * Returns whether {@code path} (flat key or colon-separated struct path) exists on {@code context}.
     */
    public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String path) {
        int index = path.indexOf(':');
        String key = index == -1 ? path : path.substring(0, index);
        Entry<C> entry = accessors.get(key);
        if (entry != null) {
            return entry.has(context, platform, index == -1 ? "" : path.substring(index + 1));
        }
        return dynamic != null && dynamic.has(context, path);
    }

    /**
     * Resolves {@code path} on {@code context}. Returns {@code null} if the root key is absent,
     * or {@code ""} for missing children of an existing struct.
     */
    public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String path) {
        int index = path.indexOf(':');
        String key = index == -1 ? path : path.substring(0, index);
        Entry<C> entry = accessors.get(key);
        if (entry != null) {
            return entry.resolve(context, platform, index == -1 ? "" : path.substring(index + 1));
        }
        return dynamic != null ? dynamic.resolve(context, path) : null;
    }

    /**
     * Applies a write to a mapped writable key or struct path on {@code context}.
     * Returns {@code false} when read-only or unmapped, and {@code true} once handled by a setter
     * (even if an invalid input string is ignored).
     */
    public boolean set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String path, @NotNull String value) {
        int index = path.indexOf(':');
        String key = index == -1 ? path : path.substring(0, index);
        Entry<C> entry = accessors.get(key);
        if (entry != null && entry.isWritable()) {
            return entry.set(context, platform, index == -1 ? "" : path.substring(index + 1), value);
        }
        return dynamic != null && dynamic.set(context, path, value);
    }

    /**
     * Returns whether {@code key} is mapped to a writable context entry.
     */
    public boolean isWritable(@NotNull String key) {
        Entry<C> entry = accessors.get(key);
        return entry != null && entry.isWritable();
    }

    /**
     * Materializes a single schema key into a standalone {@link Variable}, or {@code null} if absent.
     */
    public @Nullable Variable materializeOne(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String key) {
        Entry<C> entry = accessors.get(key);
        if (entry != null) {
            return entry.materialize(context, platform);
        }
        if (dynamic != null) {
            String value = dynamic.resolve(context, key);
            return value == null ? null : Variable.value(value);
        }
        return null;
    }

    /**
     * Populates {@code out} with detached {@link Variable} snapshots (and {@link ReferenceVariable} aliases)
     * for all entries active on {@code context}.
     */
    public void materialize(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull Map<String, Variable> out) {
        for (var entry : primaryAccessors.entrySet()) {
            Variable var = entry.getValue().materialize(context, platform);
            if (var != null) out.put(entry.getKey(), var);
        }
        for (var alias : aliases.entrySet()) {
            Variable target = out.get(alias.getValue());
            if (target != null) {
                out.put(alias.getKey(), new ReferenceVariable(target));
            }
        }
        if (dynamic != null) {
            dynamic.materialize(context, out);
        }
    }

    /**
     * Returns whether no schema variables are active for {@code context}.
     */
    public boolean isEmpty(@NotNull C context) {
        for (Entry<C> entry : primaryAccessors.values()) {
            if (entry.isPresent(context)) return false;
        }
        return dynamic == null || dynamic.isEmpty(context);
    }

    private interface Entry<C> {
        default boolean isPresent(@NotNull C context) {
            return true;
        }

        @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath);

        boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath);

        default boolean isWritable() {
            return false;
        }

        default boolean set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath, @NotNull String value) {
            return false;
        }

        @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform);
    }

    private static final class ScalarEntry<C> implements Entry<C> {
        private final BiFunction<C, ReActions.@Nullable Platform, @Nullable String> getter;
        private final @Nullable Setter<C> setter;
        private final boolean optional;

        ScalarEntry(
                @NotNull BiFunction<C, ReActions.@Nullable Platform, @Nullable String> getter,
                @Nullable Setter<C> setter,
                boolean optional
        ) {
            this.getter = getter;
            this.setter = setter;
            this.optional = optional;
        }

        @Override
        public boolean isPresent(@NotNull C context) {
            return !optional || getter.apply(context, null) != null;
        }

        @Override
        public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
            String value = getter.apply(context, platform);
            if (optional && value == null) return null;
            if (!subpath.isEmpty() && !subpath.equalsIgnoreCase("self")) return "";
            return value == null ? "" : value;
        }

        @Override
        public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
            if (!subpath.isEmpty() && !subpath.equalsIgnoreCase("self")) return false;
            return !optional || getter.apply(context, platform) != null;
        }

        @Override
        public boolean isWritable() {
            return setter != null;
        }

        @Override
        public boolean set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath, @NotNull String value) {
            if (setter == null || !subpath.isEmpty()) return false;
            setter.set(context, platform, value);
            return true;
        }

        @Override
        public @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform) {
            String value = getter.apply(context, platform);
            if (optional && value == null) return null;
            return Variable.value(value == null ? "" : value);
        }
    }

    @FunctionalInterface
    private interface Setter<C> {
        void set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String value);
    }

    public static final class Builder<C> {
        private Function<C, @Nullable Player> player = _ -> null;
        private Predicate<C> async = _ -> false;
        private final Map<String, Entry<C>> primaryAccessors = CaseInsensitive.newLinkedMap();
        private final Map<String, String> aliases = CaseInsensitive.newLinkedMap();
        private @Nullable DynamicContextVars<C> dynamic;

        public @NotNull Builder<C> player(@NotNull Function<C, @Nullable Player> player) {
            this.player = player;
            return this;
        }

        public @NotNull Builder<C> async(boolean async) {
            this.async = _ -> async;
            return this;
        }

        public @NotNull Builder<C> async(@NotNull Predicate<C> async) {
            this.async = async;
            return this;
        }

        /**
         * Maps {@link #CANCEL_EVENT} when {@code C} implements {@link Cancellable}.
         */
        public @NotNull Builder<C> cancellable() {
            return boolVar(
                    CANCEL_EVENT,
                    ctx -> ctx instanceof Cancellable c && c.isCancelled(),
                    (ctx, cancelled) -> {
                        if (ctx instanceof Cancellable c) c.setCancelled(cancelled);
                    }
            );
        }

        /**
         * Maps {@link #CANCEL_EVENT} using explicit getter/setter callbacks for non-{@link Cancellable} contexts.
         */
        public @NotNull Builder<C> cancellable(@NotNull Predicate<C> getter, @NotNull BiConsumer<C, Boolean> setter) {
            return boolVar(CANCEL_EVENT, getter, setter);
        }

        /**
         * Maps a read-only string variable ({@code null} getter values resolve as {@code ""}).
         */
        public @NotNull Builder<C> var(@NotNull String key, @NotNull Function<C, @Nullable String> getter) {
            primaryAccessors.put(key, new ScalarEntry<>((ctx, _) -> getter.apply(ctx), null, false));
            return this;
        }

        /**
         * Maps a writable string variable ({@code null} getter values resolve as {@code ""}).
         */
        public @NotNull Builder<C> var(
                @NotNull String key,
                @NotNull Function<C, @Nullable String> getter,
                @NotNull BiConsumer<C, String> setter
        ) {
            primaryAccessors.put(
                    key,
                    new ScalarEntry<>((ctx, _) -> getter.apply(ctx), (ctx, _, val) -> setter.accept(ctx, val), false)
            );
            return this;
        }

        /**
         * Maps a read-only variable treated as absent when {@code getter} returns {@code null}.
         */
        public @NotNull Builder<C> optionalVar(@NotNull String key, @NotNull Function<C, @Nullable String> getter) {
            primaryAccessors.put(key, new ScalarEntry<>((ctx, _) -> getter.apply(ctx), null, true));
            return this;
        }

        /**
         * Maps a read-only variable requiring {@link ReActions.Platform} (resolves to {@code ""} if platform is {@code null}).
         */
        public @NotNull Builder<C> platformVar(
                @NotNull String key,
                @NotNull BiFunction<C, ReActions.Platform, @Nullable String> getter
        ) {
            primaryAccessors.put(key, new ScalarEntry<>(
                    (ctx, platform) -> platform == null ? "" : getter.apply(ctx, platform),
                    null,
                    false
            ));
            return this;
        }

        public @NotNull Builder<C> intVar(@NotNull String key, @NotNull ToIntFunction<C> getter) {
            return var(key, ctx -> Integer.toString(getter.applyAsInt(ctx)));
        }

        /**
         * Maps a writable integer variable; unparseable writes are ignored without invoking {@code setter}.
         */
        public @NotNull Builder<C> intVar(
                @NotNull String key,
                @NotNull ToIntFunction<C> getter,
                @NotNull ObjIntConsumer<C> setter
        ) {
            primaryAccessors.put(key, new ScalarEntry<>(
                    (ctx, _) -> Integer.toString(getter.applyAsInt(ctx)),
                    (ctx, _, val) -> NumberUtils.parseInteger(val).ifPresent(v -> setter.accept(ctx, v)),
                    false
            ));
            return this;
        }

        public @NotNull Builder<C> doubleVar(@NotNull String key, @NotNull ToDoubleFunction<C> getter) {
            return var(key, ctx -> Double.toString(getter.applyAsDouble(ctx)));
        }

        /**
         * Maps a writable double variable; non-finite or unparseable writes are ignored without invoking {@code setter}.
         */
        public @NotNull Builder<C> doubleVar(
                @NotNull String key,
                @NotNull ToDoubleFunction<C> getter,
                @NotNull ObjDoubleConsumer<C> setter
        ) {
            primaryAccessors.put(key, new ScalarEntry<>(
                    (ctx, _) -> Double.toString(getter.applyAsDouble(ctx)),
                    (ctx, _, val) -> NumberUtils.parseDouble(val).ifPresent(v -> setter.accept(ctx, v)),
                    false
            ));
            return this;
        }

        public @NotNull Builder<C> boolVar(@NotNull String key, @NotNull Predicate<C> getter) {
            return var(key, ctx -> Boolean.toString(getter.test(ctx)));
        }

        /**
         * Maps a writable boolean variable parsed via {@link Parameters#TRI}; {@code UNSET} writes are ignored.
         */
        public @NotNull Builder<C> boolVar(
                @NotNull String key,
                @NotNull Predicate<C> getter,
                @NotNull BiConsumer<C, Boolean> setter
        ) {
            primaryAccessors.put(key, new ScalarEntry<>(
                    (ctx, _) -> Boolean.toString(getter.test(ctx)),
                    (ctx, _, val) -> {
                        TriState state = Parameters.TRI.parse(val);
                        if (state != TriState.UNSET) setter.accept(ctx, state == TriState.TRUE);
                    },
                    false
            ));
            return this;
        }

        /**
         * Maps a read-only enum variable by {@link Enum#name()} ({@code ""} when {@code null}).
         */
        public @NotNull Builder<C> enumVar(@NotNull String key, @NotNull Function<C, @Nullable Enum<?>> getter) {
            return var(key, ctx -> {
                Enum<?> val = getter.apply(ctx);
                return val == null ? "" : val.name();
            });
        }

        /**
         * Maps a read-only {@link Location} struct ({@code x}, {@code y}, {@code z}, {@code world}, {@code yaw}, {@code pitch}).
         */
        public @NotNull Builder<C> location(@NotNull String key, @NotNull Function<C, @Nullable Location> getter) {
            return location(key, getter, null, null);
        }

        /**
         * Maps a read-only {@link Location} struct, forcing block-only or full-direction root string formatting.
         */
        public @NotNull Builder<C> location(
                @NotNull String key,
                @NotNull Function<C, @Nullable Location> getter,
                boolean hasDirection
        ) {
            return location(key, getter, null, hasDirection);
        }

        /**
         * Maps a writable {@link Location} struct; both root values and individual child fields update a cloned location via {@code setter}.
         */
        public @NotNull Builder<C> location(
                @NotNull String key,
                @NotNull Function<C, @Nullable Location> getter,
                @NotNull BiConsumer<C, Location> setter
        ) {
            return location(key, getter, setter, null);
        }

        private @NotNull Builder<C> location(
                @NotNull String key,
                @NotNull Function<C, @Nullable Location> getter,
                @Nullable BiConsumer<C, Location> setter,
                @Nullable Boolean fixedDirection
        ) {
            primaryAccessors.put(key, new Entry<>() {
                @Override
                public boolean isPresent(@NotNull C context) {
                    return getter.apply(context) != null;
                }

                @Override
                public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    Location loc = getter.apply(context);
                    if (loc == null) return null;
                    boolean hasDir = fixedDirection != null ? fixedDirection : LocationLiveVariable.hasDirection(loc);
                    return LocationLiveVariable.resolve(loc, hasDir, subpath);
                }

                @Override
                public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    return getter.apply(context) != null && LocationLiveVariable.hasPath(subpath);
                }

                @Override
                public boolean isWritable() {
                    return setter != null;
                }

                @Override
                public boolean set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath, @NotNull String value) {
                    if (setter == null || !LocationLiveVariable.hasPath(subpath)) return false;
                    Location current = getter.apply(context);
                    if (current == null && !subpath.isEmpty()) return false;
                    Location updated = current == null
                            ? LocationUtils.parseLocation(value)
                            : LocationLiveVariable.update(current, subpath, value);
                    if (updated != null) setter.accept(context, updated);
                    return true;
                }

                @Override
                public @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform) {
                    Location loc = getter.apply(context);
                    if (loc == null) return null;
                    if (fixedDirection == null) return new LocationLiveVariable(loc);
                    if (!fixedDirection) {
                        Location flat = loc.clone();
                        flat.setYaw(0);
                        flat.setPitch(0);
                        return new LocationLiveVariable(flat);
                    }
                    return new LocationLiveVariable(loc);
                }
            });
            return this;
        }

        /**
         * Maps a read-only {@link Block} struct ({@code x}, {@code y}, {@code z}, {@code world}, {@code type}, {@code data}, {@code location}).
         */
        public @NotNull Builder<C> block(@NotNull String key, @NotNull Function<C, @Nullable Block> getter) {
            primaryAccessors.put(key, new Entry<>() {
                @Override
                public boolean isPresent(@NotNull C context) {
                    return getter.apply(context) != null;
                }

                @Override
                public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    Block block = getter.apply(context);
                    return block == null ? null : BlockLiveVariable.resolve(block, subpath);
                }

                @Override
                public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    return getter.apply(context) != null && BlockLiveVariable.hasPath(subpath);
                }

                @Override
                public @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform) {
                    Block block = getter.apply(context);
                    return block == null ? null : new BlockLiveVariable(block);
                }
            });
            return this;
        }

        /**
         * Maps {@code block} along with legacy flat keys ({@code blocklocation}, {@code block_x/y/z}, {@code block_world}, {@code blocktype}).
         */
        public @NotNull Builder<C> flatBlock(@NotNull Function<C, @Nullable Block> getter) {
            blockProp("blocklocation", getter, LocationUtils::locationToString);
            blockProp("block_x", getter, b -> Integer.toString(b.getX()));
            blockProp("block_y", getter, b -> Integer.toString(b.getY()));
            blockProp("block_z", getter, b -> Integer.toString(b.getZ()));
            blockProp("block_world", getter, b -> b.getWorld().getName());
            blockProp("blocktype", getter, b -> b.getType().name());
            return block("block", getter);
        }

        private void blockProp(
                @NotNull String key,
                @NotNull Function<C, @Nullable Block> getter,
                @NotNull Function<Block, String> mapper
        ) {
            var(key, ctx -> {
                Block block = getter.apply(ctx);
                return block == null ? "" : mapper.apply(block);
            });
        }

        /**
         * Maps a read-only {@link Entity} struct, treated as absent when {@code getter} returns {@code null}.
         */
        public @NotNull Builder<C> entity(@NotNull String key, @NotNull Function<C, @Nullable Entity> getter) {
            primaryAccessors.put(key, new Entry<>() {
                @Override
                public boolean isPresent(@NotNull C context) {
                    return getter.apply(context) != null;
                }

                @Override
                public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    Entity entity = getter.apply(context);
                    return entity == null ? null : EntityLiveVariable.resolve(entity, subpath);
                }

                @Override
                public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    Entity entity = getter.apply(context);
                    return entity != null && EntityLiveVariable.hasPath(entity, subpath);
                }

                @Override
                public @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform) {
                    Entity entity = getter.apply(context);
                    return entity == null ? null : new EntityLiveVariable(entity);
                }
            });
            return this;
        }

        /**
         * Maps a read-only {@link ItemStack} struct, treated as absent when {@code getter} returns {@code null}.
         */
        public @NotNull Builder<C> item(@NotNull String key, @NotNull Function<C, @Nullable ItemStack> getter) {
            return item(key, getter, null, false);
        }

        /**
         * Maps an {@link ItemStack} struct. When {@code airOnNull} is {@code true}, a {@code null} stack resolves as
         * {@link VirtualItem#AIR} instead of being absent; unparseable writes are ignored when {@code setter} is present.
         */
        public @NotNull Builder<C> item(
                @NotNull String key,
                @NotNull Function<C, @Nullable ItemStack> getter,
                @Nullable BiConsumer<C, ItemStack> setter,
                boolean airOnNull
        ) {
            primaryAccessors.put(key, new Entry<>() {
                @Override
                public boolean isPresent(@NotNull C context) {
                    return airOnNull || getter.apply(context) != null;
                }

                @Override
                public @Nullable String resolve(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    ItemStack item = getter.apply(context);
                    if (item == null) {
                        if (!airOnNull) return null;
                        return subpath.isEmpty() || subpath.equalsIgnoreCase("self") ? VirtualItem.AIR.asString() : "";
                    }
                    ItemManager itemManager = items(platform);
                    return ItemVariable.resolve(item, itemManager, subpath);
                }

                @Override
                public boolean has(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath) {
                    ItemStack item = getter.apply(context);
                    if (item == null) return airOnNull && (subpath.isEmpty() || subpath.equalsIgnoreCase("self"));
                    return ItemVariable.hasPath(item, items(platform), subpath);
                }

                @Override
                public boolean isWritable() {
                    return setter != null;
                }

                @Override
                public boolean set(@NotNull C context, @Nullable ReActions.Platform platform, @NotNull String subpath, @NotNull String value) {
                    if (setter == null || !subpath.isEmpty()) return false;
                    ItemStack parsed = items(platform).asItemStack(value);
                    if (parsed != null) setter.accept(context, parsed);
                    return true;
                }

                @Override
                public @Nullable Variable materialize(@NotNull C context, @Nullable ReActions.Platform platform) {
                    ItemStack item = getter.apply(context);
                    if (item == null) {
                        return airOnNull ? Variable.value(VirtualItem.AIR.asString()) : null;
                    }
                    return new ItemVariable(item);
                }
            });
            return this;
        }

        private static @NotNull ItemManager items(@Nullable ReActions.Platform platform) {
            return platform != null ? platform.getItems() : ReActions.getItems();
        }

        /**
         * Exposes {@code target} under an additional {@code alias} (materialized as a {@link ReferenceVariable}).
         */
        public @NotNull Builder<C> alias(@NotNull String alias, @NotNull String target) {
            aliases.put(alias, target);
            return this;
        }

        /**
         * Registers a fallback handler for keys not known statically.
         */
        public @NotNull Builder<C> dynamic(@NotNull DynamicContextVars<C> dynamic) {
            this.dynamic = dynamic;
            return this;
        }

        /**
         * Copies player/async extractors, entries, aliases, and dynamic handler from {@code parent};
         * subsequent builder calls override inherited definitions.
         */
        @SuppressWarnings("unchecked")
        public @NotNull Builder<C> include(@NotNull ContextSchema<? super C> parent) {
            this.player = ctx -> parent.player(ctx);
            this.async = ctx -> parent.async(ctx);
            for (var entry : parent.primaryAccessors.entrySet()) {
                this.primaryAccessors.put(entry.getKey(), (Entry<C>) entry.getValue());
            }
            this.aliases.putAll(parent.aliases);
            if (parent.dynamic != null) {
                this.dynamic = (DynamicContextVars<C>) parent.dynamic;
            }
            return this;
        }

        public @NotNull ContextSchema<C> build() {
            return new ContextSchema<>(player, async, primaryAccessors, aliases, dynamic);
        }
    }
}
