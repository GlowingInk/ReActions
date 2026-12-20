package fun.reactions.module.basic.actions;

import fun.reactions.model.activity.actions.Action;
import fun.reactions.model.environment.Environment;
import fun.reactions.util.mob.EntityLinks;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class LinkEntityAction implements Action {
    @Override
    public boolean proceed(@NotNull Environment env, @NotNull String paramsStr) {
        Parameters params = Parameters.fromString(paramsStr);
        String entityRef = params.getString("entity");
        if (entityRef.isEmpty() || !params.contains("on")) return false;

        Parameters onParams = params.getParameters("on");
        if (onParams.isEmpty()) return false;

        CommandSender sender = env.getPlayer() != null
                ? env.getPlayer()
                : env.getServer().getConsoleSender();
        List<Entity> entities = EntityUtils.resolveEntities(env.getServer(), sender, entityRef);
        if (entities.isEmpty()) return false;

        boolean updated = false;
        for (String triggerName : onParams.keys()) {
            EntityLinks.Trigger trigger = EntityLinks.parseTrigger(triggerName);
            if (trigger == null) continue;
            String functionId = onParams.getString(triggerName);
            for (Entity entity : entities) {
                EntityLinks.set(entity, trigger, functionId);
            }
            updated = true;
        }
        return updated;
    }

    @Override
    public @NotNull String getName() {
        return "LINK_ENTITY";
    }
}
