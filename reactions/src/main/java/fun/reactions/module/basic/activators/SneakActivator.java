package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 16/05/2017
 */
public class SneakActivator extends Activator implements Activator.Matchable<PlayerToggleSneakEvent> {
    public static final ActivatorType.Typed<SneakActivator, PlayerToggleSneakEvent> TYPE =
            ActivatorType.builder(SneakActivator.class, "SNEAK", SneakActivator::create)
                    .schema(ContextSchema.<PlayerToggleSneakEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .boolVar("sneak", PlayerToggleSneakEvent::isSneaking)
                            .build())
                    .build();

    private final TriState sneak;

    private SneakActivator(Logic base, TriState sneak) {
        super(base);
        this.sneak = sneak;
    }

    public static SneakActivator create(Logic base, Parameters param) {
        return new SneakActivator(base, param.getTriState("sneak"));
    }

    @Override
    public boolean matches(@NotNull PlayerToggleSneakEvent event) {
        return sneak.isValidFor(event.isSneaking());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("sneak", Parameters.TRI.name(sneak));
    }
}
