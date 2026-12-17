package fun.reactions.module.basic.actions;

import fun.reactions.model.activity.actions.Action;
import fun.reactions.model.environment.Environment;
import fun.reactions.model.environment.variables.StructVariable;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.jetbrains.annotations.NotNull;

@Aliased.Names({"var_temp", "var_temp_set", "temp_var", "temp_variable", "var_local", "change"})
public class LocalVarAction implements Action {
    @Override
    public boolean proceed(@NotNull Environment env, @NotNull String paramsStr) {
        Parameters params = Parameters.fromString(paramsStr);
        String key = params.getString(params.findKey("key", "id"));
        if (params.contains("children")) {
            env.getVariables().setVariable(key, StructVariable.fromParameters(params));
            return true;
        }
        if (key.indexOf(':') != -1) {
            env.getVariables().setPath(key, params.getString("value", ""));
            return true;
        }
        env.getVariables().set(
                key,
                params.getString("value", params.getBoolean("delete-empty", false) ? null : "")
        );
        return true;
    }

    @Override
    public @NotNull String getName() {
        return "LOCAL_VAR";
    }
}
