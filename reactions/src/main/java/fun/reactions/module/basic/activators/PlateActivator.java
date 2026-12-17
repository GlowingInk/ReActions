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
import fun.reactions.model.activators.Locatable;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.location.position.ImplicitPosition;
import fun.reactions.util.parameter.BlockParameters;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;

// TODO Use TriState (when pressing on disabled plate)
public class PlateActivator extends Activator implements Locatable, Activator.Matchable<PlayerInteractEvent> {
    public static final ActivatorType.Typed<PlateActivator, PlayerInteractEvent> TYPE =
            ActivatorType.builder(PlateActivator.class, "PLATE", PlateActivator::create)
                    .schema(ContextSchema.<PlayerInteractEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .build())
                    .build();

    private final ImplicitPosition pos;

    private PlateActivator(Logic base, ImplicitPosition pos) {
        super(base);
        this.pos = pos;
    }

    public static PlateActivator create(Logic base, Parameters params) {
        if (params instanceof BlockParameters blockParams) {
            Block targetBlock = blockParams.getBlock();
            if (Tag.PRESSURE_PLATES.isTagged(targetBlock.getType())) {
                return new PlateActivator(base, ImplicitPosition.byLocation(targetBlock.getLocation()));
            }
        }
        ImplicitPosition pos = params.contains("location")
                ? ImplicitPosition.byString(params.getString("location"))
                : ImplicitPosition.fromParameters(params);
        return new PlateActivator(base, pos);
    }

    @Override
    public boolean matches(@NotNull PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        return clicked != null && pos.isValidAt(clicked.getLocation());
    }

    @Override
    public boolean isLocatedAt(@NotNull World world, int x, int y, int z) {
        return pos.isValidAt(world.getName(), x, y, z);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        pos.intoConfiguration(cfg);
    }
}
