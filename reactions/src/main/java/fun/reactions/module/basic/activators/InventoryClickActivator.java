package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.enums.SafeEnum;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.EnumUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class InventoryClickActivator extends Activator implements Activator.Matchable<InventoryClickEvent> {
    public static final ActivatorType.Typed<InventoryClickActivator, InventoryClickEvent> TYPE =
            ActivatorType.builder(InventoryClickActivator.class, "INVENTORY_CLICK", InventoryClickActivator::create)
                    .schema(ContextSchema.<InventoryClickEvent>builder()
                            .player(e -> e.getWhoClicked() instanceof Player player ? player : null)
                            .cancellable()
                            .item("item", InventoryClickEvent::getCurrentItem, InventoryClickEvent::setCurrentItem, true)
                            .var("name", e -> e.getView().getTitle())
                            .enumVar("click", InventoryClickEvent::getClick)
                            .enumVar("action", InventoryClickEvent::getAction)
                            .enumVar("slottype", InventoryClickEvent::getSlotType)
                            .enumVar("inventory", e -> e.getInventory().getType())
                            .intVar("key", e -> e.getHotbarButton() + 1)
                            .platformVar("itemkey", (e, platform) -> {
                                int key = e.getHotbarButton();
                                return key > -1
                                        ? platform.getItems().asString(e.getView().getBottomInventory().getItem(key))
                                        : "";
                            })
                            .intVar("slot", InventoryClickEvent::getSlot)
                            .build())
                    .build();

    // That's pretty freaky stuff
    private final String inventoryName;
    private final SafeEnum<ClickType> click;
    private final SafeEnum<InventoryAction> action;
    private final SafeEnum<InventoryType> inventory;
    private final SafeEnum<SlotType> slotType;
    private final String numberKey;
    private final String slotStr;
    private final VirtualItem item;

    private InventoryClickActivator(
            Logic base,
            String inventoryName,
            ClickType click,
            InventoryAction action,
            InventoryType inventory,
            SlotType slotType,
            String numberKey,
            String slotStr,
            @Nullable String itemStr
    ) {
        super(base);
        this.inventoryName = inventoryName;
        this.click = new SafeEnum<>(click);
        this.action = new SafeEnum<>(action);
        this.inventory = new SafeEnum<>(inventory);
        this.slotType = new SafeEnum<>(slotType);
        this.numberKey = numberKey;
        this.slotStr = slotStr;
        this.item = base.getPlatform().getItems().fromString(itemStr);
    }

    @Override
    public boolean matches(@NotNull InventoryClickEvent event) {
        return (inventoryName.isEmpty() || event.getView().getTitle().equalsIgnoreCase(inventoryName)) &&
                click.isValidFor(event.getClick()) &&
                action.isValidFor(event.getAction()) &&
                inventory.isValidFor(event.getInventory().getType()) &&
                slotType.isValidFor(event.getSlotType()) &&
                checkItem(event.getCurrentItem(), event.getHotbarButton(), event.getView().getBottomInventory()) &&
                checkNumberKey(event.getHotbarButton()) &&
                checkSlot(event.getSlot());
    }

    public static InventoryClickActivator create(Logic base, Parameters param) {
        String inventoryName = param.getString("name", "");
        ClickType click = EnumUtils.parseEnum(param.getString("click-type", ""), ClickType.class, null);
        InventoryAction action = EnumUtils.parseEnum(param.getString("action-type", ""), InventoryAction.class, null);
        InventoryType inventory = EnumUtils.parseEnum(param.getString("inventory-type", ""), InventoryType.class, null);
        SlotType slotType = EnumUtils.parseEnum(param.getString("slot-type", ""), SlotType.class, null);
        String numberKey = param.getString("key", "");
        String slotStr = param.getString("slot", "");
        String itemStr = param.getString("item", null);
        return new InventoryClickActivator(base, inventoryName, click, action, inventory, slotType, numberKey, slotStr, itemStr);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("name", inventoryName);
        cfg.set("click-type", click.name());
        cfg.set("action-type", action.name());
        cfg.set("inventory-type", inventory.name());
        cfg.set("slot-type", slotType.name());
        cfg.set("key", numberKey);
        cfg.set("slot", slotStr);
        cfg.set("item", item.toString());
    }

    private boolean checkItem(ItemStack item, int key, Inventory bottomInventory) {
        boolean result = this.item.isSimilar(item);
        if (!result && key > -1) return this.item.isSimilar(bottomInventory.getItem(key));
        return result;
    }

    private boolean checkNumberKey(int key) {
        if (numberKey.isEmpty() || numberKey.equals("ANY") || Integer.parseInt(numberKey) <= 0) return true;
        return key == Integer.parseInt(numberKey) - 1;
    }

    private boolean checkSlot(int slot) {
        if (slotStr.isEmpty() || slotStr.equals("ANY") || Integer.parseInt(slotStr) <= 0) return true;
        return slot == Integer.parseInt(slotStr);
    }
}
