package fun.reactions.commands.user;

import fun.reactions.util.Utils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record Access(@Nullable String permission, boolean consoleAllowed) {
    public static @NotNull Access load(@NotNull ConfigurationSection section) {
        return new Access(section.getString("permission"), section.getBoolean("console_allowed", true));
    }

    public @Nullable Execs.Type deny(@NotNull CommandSender sender) {
        if (!(sender instanceof Player)) {
            return consoleAllowed ? null : Execs.Type.CONSOLE_DISALLOWED;
        }
        return Utils.isRestricted(sender, permission) ? Execs.Type.NO_PERMISSIONS : null;
    }

    public boolean denies(@NotNull CommandSender sender) {
        return deny(sender) != null;
    }
}
