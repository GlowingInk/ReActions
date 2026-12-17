package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.EnumUtils;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 27/10/2017
 */
public class GameModeActivator extends Activator implements Activator.Matchable<PlayerGameModeChangeEvent> {
    public static final ActivatorType.Typed<GameModeActivator, PlayerGameModeChangeEvent> TYPE =
            ActivatorType.builder(GameModeActivator.class, "GAMEMODE", GameModeActivator::create)
                    .schema(ContextSchema.<PlayerGameModeChangeEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .enumVar("gamemode", PlayerGameModeChangeEvent::getNewGameMode)
                            .build())
                    .build();

    private final GameMode gameMode;

    private GameModeActivator(Logic base, GameMode gameMode) {
        super(base);
        this.gameMode = gameMode;
    }

    public static GameModeActivator create(Logic base, Parameters param) {
        GameMode gameMode = EnumUtils.parseEnum(param.getString("gamemode", "ANY"), GameMode.class, null);
        return new GameModeActivator(base, gameMode);
    }

    @Override
    public boolean matches(@NotNull PlayerGameModeChangeEvent event) {
        return gameModeCheck(event.getNewGameMode());
    }

    private boolean gameModeCheck(GameMode gm) {
        if (gameMode == null) return true;
        return gm == gameMode;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("gamemode", gameMode == null ? "ANY" : gameMode.name());
    }
}
