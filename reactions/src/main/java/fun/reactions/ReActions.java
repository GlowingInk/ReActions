package fun.reactions;

import fun.reactions.areas.AreasRegistry;
import fun.reactions.cfg.RaConfiguration;
import fun.reactions.commands.user.UserCommandsManager;
import fun.reactions.events.MovementRegistry;
import fun.reactions.menu.MenuManager;
import fun.reactions.model.activators.ActivatorsManager;
import fun.reactions.model.activators.type.ActivatorTypesRegistry;
import fun.reactions.model.activity.ActivitiesRegistry;
import fun.reactions.model.environment.variables.LiveVariableTypesRegistry;
import fun.reactions.module.ModulesRegistry;
import fun.reactions.placeholders.PlaceholdersManager;
import fun.reactions.selectors.SelectorsManager;
import fun.reactions.time.wait.WaitingManager;
import fun.reactions.util.item.ItemManager;
import fun.reactions.variables.PersistentVariablesManager;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;

// TODO: This is a temporary solution, has to be removed
public final class ReActions {
    public static final String NAMESPACE = "reactions";

    private static Platform platform;

    private ReActions() { }

    public static void setPlatform(@NotNull Platform platform) {
        if (ReActions.platform != null) {
            throw new IllegalStateException("Platform is already assigned.");
        }
        ReActions.platform = platform;
    }

    public static Platform getPlatform() {
        return platform;
    }

    public static ActivatorTypesRegistry getActivatorTypes() {
        return platform.getActivatorTypes();
    }

    public static ActivatorsManager getActivators() {
        return platform.getActivators();
    }

    public static ActivitiesRegistry getActivities() {
        return platform.getActivities();
    }

    public static UserCommandsManager getCommands() {
        return platform.getCommands();
    }

    public static PlaceholdersManager getPlaceholders() {
        return platform.getPlaceholders();
    }

    public static PersistentVariablesManager getPersistentVariables() {
        return platform.getPersistentVariables();
    }

    public static LiveVariableTypesRegistry getLiveVariableTypes() {
        return platform.getLiveVariableTypes();
    }

    public static SelectorsManager getSelectors() {
        return platform.getSelectors();
    }

    public static AreasRegistry getAreas() {
        return platform.getAreas();
    }

    public static ItemManager getItems() {
        return platform.getItems();
    }

    public static MovementRegistry getMovement() {
        return platform.getMovement();
    }

    public static WaitingManager getWaiter() {
        return platform.getWaiter();
    }

    public static ComponentLogger getLogger() {
        return platform.logger();
    }

    public static void warnOnce(@NotNull String key, @NotNull String message, Object... args) {
        platform.warnOnce(key, message, args);
    }

    public static Plugin getPlugin() {
        return platform.getPlugin();
    }

    public static RaConfiguration getConfiguration() {
        return platform.getConfiguration();
    }

    public interface Platform {
        @NotNull ActivatorTypesRegistry getActivatorTypes();
        @NotNull ActivatorsManager getActivators();
        @NotNull ActivitiesRegistry getActivities();
        @NotNull UserCommandsManager getCommands();
        @NotNull PlaceholdersManager getPlaceholders();
        @NotNull PersistentVariablesManager getPersistentVariables();
        @NotNull LiveVariableTypesRegistry getLiveVariableTypes();
        @NotNull SelectorsManager getSelectors();
        @NotNull AreasRegistry getAreas();
        @NotNull ItemManager getItems();
        @NotNull MenuManager getMenus();
        @NotNull MovementRegistry getMovement();
        @NotNull WaitingManager getWaiter();
        @NotNull SQLManager getSql();
        @NotNull ModulesRegistry getModules();
        @NotNull RaConfiguration getConfiguration();
        @NotNull ComponentLogger logger();
        void warnOnce(@NotNull String key, @NotNull String message, Object... args);
        @NotNull Plugin getPlugin();
        @NotNull File getDataFolder();
        @NotNull Server getServer();
    }
}
