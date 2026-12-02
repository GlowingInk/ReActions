package fun.reactions.commands.user;

import fun.reactions.util.Utils;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public final class Execs {
    private final Map<Type, Result> results;

    private Execs(Map<Type, Result> results) {
        this.results = results;
    }

    public static @NotNull Execs load(@NotNull ConfigurationSection section, @Nullable Execs parent) {
        String success = section.getString("exec");
        String backup = parent == null ? section.getString("backup") : null;
        ConfigurationSection errors = section.getConfigurationSection("error");
        String anyError = errors == null ? null : errors.getString("any");
        Map<Type, Result> results = new EnumMap<>(Type.class);
        for (Type type : Type.values()) {
            String exec = switch (type) {
                case SUCCESS -> success;
                case BACKUP -> backup;
                default -> Utils.searchNotNull(anyError, errorExec(errors, type));
            };
            if (exec == null) {
                if (parent != null) {
                    exec = parent.get(type);
                } else if (fallsBackToBackup(type)) {
                    exec = Utils.searchNotNull(success, backup);
                }
            }
            results.put(type, new Result(type, exec));
        }
        return new Execs(results);
    }

    private static boolean fallsBackToBackup(Type type) {
        return switch (type) {
            case BACKUP, OFFLINE, NOT_INTEGER, NOT_FLOAT -> true;
            case SUCCESS, CONSOLE_DISALLOWED, NO_PERMISSIONS -> false;
        };
    }

    private static @Nullable String errorExec(@Nullable ConfigurationSection errors, Type type) {
        if (errors == null) return null;
        String key = switch (type) {
            case CONSOLE_DISALLOWED -> "no_console";
            case NO_PERMISSIONS -> "no_perm";
            case OFFLINE -> "offline";
            case NOT_INTEGER -> "not_int";
            case NOT_FLOAT -> "not_float";
            default -> null;
        };
        return key == null ? null : errors.getString(key);
    }

    public @NotNull Result result(@NotNull Type type) {
        return results.get(type);
    }

    public @Nullable String get(@NotNull Type type) {
        return result(type).exec();
    }

    public enum Type {
        SUCCESS, BACKUP, CONSOLE_DISALLOWED, NO_PERMISSIONS, OFFLINE, NOT_INTEGER, NOT_FLOAT
    }

    public record Result(Type type, @Nullable String exec) {
    }
}
