package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.item.ItemUtils;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 11/11/2017
 */
public class ItemHeldActivator extends Activator implements Activator.Matchable<PlayerItemHeldEvent> {
    public static final ActivatorType.Typed<ItemHeldActivator, PlayerItemHeldEvent> TYPE =
            ActivatorType.builder(ItemHeldActivator.class, "ITEM_HELD", ItemHeldActivator::create)
                    .schema(ContextSchema.<PlayerItemHeldEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .intVar("slotnew", e -> e.getNewSlot() + 1)
                            .intVar("slotprev", e -> e.getPreviousSlot() + 1)
                            .item("item_new", e -> e.getPlayer().getInventory().getItem(e.getNewSlot()))
                            .alias("itemnew", "item_new")
                            .optionalVar("itemnew-str", e -> {
                                ItemStack item = e.getPlayer().getInventory().getItem(e.getNewSlot());
                                return item == null ? null : ItemUtils.toDisplayString(item);
                            })
                            .item("item_prev", e -> e.getPlayer().getInventory().getItem(e.getPreviousSlot()))
                            .alias("itemprev", "item_prev")
                            .optionalVar("itemprev-str", e -> {
                                ItemStack item = e.getPlayer().getInventory().getItem(e.getPreviousSlot());
                                return item == null ? null : ItemUtils.toDisplayString(item);
                            })
                            .build())
                    .build();

    private final int slotPrev;
    private final int slotNew;
    private final VirtualItem virtualItemNew;
    private final VirtualItem virtualItemPrev;

    private ItemHeldActivator(Logic base, VirtualItem virtualItemPrev, VirtualItem virtualItemNew, int slotPrev, int slotNew) {
        super(base);
        this.virtualItemNew = virtualItemNew;
        this.virtualItemPrev = virtualItemPrev;
        this.slotPrev = slotPrev;
        this.slotNew = slotNew;
    }

    public static ItemHeldActivator create(Logic base, Parameters param) {
        return new ItemHeldActivator(
                base,
                base.getPlatform().getItems().fromString(param.getString("item-prev", null)),
                base.getPlatform().getItems().fromString(param.getString("item-new", null)),
                param.getInteger("slot-prev", 1) - 1,
                param.getInteger("slot-new", 1) - 1
        );
    }

    @Override
    public boolean matches(@NotNull PlayerItemHeldEvent event) {
        ItemStack itemNew = event.getPlayer().getInventory().getItem(event.getNewSlot());
        ItemStack itemPrev = event.getPlayer().getInventory().getItem(event.getPreviousSlot());
        if (!virtualItemNew.isSimilar(itemNew) || !virtualItemPrev.isSimilar(itemPrev)) {
            return false;
        }
        return (slotNew < 0 || slotNew == event.getNewSlot()) &&
                (slotPrev < 0 || slotPrev == event.getPreviousSlot());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("item-new", virtualItemNew.asString());
        cfg.set("item-prev", virtualItemPrev.asString());
        cfg.set("slot-new", slotNew + 1);
        cfg.set("slot-prev", slotPrev + 1);
    }
}
