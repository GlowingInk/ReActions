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

package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.enums.HandType;
import fun.reactions.util.item.ItemUtils;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ItemClickActivator extends Activator implements Activator.Matchable<ItemClickActivator.Input> {
    public static final ActivatorType.Typed<ItemClickActivator, Input> TYPE =
            ActivatorType.builder(ItemClickActivator.class, "ITEM_CLICK", ItemClickActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .cancellable()
                            .var("hand", i -> i.hand() == EquipmentSlot.HAND ? "MAIN" : "SECOND")
                            .item("item", Input::item)
                            .optionalVar("item-str", i -> i.item() == null ? null : ItemUtils.toDisplayString(i.item()))
                            .build())
                    .build();

    private final VirtualItem item;
    private final HandType hand;

    private ItemClickActivator(Logic base, @Nullable String item, HandType hand) {
        super(base);
        this.item = base.getPlatform().getItems().fromString(item);
        this.hand = hand;
    }

    public static ItemClickActivator create(Logic base, Parameters param) {
        String item = param.getString("item", null);
        HandType hand = HandType.getByName(param.getString("hand", "ANY"));
        return new ItemClickActivator(base, item, hand);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        return hand.isValidFor(input.hand()) && item.isSimilar(input.item());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("item", item.toString());
        cfg.set("hand", hand.name());
    }

    public static final class Input implements Cancellable {
        private final Player player;
        private final @Nullable ItemStack item;
        private final EquipmentSlot hand;
        private boolean cancelled;

        public Input(@NotNull Player player, @Nullable ItemStack item, @NotNull EquipmentSlot hand) {
            this.player = player;
            this.item = item;
            this.hand = hand;
        }

        public @NotNull Player player() {
            return player;
        }

        public @Nullable ItemStack item() {
            return item;
        }

        public @NotNull EquipmentSlot hand() {
            return hand;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public void setCancelled(boolean cancel) {
            this.cancelled = cancel;
        }
    }
}
