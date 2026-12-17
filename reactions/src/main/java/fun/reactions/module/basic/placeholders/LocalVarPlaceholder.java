package fun.reactions.module.basic.placeholders;

import fun.reactions.model.environment.Environment;
import fun.reactions.placeholders.Placeholder;
import fun.reactions.util.naming.Aliased;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Aliased.Names({"local", "local_var", "context"})
public class LocalVarPlaceholder implements Placeholder.Dynamic {
    @Override
    public @Nullable String resolve(@NotNull Environment env, @NotNull String phText) {
        if (phText.endsWith("?")) {
            return Boolean.toString(env.getVariables().has(phText.substring(0, phText.length() - 1)));
        }
        return env.getVariables().resolve(phText);
    }

    @Override
    public @NotNull String getName() {
        return "local_variable";
    }
}
