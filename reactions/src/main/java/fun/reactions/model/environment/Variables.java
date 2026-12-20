package fun.reactions.model.environment;

import fun.reactions.ReActions;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.model.environment.variables.LiveVariable;
import fun.reactions.model.environment.variables.LiveVariableTypesRegistry;
import fun.reactions.model.environment.variables.ReferenceVariable;
import fun.reactions.model.environment.variables.StructVariable;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import ink.glowing.utils.hash.CaseInsensitive;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;
import java.util.function.*;


public class Variables {
    private final @Nullable ContextSchema<Object> schema;
    private final @Nullable Object context;
    private final @Nullable ReActions.Platform platform;
    private @Nullable Map<String, Variable> customVars;

    @ApiStatus.Internal
    public Variables(@NotNull Map<String, Variable> variables) {
        this(variables, true);
    }

    private Variables(@NotNull Map<String, Variable> variables, boolean copy) {
        this.schema = null;
        this.context = null;
        this.platform = null;
        this.customVars = copy ? CaseInsensitive.newMap(variables) : variables;
    }

    public Variables() {
        this.schema = null;
        this.context = null;
        this.platform = null;
    }

    public <C> Variables(@NotNull ContextSchema<C> schema, @NotNull C context) {
        this(schema, context, null);
    }

    @SuppressWarnings("unchecked")
    public <C> Variables(
            @NotNull ContextSchema<C> schema,
            @NotNull C context,
            @Nullable ReActions.Platform platform
    ) {
        this.schema = (ContextSchema<Object>) schema;
        this.context = context;
        this.platform = platform;
    }

    private @NotNull Map<String, Variable> customVarsWritable() {
        if (customVars == null) {
            customVars = CaseInsensitive.newMap();
        }
        return customVars;
    }

    private @NotNull Map<String, Variable> mergedView() {
        if (schema == null || context == null) {
            return customVars == null ? Map.of() : customVars;
        }
        Map<String, Variable> merged = CaseInsensitive.newMap();
        schema.materialize(context, platform, merged);
        if (customVars != null) merged.putAll(customVars);
        return merged;
    }

    @ApiStatus.Internal
    public static @NotNull Variables readConfiguration(
            @NotNull ConfigurationSection cfg,
            @NotNull LiveVariableTypesRegistry types
    ) {
        Set<String> keys = cfg.getKeys(false);
        Map<String, Variable> vars = CaseInsensitive.newMap(keys.size());
        for (String key : keys) {
            Variable var = cfg.isConfigurationSection(key)
                    ? types.readVariable(Objects.requireNonNull(cfg.getConfigurationSection(key)))
                    : Variable.value(cfg.getString(key, ""));
            if (var != null) vars.put(key, var);
        }
        return new Variables(vars, false);
    }

    @ApiStatus.Internal
    public void writeConfiguration(@NotNull ConfigurationSection cfg) {
        for (var entry : mergedView().entrySet()) {
            writeVariable(cfg, entry.getKey(), entry.getValue());
        }
    }

    private static void writeVariable(@NotNull ConfigurationSection cfg, @NotNull String key, @NotNull Variable var) {
        while (var instanceof ReferenceVariable ref) {
            var = ref.target();
        }
        if (var instanceof LiveVariable live) {
            LiveVariableTypesRegistry.writeSection(cfg.createSection(key), live);
            return;
        }
        Map<String, Variable> children = var.children();
        if (children.isEmpty()) {
            cfg.set(key, var.get());
            return;
        }
        ConfigurationSection section = cfg.createSection(key);
        section.set(StructVariable.SELF_KEY, var.get());
        for (var childEntry : children.entrySet()) {
            writeVariable(section, childEntry.getKey(), childEntry.getValue());
        }
    }

    @ApiStatus.Internal
    public static @NotNull Variables readParameters(@NotNull Parameters params) {
        Set<String> keys = params.keys();
        Map<String, Variable> vars = CaseInsensitive.newMap(keys.size());
        for (String key : keys) {
            vars.put(key, Variable.value(params.getString(key)));
        }
        return new Variables(vars, false);
    }

    public @NotNull Map<String, Variable> forkMap() {
        Map<String, Variable> forkedVars = CaseInsensitive.newMap();
        if (schema != null && context != null) {
            schema.materialize(context, platform, forkedVars);
        }
        if (customVars != null && !customVars.isEmpty()) {
            for (var entry : customVars.entrySet()) {
                forkedVars.put(entry.getKey(), entry.getValue().fork());
            }
        }
        return forkedVars;
    }

    public @NotNull Variables fork() {
        return new Variables(forkMap(), false);
    }

    private @NotNull Variable get(@NotNull String key) {
        return customVars == null ? Variable.EMPTY : customVars.getOrDefault(key, Variable.EMPTY);
    }

    private @Nullable Variable getUnsafe(@NotNull String key) {
        return customVars == null ? null : customVars.get(key);
    }

    public @Nullable Variable getVariable(@NotNull String key) {
        Variable custom = getUnsafe(key);
        if (custom != null) return custom;
        if (schema != null && context != null) {
            return schema.materializeOne(context, platform, key);
        }
        return null;
    }

