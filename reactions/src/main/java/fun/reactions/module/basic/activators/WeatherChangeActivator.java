package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

@Aliased.Names("WEATHER")
public class WeatherChangeActivator extends Activator implements Activator.Matchable<WeatherChangeEvent> {
    public static final ActivatorType.Typed<WeatherChangeActivator, WeatherChangeEvent> TYPE =
            ActivatorType.builder(WeatherChangeActivator.class, "WEATHER_CHANGE", WeatherChangeActivator::create)
                    .schema(ContextSchema.<WeatherChangeEvent>builder()
                            .cancellable()
                            .var("world", e -> e.getWorld().getName())
                            .var("weather", e -> e.toWeatherState() ? "RAINING" : "CLEAR")
                            .build())
                    .build();

    private final String world;
    private final WeatherState state;

    private WeatherChangeActivator(Logic base, String world, WeatherState state) {
        super(base);
        this.world = world;
        this.state = state;
    }

    @Override
    public boolean matches(@NotNull WeatherChangeEvent event) {
        if (world != null && !event.getWorld().getName().equalsIgnoreCase(world)) return false;
        if (state == WeatherState.ANY) return true;
        return event.toWeatherState() == (state == WeatherState.RAINING);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("world", world);
        cfg.set("weather", state.name());
    }

    public static WeatherChangeActivator create(Logic base, Parameters params) {
        String world = params.getString("world", null);
        WeatherState state = WeatherState.getByName(params.getString("weather", "any"));
        return new WeatherChangeActivator(base, world, state);
    }

    private enum WeatherState {
        RAINING, CLEAR, ANY;

        public static WeatherState getByName(String name) {
            return switch (name.toUpperCase(Locale.ROOT)) {
                case "RAINING", "RAIN" -> RAINING;
                case "CLEAR", "SUN" -> CLEAR;
                default -> ANY;
            };
        }
    }
}
