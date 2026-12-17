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
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Aliased.Names({"ITEM_CONSUME", "EAT"})
public class ConsumeActivator extends Activator implements Activator.Matchable<PlayerItemConsumeEvent> {
    public static final ActivatorType.Typed<ConsumeActivator, PlayerItemConsumeEvent> TYPE =
            ActivatorType.builder(ConsumeActivator.class, "CONSUME", ConsumeActivator::create)
                    .schema(ContextSchema.<PlayerItemConsumeEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .var("hand", e -> e.getHand() == EquipmentSlot.HAND ? "MAIN" : "SECOND")
                            .item("item", PlayerItemConsumeEvent::getItem)
                            .optionalVar("item-str", e -> {
                                ItemStack item = e.getItem();
                                return item == null ? null : ItemUtils.toDisplayString(item);
                            })
                            .build())
                    .build();

    private final VirtualItem item;
    private final HandType hand;

    private ConsumeActivator(Logic base, @Nullable String item, HandType hand) {
        super(base);
        this.item = base.getPlatform().getItems().fromString(item);
        this.hand = hand;
    }

    public static ConsumeActivator create(Logic base, Parameters param) {
        String item = param.getString("item", param.originValue().isEmpty() ? null : param.originValue());
        HandType hand = HandType.getByName(param.getString("hand", "ANY"));
        return new ConsumeActivator(base, item, hand);
    }

    @Override
    public boolean matches(@NotNull PlayerItemConsumeEvent event) {
        return item.isSimilar(event.getItem());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("item", item.toString());
        cfg.set("hand", hand.name());
    }
}
