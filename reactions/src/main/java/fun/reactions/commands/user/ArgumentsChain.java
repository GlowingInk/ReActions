package fun.reactions.commands.user;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One chain of arguments
 */
public class ArgumentsChain {
    private final List<Argument> arguments;
    private final Access access;
    private final Execs execs;
    private final boolean ignoreAfter;
    private final boolean tab;
    private final int priority;

    public ArgumentsChain(String chain, ConfigurationSection argSection, Execs parentExecs) {
        access = Access.load(argSection);
        execs = Execs.load(argSection, parentExecs);
        ignoreAfter = argSection.getBoolean("ignore_after", true);
        tab = argSection.getBoolean("tab", true);
        arguments = new ArrayList<>();
        ConfigurationSection suggestionsSection = argSection.getConfigurationSection("suggestions");
        String[] tokens = chain.split("\\s+");
        int priority = 0;
        for (int i = 0; i < tokens.length; i++) {
            Argument argument = new Argument(tokens[i], suggestions(suggestionsSection, i + 1));
            priority += argument.getPriority();
            arguments.add(argument);
        }
        this.priority = priority;
    }

    private static @Nullable List<String> suggestions(@Nullable ConfigurationSection section, int position) {
        String key = Integer.toString(position);
        return section != null && section.isList(key) ? section.getStringList(key) : null;
    }

    /**
     * Add value of n argument to list of tab-complete if possible
     *
     * @param complete Original list
     * @param sender   Sender of request to tab-complete
     * @param args     Current arguments
     */
    public void tabComplete(List<String> complete, CommandSender sender, String[] args) {
        if (!tab || args.length == 0 || args.length > arguments.size() || access.denies(sender)) return;
        int last = args.length - 1;
        for (int i = 0; i < last; i++) {
            if (arguments.get(i).check(args[i]) == Execs.Type.BACKUP) return;
        }
        arguments.get(last).tabComplete(complete, args[last]);
    }

    public int priority() {
        return priority;
    }

    /**
     * Try to use arguments chain
     *
     * @param sender Sender of the command
     * @param args   Array of arguments
     * @return Result of command
     */
    public Execs.Result executeChain(CommandSender sender, List<String> args) {
        if (args.size() < arguments.size() || (!ignoreAfter && args.size() > arguments.size())) {
            return execs.result(Execs.Type.BACKUP);
        }
        Execs.Type denied = access.deny(sender);
        if (denied != null) return execs.result(denied);
        for (int i = 0; i < arguments.size(); i++) {
            Execs.Type type = arguments.get(i).check(args.get(i));
            if (type != Execs.Type.SUCCESS) return execs.result(type);
        }
        return execs.result(Execs.Type.SUCCESS);
    }

    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        for (Argument argument : arguments) {
            str.append(argument).append(ChatColor.RESET).append(' ');
        }
        return str.toString();
    }
}
