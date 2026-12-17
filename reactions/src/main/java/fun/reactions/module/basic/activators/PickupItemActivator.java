package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author MaxDikiy
 * @since 04/09/2017
 */
public class PickupItemActivator extends Activator implements Activator.Matchable<EntityPickupItemEvent> {
    public static final ActivatorType.Typed<PickupItemActivator, EntityPickupItemEvent> TYPE =
            ActivatorType.builder(PickupItemActivator.class, "PICKUP_ITEM", PickupItemActivator::create)
                    .schema(ContextSchema.<EntityPickupItemEvent>builder()
                            .player(e -> e.getEntity() instanceof Player player ? player : null)
                            .cancellable()
                            .intVar("pickupdelay", e -> e.getItem().getPickupDelay(), (e, delay) -> e.getItem().setPickupDelay(delay))
                            .item("item", e -> e.getItem().getItemStack(), (e, stack) -> e.getItem().setItemStack(stack), false)
                            .var("droplocation", e -> LocationUtils.locationToString(e.getItem().getLocation()))
                            .location("drop_location", e -> e.getItem().getLocation())
                            .build())
                    .build();

    private final VirtualItem item;

    private PickupItemActivator(Logic base, @Nullable String item) {
        super(base);
        this.item = base.getPlatform().getItems().fromString(item);
    }

    public static PickupItemActivator create(Logic base, Parameters param) {
        String item = param.getString("item", param.originValue().isEmpty() ? null : param.originValue());
        return new PickupItemActivator(base, item);
    }

    @Override
    public boolean matches(@NotNull EntityPickupItemEvent event) {
        return item.isSimilar(event.getItem().getItemStack());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("item", item.toString());
    }
}
