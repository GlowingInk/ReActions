package fun.reactions.model.environment.context;

import fun.reactions.model.environment.Variable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Fallback resolver for context variables whose keys are computed dynamically rather than
 * declared statically (for example indexed {@code word<N>} or {@code arg<N>} entries).
 */
public interface DynamicContextVars<C> {
    /**
     * Checks whether {@code path} exists on {@code context}.
     */
    boolean has(@NotNull C context, @NotNull String path);

    /**
     * Resolves the value at {@code path}, or {@code null} if no matching variable exists.
     */
    @Nullable String resolve(@NotNull C context, @NotNull String path);

    /**
     * Applies a write to {@code path}; returns {@code false} if unhandled so callers can fall back to local storage.
     */
    default boolean set(@NotNull C context, @NotNull String path, @NotNull String value) {
        return false;
    }

    /**
     * Populates {@code out} with detached {@link Variable} snapshots for all active dynamic keys.
     */
    void materialize(@NotNull C context, @NotNull Map<String, Variable> out);

    /**
     * Returns whether no dynamic variables are active for {@code context}.
     */
    default boolean isEmpty(@NotNull C context) {
        return false;
    }

    /**
     * Parses a positive 1-based decimal integer suffix starting at {@code start}, or {@code -1} if invalid or overflowing.
     */
    static int parsePositiveIndex(@NotNull String str, int start) {
        if (start >= str.length()) return -1;
        char first = str.charAt(start);
        if (first < '1' || first > '9') return -1;
        int value = first - '0';
        for (int i = start + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c < '0' || c > '9') return -1;
            if (value > (Integer.MAX_VALUE - (c - '0')) / 10) return -1;
            value = value * 10 + (c - '0');
        }
        return value;
    }
}
