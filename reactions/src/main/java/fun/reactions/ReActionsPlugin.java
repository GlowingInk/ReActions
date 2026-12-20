/*
 *  ReActions, Minecraft bukkit plugin
 *  (c)2012-2017, fromgate, fromgate@gmail.com
 *  http://dev.bukkit.org/server-mods/reactions/
 *
 *  This file is part of ReActions.
 *
 *  ReActions is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  ReActions is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with ReActions.  If not, see <http://www.gnorg/licenses/>.
 *
 */

package fun.reactions;

import fun.reactions.areas.AreasRegistry;
import fun.reactions.cfg.RaConfiguration;
import fun.reactions.commands.plugin.impl.ExecCommand;
import fun.reactions.commands.plugin.impl.ReactionsCommand;
import fun.reactions.commands.user.UserCommandsManager;
import fun.reactions.events.MovementRegistry;
import fun.reactions.events.listeners.BukkitListener;
import fun.reactions.events.listeners.MoveListener;
import fun.reactions.holders.LocationHolder;
import fun.reactions.holders.PushBack;
import fun.reactions.menu.MenuManager;
import fun.reactions.model.activators.ActivatorsManager;
import fun.reactions.model.activators.type.ActivatorTypesRegistry;
import fun.reactions.model.activity.ActivitiesRegistry;
import fun.reactions.model.environment.variables.LiveVariableTypesRegistry;
import fun.reactions.module.ModulesRegistry;
import fun.reactions.module.basic.BasicModule;
import fun.reactions.module.papi.PapiModule;
import fun.reactions.module.vault.VaultModule;
import fun.reactions.module.worldedit.WorldEditModule;
import fun.reactions.module.worldguard.WorldGuardModule;
import fun.reactions.placeholders.LegacyPlaceholdersManager;
import fun.reactions.placeholders.ModernPlaceholdersManager;
import fun.reactions.placeholders.PlaceholdersManager;
import fun.reactions.save.SavingManager;
import fun.reactions.selectors.SelectorsManager;
import fun.reactions.time.CooldownManager;
import fun.reactions.time.timers.TimersManager;
import fun.reactions.time.wait.WaitingManager;
import fun.reactions.util.item.ItemManager;
import fun.reactions.variables.PersistentVariablesManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ReActionsPlugin extends JavaPlugin implements ReActions.Platform {
    private ActivitiesRegistry activitiesRegistry;
    private ActivatorTypesRegistry typesRegistry;
    private ActivatorsManager activatorsManager;
    private UserCommandsManager userCommandsManager;
    private PlaceholdersManager placeholdersManager;
    private PersistentVariablesManager variablesManager;
    private LiveVariableTypesRegistry liveVariableTypesRegistry;
    private SelectorsManager selectorsManager;
    private AreasRegistry areasRegistry;
    private ItemManager itemManager;
    private MenuManager menuManager;
    private final MovementRegistry movementRegistry = new MovementRegistry();
    private MoveListener moveListener;
    private WaitingManager waitingManager;
    private SavingManager savingManager;
    private ModulesRegistry modulesRegistry;
    private SQLManager sqlManager;
    private final RaConfiguration configuration = new RaConfiguration();
    private final Set<String> warnedKeys = ConcurrentHashMap.newKeySet();

    @Override
    public void onLoad() {
        saveDefaultConfig();
        configuration.load(getConfig());
        configuration.register(PushBack::acceptReload);
        this.moveListener = new MoveListener(this, movementRegistry);
        configuration.register(moveListener);
        this.variablesManager = new PersistentVariablesManager(this);
        if (configuration.generalCfg().placeholders().modern()) {
            this.placeholdersManager = new ModernPlaceholdersManager();
        } else {
            logger().warn(
                    "You're using legacy placeholders parser! " +
                    "While it does protect compatibility, it's highly recommended to use modern one. " +
                    "Turn it on by enabling 'use-modern-placeholders' in the config (restart required)."
            );
            logger().warn(
                    "Do note that changing the parser also changes the syntax. " +
                    "Instead of '%variable%' you will need to use '%[variable]'."
            );
            this.placeholdersManager = new LegacyPlaceholdersManager();
        }
        configuration.register(placeholdersManager);
        this.activitiesRegistry = new ActivitiesRegistry();
        this.areasRegistry = new AreasRegistry();
        this.liveVariableTypesRegistry = new LiveVariableTypesRegistry();
        this.itemManager = new ItemManager();
        this.menuManager = new MenuManager(this);
        this.typesRegistry = new ActivatorTypesRegistry(this);
        this.activatorsManager = new ActivatorsManager(this);
        this.selectorsManager = new SelectorsManager();
        this.modulesRegistry = new ModulesRegistry(this);
        this.waitingManager = new WaitingManager(this);
        configuration.register(waitingManager);
        this.sqlManager = new SQLManager(this);
        configuration.register(sqlManager);
        this.userCommandsManager = new UserCommandsManager(this);
        ReActions.setPlatform(this);

        modulesRegistry.registerModule(new BasicModule());
        modulesRegistry.registerModule(new VaultModule());
        modulesRegistry.registerModule(new PapiModule());
        modulesRegistry.registerModule(new WorldEditModule());
        modulesRegistry.registerModule(new WorldGuardModule());
        modulesRegistry.loadFolderModules();
    }

    @Override
    public void onEnable() {
        this.savingManager = new SavingManager(this);
        userCommandsManager.reload();

        getDataFolder().mkdirs();

        TimersManager.init();
        CooldownManager.load();
        variablesManager.init();
        LocationHolder.loadLocs();
        sqlManager.init();
        menuManager.load();
        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(savingManager, this);
        pluginManager.registerEvents(new BukkitListener(this, moveListener), this);
        pluginManager.registerEvents(userCommandsManager, this);
        pluginManager.registerEvents(menuManager, this);
        modulesRegistry.onEnable();
        moveListener.init();
        Metrics metrics = new Metrics(this, 19363);
        metrics.addCustomChart(new SimplePie("placeholders_manager", () -> configuration.generalCfg().placeholders().modern() ? "Modern" : "Legacy"));

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            var registrar = commands.registrar();
            registrar.register(new ReactionsCommand(this).asNode(), List.of("rea", "ra"));
            registrar.register(new ExecCommand(this).asNode());
        });

        getServer().getScheduler().runTask(this, () -> {
            modulesRegistry.registerPending();
            activatorsManager.loadGroup("", false);
            waitingManager.init();
            savingManager.register(waitingManager);
        });
    }

    @Override
    public void onDisable() {
        savingManager.saveSync();
        modulesRegistry.onDisable();
        sqlManager.shutdown();
        variablesManager.shutdown();
    }

    @Override
    public @NotNull ComponentLogger logger() {
        return getComponentLogger();
    }

    @Override
    public void warnOnce(@NotNull String key, @NotNull String message, Object... args) {
        if (warnedKeys.add(key)) logger().warn(message, args);
    }

    @Override
    public @NotNull ActivatorTypesRegistry getActivatorTypes() {
        return typesRegistry;
    }

    @Override
    public @NotNull ActivatorsManager getActivators() {
        return activatorsManager;
    }

    @Override
    public @NotNull ActivitiesRegistry getActivities() {
        return activitiesRegistry;
    }

    @Override
    public @NotNull UserCommandsManager getCommands() {
        return userCommandsManager;
    }

    @Override
    public @NotNull PlaceholdersManager getPlaceholders() {
        return placeholdersManager;
    }

    @Override
    public @NotNull PersistentVariablesManager getPersistentVariables() {
        return variablesManager;
    }

    @Override
    public @NotNull LiveVariableTypesRegistry getLiveVariableTypes() {
        return liveVariableTypesRegistry;
    }

    @Override
    public @NotNull SelectorsManager getSelectors() {
        return selectorsManager;
    }

    @Override
    public @NotNull AreasRegistry getAreas() {
        return areasRegistry;
    }

    @Override
    public @NotNull ItemManager getItems() {
        return itemManager;
    }

    @Override
    public @NotNull MenuManager getMenus() {
        return menuManager;
    }

    @Override
    public @NotNull MovementRegistry getMovement() {
        return movementRegistry;
    }

    @Override
    public @NotNull WaitingManager getWaiter() {
        return waitingManager;
    }

    @Override
    public @NotNull SQLManager getSql() {
        return sqlManager;
    }

    @Override
    public @NotNull Plugin getPlugin() {
        return this;
    }

    @Override
    public @NotNull ModulesRegistry getModules() {
        return modulesRegistry;
    }

    @Override
    public @NotNull RaConfiguration getConfiguration() {
        return configuration;
    }
}
