package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.EnumUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jetbrains.annotations.NotNull;

@Aliased.Names("TP")
public class TeleportActivator extends Activator implements Activator.Matchable<PlayerTeleportEvent> {
    public static final ActivatorType.Typed<TeleportActivator, PlayerTeleportEvent> TYPE =
            ActivatorType.builder(TeleportActivator.class, "TELEPORT", TeleportActivator::create)
                    .schema(ContextSchema.<PlayerTeleportEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .location("loc_to", PlayerTeleportEvent::getTo, PlayerTeleportEvent::setTo)
                            .alias("location_to", "loc_to")
                            .build())
                    .build();

    private final TeleportCause cause;
    private final String worldTo;

    private TeleportActivator(Logic base, TeleportCause cause, String worldTo) {
        super(base);
        this.cause = cause;
        this.worldTo = worldTo;
    }

    public static TeleportActivator create(Logic base, Parameters param) {
        TeleportCause cause = EnumUtils.parseEnum(param.getString("cause", ""), TeleportCause.class, null);
        String worldTo = param.getString("world", null);
        return new TeleportActivator(base, cause, worldTo);
    }

    @Override
    public boolean matches(@NotNull PlayerTeleportEvent event) {
        if (cause != null && event.getCause() != cause) return false;
        return worldTo == null || event.getTo().getWorld().getName().equalsIgnoreCase(worldTo);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("cause", cause == null ? null : cause.name());
        cfg.set("world", worldTo);
    }
}
