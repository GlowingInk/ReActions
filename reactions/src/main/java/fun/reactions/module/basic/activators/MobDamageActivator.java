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
import fun.reactions.util.Utils;
import fun.reactions.util.item.VirtualItem;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MobDamageActivator extends Activator implements Activator.Matchable<EntityDamageByEntityEvent> {
    public static final ActivatorType.Typed<MobDamageActivator, EntityDamageByEntityEvent> TYPE =
            ActivatorType.builder(MobDamageActivator.class, "MOB_DAMAGE", MobDamageActivator::create)
                    .schema(ContextSchema.<EntityDamageByEntityEvent>builder()
                            .player(e -> EntityUtils.getDamagerEntity(e) instanceof Player p ? p : null)
                            .cancellable()
                            .doubleVar("damage", EntityDamageEvent::getDamage, EntityDamageEvent::setDamage)
                            .doubleVar("final_damage", EntityDamageEvent::getFinalDamage)
                            .var("moblocation", e -> LocationUtils.locationToString(e.getEntity().getLocation()))
                            .var("mobdamager", e -> EntityUtils.getDamagerEntity(e) instanceof Player p ? p.getName() : "")
                            .enumVar("mobtype", e -> e.getEntity().getType())
                            .var("mobname", e -> EntityUtils.getEntityDisplayName(e.getEntity()))
                            .enumVar("cause", EntityDamageEvent::getCause)
                            .entity("entity", EntityDamageEvent::getEntity)
                            .build())
                    .build();

    private final String mobName;
    // TODO: EntityType
    private final String mobType;
    private final VirtualItem item;

    private MobDamageActivator(Logic base, String type, String name, @Nullable String item) {
        super(base);
        this.mobType = type;
        this.mobName = name;
        this.item = base.getPlatform().getItems().fromString(item);
    }

    public static MobDamageActivator create(Logic base, Parameters param) {
        String type;
        String name;
        String itemStr;
        if (param.contains("mob-type")) {
            type = param.getString("mob-type", "");
            name = param.getString("mob-name", "");
            itemStr = param.getString("item", null);
        } else if (param.contains("type")) {
            type = param.getString("type");
            name = param.getString("name");
            itemStr = param.getString("item", null);
        } else {
            type = param.originValue();
            name = "";
            itemStr = "";
            if (type.contains("$")) {
                name = type.substring(0, type.indexOf('$'));
                type = type.substring(name.length() + 1);
            }
        }
        return new MobDamageActivator(base, type, name, itemStr);
    }

    @Override
    public boolean matches(@NotNull EntityDamageByEntityEvent event) {
        if (mobType.isEmpty()) return false;
        if (!(event.getEntity() instanceof LivingEntity living)) return false;
        if (!(EntityUtils.getDamagerEntity(event) instanceof Player damager)) return false;
        return isActivatorMob(living) && item.isSimilar(damager.getInventory().getItemInMainHand());
    }

    private boolean isActivatorMob(LivingEntity mob) {
        if (!mobName.isEmpty()) {
            if (!ChatColor.translateAlternateColorCodes('&', mobName.replace("_", " ")).equals(getMobName(mob)))
                return false;
        } else if (!getMobName(mob).isEmpty()) return false;
        return mob.getType().name().equalsIgnoreCase(this.mobType);
    }

    private String getMobName(LivingEntity mob) {
        if (mob.getCustomName() == null) return "";
        return mob.getCustomName();
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("mob-type", mobType);
        cfg.set("mob-name", mobName);
        cfg.set("item", item.toString());
    }

    @Override
    public boolean isValid() {
        return !Utils.isStringEmpty(mobType);
    }
}
