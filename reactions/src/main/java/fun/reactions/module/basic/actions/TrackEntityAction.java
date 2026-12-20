package fun.reactions.module.basic.actions;

import fun.reactions.model.activity.actions.Action;
import fun.reactions.model.environment.Environment;
import fun.reactions.model.environment.Variables;
import fun.reactions.model.environment.variables.EntityLiveVariable;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TrackEntityAction implements Action {
    @Override
    public boolean proceed(@NotNull Environment env, @NotNull String paramsStr) {
        Parameters params = Parameters.fromString(paramsStr);
        String entityRef = params.getString("entity");
        if (entityRef.isEmpty()) return false;

        String varKey = params.getString("key", "tracked_entity");
        if (varKey.isEmpty()) return false;

        CommandSender sender = env.getPlayer() != null
                ? env.getPlayer()
                : env.getServer().getConsoleSender();
        List<Entity> entities = EntityUtils.resolveEntities(env.getServer(), sender, entityRef);
        if (entities.isEmpty()) return false;

        Variables variables = env.getVariables();
        EntityLiveVariable first = new EntityLiveVariable(entities.getFirst());
        variables.setVariable(varKey, first);
        if (entities.size() > 1) {
            variables.setVariable(varKey + 1, first);
            for (int i = 1; i < entities.size(); i++) {
                variables.setVariable(varKey + (i + 1), new EntityLiveVariable(entities.get(i)));
            }
        }
        return true;
    }

    @Override
    public @NotNull String getName() {
        return "TRACK_ENTITY";
    }
}
