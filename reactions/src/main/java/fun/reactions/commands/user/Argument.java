package fun.reactions.commands.user;

import fun.reactions.util.Utils;
import fun.reactions.util.num.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One part of arguments chain.
 */
public class Argument {
    private static final List<String> NUMBERS = List.of("0", "1", "2", "3", "4", "5", "6", "7", "8", "9");

    private final String argument;
    private final Set<String> multiple;
    private final Type type;
    private final @Nullable List<String> suggestions;

    public Argument(String argument, @Nullable List<String> suggestions) {
        this.suggestions = suggestions;
        switch (argument) {
            case "~player" -> {
                this.type = Type.PLAYER;
                multiple = Set.of();
            }
            case "~int" -> {
                this.type = Type.INTEGER;
                multiple = Set.of();
            }
            case "~float" -> {
                this.type = Type.FLOAT;
                multiple = Set.of();
            }
            case "*" -> {
                this.type = Type.ANY;
                multiple = Set.of();
            }
            default -> {
                List<String> options = splitOptions(argument);
                if (options.size() > 1) {
                    this.type = Type.MULTIPLE_TEXT;
                } else {
                    this.type = Type.TEXT;
                    argument = options.getFirst();
                }
                multiple = Set.copyOf(options);
            }
        }
        this.argument = argument;
    }

    private static List<String> splitOptions(String argument) {
        List<String> options = new ArrayList<>();
        StringBuilder option = new StringBuilder();
        for (int i = 0; i < argument.length(); i++) {
            char c = argument.charAt(i);
            if (c == '\\' && i + 1 < argument.length() && argument.charAt(i + 1) == '|') {
                option.append('|');
                i++;
            } else if (c == '|') {
                options.add(unescape(option.toString()));
                option.setLength(0);
            } else {
                option.append(c);
            }
        }
        options.add(unescape(option.toString()));
        return options;
    }

    private static String unescape(String option) {
        return option.startsWith("\\~") || option.equals("\\*") ? option.substring(1) : option;
    }

    /**
     * Compare argument for given string
     *
     * @param arg String to check
     * @return {@link Execs.Type#SUCCESS} if everything is OK, some error if not
     */
    public Execs.Type check(String arg) {
        return switch (type) {
            case PLAYER -> Bukkit.getPlayerExact(arg) != null ? Execs.Type.SUCCESS : Execs.Type.OFFLINE;
            case TEXT -> argument.equalsIgnoreCase(arg) ? Execs.Type.SUCCESS : Execs.Type.BACKUP;
            case MULTIPLE_TEXT -> multiple.contains(arg.toLowerCase(Locale.ROOT)) ? Execs.Type.SUCCESS : Execs.Type.BACKUP;
            case INTEGER -> NumberUtils.IS_INTEGER.test(arg) ? Execs.Type.SUCCESS : Execs.Type.NOT_INTEGER;
            case FLOAT -> NumberUtils.IS_NUMBER.test(arg) ? Execs.Type.SUCCESS : Execs.Type.NOT_FLOAT;
            default -> Execs.Type.SUCCESS;
        };
    }

    /**
     * Add value of argument to list of tab-complete if possible
     *
     * @param complete Original list
     * @param arg      Current argument
     */
    public void tabComplete(List<String> complete, String arg) {
        if (suggestions != null) {
            StringUtil.copyPartialMatches(arg, suggestions, complete);
            return;
        }
        switch (type) {
            case PLAYER -> StringUtil.copyPartialMatches(arg, Utils.getPlayersList(), complete);
            case TEXT, MULTIPLE_TEXT -> StringUtil.copyPartialMatches(arg, multiple, complete);
            case INTEGER, FLOAT -> complete.addAll(NUMBERS);
        }
    }

    /**
     * Get priority of argument based on it's type
     *
     * @return Argument's priority
     */
    public int getPriority() {
        return type.priority;
    }

    @Override
    public String toString() {
        return switch (type) {
            case TEXT -> argument;
            case MULTIPLE_TEXT -> String.join(ChatColor.ITALIC + "|" + ChatColor.RESET, multiple);
            default -> ChatColor.ITALIC + argument;
        };
    }

    private enum Type {
        TEXT(10), MULTIPLE_TEXT(8), PLAYER(6), INTEGER(4), FLOAT(3), ANY(1);
        private final int priority;

        Type(int priority) {
            this.priority = priority;
        }
    }
}
