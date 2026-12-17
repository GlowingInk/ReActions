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
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class QuitActivator extends Activator {
    public static final ActivatorType.Typed<QuitActivator, PlayerQuitEvent> TYPE =
            ActivatorType.<QuitActivator, PlayerQuitEvent>builder(
                            QuitActivator.class,
                            "QUIT",
                            QuitActivator::create,
                            (_, _) -> true
                    )
                    .schema(ContextSchema.<PlayerQuitEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .var("quit_message", PlayerQuitEvent::getQuitMessage, PlayerQuitEvent::setQuitMessage)
                            .build())
                    .build();

    private QuitActivator(Logic base) {
        super(base);
    }

    public static QuitActivator create(Logic base, Parameters ignore) {
        return new QuitActivator(base);
    }
}
