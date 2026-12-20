package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import fun.reactions.util.naming.Named;
import fun.reactions.util.parameter.Parameterizable;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.hash.CaseInsensitive;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public abstract class LiveVariable implements Variable, Parameterizable {
    public abstract @NotNull String typeId();

    public abstract @NotNull String storageKey();

    protected abstract @NotNull List<String> snapshotKeys();

    protected abstract @Nullable Variable lookupChild(@NotNull String key);

    @Override
    public @Nullable Variable child(@NotNull String key) {
        return lookupChild(key.toLowerCase(Locale.ROOT));
    }

    @Override
    public @NotNull Map<String, Variable> children() {
        Map<String, Variable> result = CaseInsensitive.newMap();
        for (String key : snapshotKeys()) {
            Variable val = lookupChild(key);
            if (val != null) result.put(key, val);
        }
        return result;
    }

    @Override
    public @NotNull Variable set(@NotNull String value) {
        return Variable.of(value, true);
    }

    @Override
    public @NotNull Optional<String> changed() {
        return Optional.empty();
    }

    @Override
    public @NotNull Variable fork() {
        return this;
    }

    @Override
    public @NotNull Parameters asParameters() {
        return Variable.super.asParameters();
    }

    public interface Type extends Named {
        @Nullable LiveVariable read(@NotNull String key);

        static @NotNull LiveVariable.Type of(
                @NotNull String name,
                @NotNull Function<@NotNull String, @Nullable LiveVariable> reader
        ) {
            return new Type() {
                @Override
                public @NotNull String getName() {
                    return name;
                }

                @Override
                public @Nullable LiveVariable read(@NotNull String key) {
                    return reader.apply(key);
                }
            };
        }
    }
}
