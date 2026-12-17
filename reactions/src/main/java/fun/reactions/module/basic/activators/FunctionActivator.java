package fun.reactions.module.basic.activators;

import fun.reactions.ReActions;
import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.Environment;
import fun.reactions.model.environment.Variables;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import fun.reactions.util.time.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

@Aliased.Names({"EXEC", "EXE", "EXECUTABLE", "FUNCT"})
public class FunctionActivator extends Activator {
    public static final ActivatorType.Typed<FunctionActivator, Void> TYPE =
            ActivatorType.<FunctionActivator, Void>builder(
                    FunctionActivator.class,
                    "FUNCTION",
                    FunctionActivator::create,
                    (_, _) -> true
            ).build();

    private FunctionActivator(Logic base) {
        super(base);
    }

    public static FunctionActivator create(Logic base, Object ignored) {
        return new FunctionActivator(base);
    }

    public static boolean trigger(@Nullable CommandSender sender, @NotNull String param) {
        if (param.isEmpty()) return false;
        return trigger(sender, Parameters.fromString(param, "player"), new Variables());
    }

    public static boolean trigger(@Nullable CommandSender sender, @NotNull Parameters param) {
        return trigger(sender, param, new Variables());
    }

    public static boolean trigger(@Nullable CommandSender sender, @NotNull Parameters param, @NotNull Variables vars) {
        if (param.isEmpty()) return false;
        Player senderPlayer = sender instanceof Player player ? player : null;
        String id = param.getString("activator", param.getString("exec"));
        if (id.isEmpty()) return false;
        FunctionActivator act = resolveFunction(id);
        if (act == null) return false;

        int repeat = Math.min(param.getInteger("repeat", 1), 1);
        long delay = TimeUtils.timeToTicksSafe(param.getTime("delay", 50));

        Set<Player> target = new HashSet<>();
        if (param.contains("player")) {
            target.addAll(ReActions.getSelectors().getPlayers(Parameters.fromString(param.getString("player"), "player")));
        }
        target.addAll(ReActions.getSelectors().getPlayers(param));
        if (target.isEmpty() && !param.containsAny(ReActions.getSelectors().getAllKeys())) target.add(senderPlayer);

        Variables snapshot = vars.fork();
        for (int i = 0; i < repeat; i++) {
            Bukkit.getScheduler().runTaskLater(ReActions.getPlugin(), () -> {
                for (Player player : target) {
                    act.getLogic().execute(new Environment(
                            act.getLogic().getPlatform(),
                            act.getLogic().getName(),
                            snapshot.fork(),
                            player,
                            0
                    ));
                }
            }, delay * repeat);
        }
        return true;
    }

    public static boolean trigger(@Nullable CommandSender sender, @NotNull String id, @NotNull Variables vars) {
        FunctionActivator act = resolveFunction(id);
        if (act == null) return false;
        Player player = sender instanceof Player p ? p : null;
        act.getLogic().execute(new Environment(
                act.getLogic().getPlatform(),
                act.getLogic().getName(),
                vars.fork(),
                player,
                0
        ));
        return true;
    }

    private static @Nullable FunctionActivator resolveFunction(@NotNull String id) {
        Activator act = ReActions.getActivators().getActivator(id);
        if (act == null) {
            ReActions.warnOnce("exec_missing:" + id, "Failed to run exec activator {}. Activator not found.", id);
            return null;
        }
        if (!(act instanceof FunctionActivator funct)) {
            ReActions.warnOnce("exec_wrong_type:" + id, "Failed to run exec activator {}. Wrong activator type.", id);
            return null;
        }
        return funct;
    }
}
