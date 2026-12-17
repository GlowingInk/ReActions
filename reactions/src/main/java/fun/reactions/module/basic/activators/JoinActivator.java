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
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;

public class JoinActivator extends Activator implements Activator.Matchable<PlayerJoinEvent> {
    public static final ActivatorType.Typed<JoinActivator, PlayerJoinEvent> TYPE =
            ActivatorType.builder(JoinActivator.class, "JOIN", JoinActivator::create)
                    .schema(ContextSchema.<PlayerJoinEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .build())
                    .build();

    private final TriState firstJoin;

    private JoinActivator(Logic base, TriState firstJoin) {
        super(base);
        this.firstJoin = firstJoin;
    }

    public static JoinActivator create(Logic base, Parameters param) {
        return new JoinActivator(base, param.getTriState("first-join"));
    }

    @Override
    public boolean matches(@NotNull PlayerJoinEvent event) {
        return firstJoin.isValidFor(!event.getPlayer().hasPlayedBefore());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("first-join", Parameters.TRI.name(firstJoin));
    }
}
