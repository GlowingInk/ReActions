package fun.reactions.commands.user;

import fun.reactions.ReActions;
import fun.reactions.util.Utils;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Custom implementation of Bukkit Command
 */
@ApiStatus.Internal
public final class UserCommand extends Command implements PluginIdentifiableCommand {
    private final Access access;
    private final Execs execs;
    private final boolean override;
    private final boolean tab;
    // Sorted by priority
    private final List<ArgumentsChain> chains;

    public UserCommand(ConfigurationSection cmdSection, boolean register) {
        super(Objects.requireNonNull(cmdSection.getString("command")));
        this.access = Access.load(cmdSection);
        this.execs = Execs.load(cmdSection, null);
        this.override = cmdSection.getBoolean("override", !register);
        this.tab = cmdSection.getBoolean("tab", register);
        this.chains = loadChains(cmdSection, execs);
    }

    private static List<ArgumentsChain> loadChains(ConfigurationSection cmdSection, Execs execs) {
        List<ArgumentsChain> chains = new ArrayList<>();
        ConfigurationSection argsSection = cmdSection.getConfigurationSection("args");
        if (argsSection == null) return chains;
        for (String arg : argsSection.getKeys(false)) {
            ConfigurationSection argSection = argsSection.getConfigurationSection(arg);
            if (argSection == null) continue;
            chains.add(new ArgumentsChain(arg.toLowerCase(Locale.ROOT), argSection, execs));
        }
        chains.sort(Comparator.comparingInt(ArgumentsChain::priority).reversed());
        return chains;
    }

    /**
     * Get result exec by specific sender and arguments
     *
     * @param sender Sender of command
     * @param args   Used arguments
     * @return Name of result EXEC activator
     */
    public @Nullable String executeCommand(CommandSender sender, List<String> args) {
        Execs.Type denied = access.deny(sender);
        if (denied != null) return execs.get(denied);
        if (args.isEmpty()) return execs.get(Execs.Type.SUCCESS);
        Execs.Result firstError = null;
        for (ArgumentsChain chain : chains) {
            Execs.Result result = chain.executeChain(sender, args);
            if (result.type() == Execs.Type.SUCCESS) return result.exec();
            if (result.type() != Execs.Type.BACKUP && firstError == null) firstError = result;
        }
        return firstError != null ? firstError.exec() : execs.get(Execs.Type.BACKUP);
    }

    @Override
    public @NotNull List<String> tabComplete(
            @NotNull CommandSender sender,
            @NotNull String cmd,
            String[] args,
            Location loc
    ) {
        List<String> complete = new ArrayList<>();
        if (!tab || access.denies(sender)) return complete;
        for (ArgumentsChain chain : chains) {
            chain.tabComplete(complete, sender, args);
        }
        return complete;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, String[] args) {
        executeCommand(sender, Arrays.asList(args));
        return true;
    }

    @Override
    public @NotNull Plugin getPlugin() {
        return ReActions.getPlugin();
    }

    public List<String> list() {
        List<String> list = Utils.getFilledEmptyList(1);
        for (ArgumentsChain chain : chains) {
            list.add(chain.toString());
        }
        return list;
    }

    public boolean isOverride() {
        return this.override;
    }
}
