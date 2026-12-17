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
import fun.reactions.util.enums.DeathCause;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RespawnActivator extends Activator implements Activator.Matchable<RespawnActivator.Input> {
    public static final ActivatorType.Typed<RespawnActivator, Input> TYPE =
            ActivatorType.builder(RespawnActivator.class, "RESPAWN", RespawnActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .location("respawn_loc", Input::respawnLoc)
                            .alias("respawn_location", "respawn_loc")
                            .enumVar("cause", Input::cause)
                            .optionalVar("killer-type", i -> i.killer() == null ? null : i.killer().getType().name())
                            .optionalVar("killer-name", i -> i.killer() == null ? null : EntityUtils.getEntityDisplayName(i.killer()))
                            .entity("killer", Input::killer)
                            .build())
                    .build();

    private final DeathCause deathCause;

    private RespawnActivator(Logic base, DeathCause cause) {
        super(base);
        this.deathCause = cause;
    }

    public static RespawnActivator create(Logic base, Parameters param) {
        DeathCause cause = DeathCause.getByName(param.getString("death-cause", "ANY"));
        return new RespawnActivator(base, cause);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        return this.deathCause == DeathCause.ANY || input.cause() == this.deathCause;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("death-cause", deathCause.name());
    }

    public record Input(
            @NotNull Player player,
            @Nullable LivingEntity killer,
            @NotNull DeathCause cause,
            @NotNull Location respawnLoc
    ) { }
}