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

import fun.reactions.ReActions;
import fun.reactions.cfg.RaConfiguration;
import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.item.ItemUtils;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemWearActivator extends ItemPossessionActivatorBase {
    private ItemWearActivator(@NotNull Logic logic, @NotNull VirtualItem item) {
        super(logic, item);
    }

    public static ItemWearActivator create(Logic logic, Parameters params) {
        return new ItemWearActivator(logic, logic.getPlatform().getItems().fromString(params.getString("item", "")));
    }

    public static final class Type extends ItemPossessionActivatorBase.Type<ItemWearActivator, Input> {
        private static final ContextSchema<Input> SCHEMA = ContextSchema.<Input>builder()
                .player(Input::player)
                .var("slot", input -> input.slot().name())
                .item("item", Input::item)
                .var("item-str", input -> ItemUtils.toDisplayString(input.item()))
                .build();

        private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        );

        public Type(@NotNull ReActions.Platform platform) {
            super(platform, ItemWearActivator.class, "ITEM_WEAR");
        }

        @Override
        public @NotNull ContextSchema<Input> getContextSchema() {
            return SCHEMA;
        }

        @Override
        public @NotNull Activator createActivator(@NotNull Logic logic, @NotNull Parameters params) {
            return create(logic, params);
        }

        @Override
        protected int recheck(@NotNull RaConfiguration config) {
            return config.reactionsCfg().itemWearRecheck();
        }

        @Override
        protected @NotNull List<Input> contexts(@NotNull Player player, @NotNull VirtualItem item) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack armor = player.getInventory().getItem(slot);
                if (item.isSimilar(armor)) return List.of(new Input(player, armor, slot));
            }
            return List.of();
        }

        @Override
        public boolean matches(@NotNull ItemWearActivator activator, @NotNull Input input) {
            return activator.item.isSimilar(input.item());
        }
    }

    public record Input(@NotNull Player player, @NotNull ItemStack item, @NotNull EquipmentSlot slot) { }
}