    public @NotNull String getString(@NotNull String key) {
        String val = getStringUnsafe(key);
        return val == null ? "" : val;
    }

    public @Nullable String getStringUnsafe(@NotNull String key) {
        Variable custom = getUnsafe(key);
        if (custom != null) return custom.get();
        if (schema != null && context != null) {
            return schema.resolve(context, platform, key);
        }
        return null;
    }

    public boolean has(@NotNull String path) {
        int index = path.indexOf(':');
        if (index == -1) {
            if (customVars != null && customVars.containsKey(path)) return true;
        } else if (customVars != null) {
            Variable var = customVars.get(path.substring(0, index));
            if (var != null) return var.has(path.substring(index + 1));
            if (customVars.containsKey(path)) return true;
        }
        return schema != null && context != null && schema.has(context, platform, path);
    }

    public @Nullable String resolve(@NotNull String path) {
        int index = path.indexOf(':');
        if (index == -1) {
            return getStringUnsafe(path);
        }
        String key = path.substring(0, index);
        if (customVars != null) {
            Variable var = customVars.get(key);
            if (var != null) return var.resolve(path.substring(index + 1));
        }
        if (schema != null && context != null) {
            String resolved = schema.resolve(context, platform, path);
            if (resolved != null) return resolved;
        }
        return customVars != null ? getStringUnsafe(path) : null;
    }

    public <T> @NotNull Optional<T> changed(@NotNull String key, @NotNull Function<String, T> funct) {
        return changedString(key).map(funct);
    }

    public @NotNull Optional<String> changedString(@NotNull String key) {
        return get(key).changed();
    }

    public @NotNull TriState changedBoolean(@NotNull String key) {
        return changedString(key).map(Parameters.TRI::parse).orElse(TriState.UNSET);
    }

    public @NotNull TriState changedBoolean(@NotNull String key, @NotNull Predicate<@NotNull String> funct) {
        return changedString(key).map(s -> TriState.of(funct.test(s))).orElse(TriState.UNSET);
    }

    public @NotNull OptionalInt changedInt(@NotNull String key) {
        return changedString(key).map(NumberUtils::parseInteger).orElse(OptionalInt.empty());
    }

    public @NotNull OptionalInt changedInt(@NotNull String key, @NotNull ToIntFunction<@NotNull String> funct) {
        return changedString(key).map(s -> OptionalInt.of(funct.applyAsInt(s))).orElse(OptionalInt.empty());
    }

    public @NotNull OptionalLong changedLong(@NotNull String key) {
        return changedString(key).map(NumberUtils::parseLong).orElse(OptionalLong.empty());
    }

    public @NotNull OptionalLong changedLong(@NotNull String key, @NotNull ToLongFunction<@NotNull String> funct) {
        return changedString(key).map(s -> OptionalLong.of(funct.applyAsLong(s))).orElse(OptionalLong.empty());
    }

    public @NotNull OptionalDouble changedDouble(@NotNull String key) {
        return changedString(key).map(NumberUtils::parseDouble).orElse(OptionalDouble.empty());
    }

    public @NotNull OptionalDouble changedDouble(@NotNull String key, @NotNull ToDoubleFunction<@NotNull String> funct) {
        return changedString(key).map(s -> OptionalDouble.of(funct.applyAsDouble(s))).orElse(OptionalDouble.empty());
    }

    public void setVariable(@NotNull String key, @NotNull Variable variable) {
        customVarsWritable().put(key, variable);
    }

    public void set(@NotNull String key, @Nullable String value) {
        if (value == null) {
            if (customVars != null) customVars.remove(key);
            return;
        }
        if (schema != null && context != null && schema.set(context, platform, key, value)) {
            if (customVars != null) customVars.remove(key);
            return;
        }
        Map<String, Variable> map = customVarsWritable();
        map.put(key, map.getOrDefault(key, Variable.EMPTY).set(value));
    }

    public boolean setPath(@NotNull String path, @NotNull String value) {
        int index = path.indexOf(':');
        if (index == -1) {
            set(path, value);
            return true;
        }
        String rootKey = path.substring(0, index);
        if (schema != null && context != null) {
            if (schema.set(context, platform, path, value)) {
                if (customVars != null) customVars.remove(path);
                return true;
            }
            if (schema.isWritable(rootKey)) return false;
        }
        String subpath = path.substring(index + 1);
        Map<String, Variable> map = customVarsWritable();
        Variable root = map.get(rootKey);
        if (root == null) {
            Variable materialized = schema != null && context != null
                    ? schema.materializeOne(context, platform, rootKey)
                    : null;
            if (materialized != null) {
                if (!materialized.setChild(subpath, value)) return false;
                map.put(rootKey, materialized);
                return true;
            }
            root = new StructVariable("", new HashMap<>());
            map.put(rootKey, root);
        }
        return root.setChild(subpath, value);
    }

    public @UnmodifiableView @NotNull Set<String> keys() {
        return Collections.unmodifiableSet(mergedView().keySet());
    }

    public boolean isEmpty() {
        if (customVars != null && !customVars.isEmpty()) return false;
        return schema == null || context == null || schema.isEmpty(context);
    }
}
