package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 05/02/2017
 */
public class FlightActivator extends Activator implements Activator.Matchable<PlayerToggleFlightEvent> {
    public static final ActivatorType.Typed<FlightActivator, PlayerToggleFlightEvent> TYPE =
            ActivatorType.builder(FlightActivator.class, "FLIGHT", FlightActivator::create)
                    .schema(ContextSchema.<PlayerToggleFlightEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .boolVar("flight", PlayerToggleFlightEvent::isFlying)
                            .build())
                    .build();

    private final TriState flight;

    private FlightActivator(Logic base, TriState type) {
        super(base);
        this.flight = type;
    }

    public static FlightActivator create(Logic base, Parameters param) {
        return new FlightActivator(base, param.getTriState("flight"));
    }

    @Override
    public boolean matches(@NotNull PlayerToggleFlightEvent event) {
        return flight.isValidFor(event.isFlying());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("flight", Parameters.TRI.name(flight));
    }
}
