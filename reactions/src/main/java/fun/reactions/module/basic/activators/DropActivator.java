package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author MaxDikiy
 * @since 01/05/2017
 */
public class DropActivator extends Activator implements Activator.Matchable<PlayerDropItemEvent> {
    public static final ActivatorType.Typed<DropActivator, PlayerDropItemEvent> TYPE =
            ActivatorType.builder(DropActivator.class, "DROP", DropActivator::create)
                    .schema(ContextSchema.<PlayerDropItemEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .intVar("pickupdelay", e -> e.getItemDrop().getPickupDelay(), (e, delay) -> e.getItemDrop().setPickupDelay(delay))
                            .item("item", e -> e.getItemDrop().getItemStack(), (e, stack) -> e.getItemDrop().setItemStack(stack), false)
                            .var("droplocation", e -> LocationUtils.locationToString(e.getPlayer().getLocation()))
                            .location("drop_location", e -> e.getPlayer().getLocation())
                            .build())
                    .build();

    private final VirtualItem item;

    private DropActivator(Logic base, @Nullable String itemStr) {
        super(base);
        this.item = base.getPlatform().getItems().fromString(itemStr);
    }

    public static DropActivator create(Logic base, Parameters param) {
        String itemStr = param.getString("item", param.originValue().isEmpty() ? null : param.originValue());
        return new DropActivator(base, itemStr);
    }

    @Override
    public boolean matches(@NotNull PlayerDropItemEvent event) {
        return item.isSimilar(event.getItemDrop().getItemStack());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("item", item.toString());
    }
}
