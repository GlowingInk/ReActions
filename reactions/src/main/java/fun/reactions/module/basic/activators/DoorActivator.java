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
import fun.reactions.util.block.BlockUtils;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.location.position.ImplicitPosition;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.bool.TriState;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DoorActivator extends Activator implements Locatable, Activator.Matchable<PlayerInteractEvent> {
    public static final ActivatorType.Typed<DoorActivator, PlayerInteractEvent> TYPE =
            ActivatorType.builder(DoorActivator.class, "DOOR", DoorActivator::create)
                    .schema(ContextSchema.<PlayerInteractEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .var("door_loc", e -> {
                                Block door = getDoor(e);
                                return door == null ? "" : LocationUtils.locationToString(door);
                            })
                            .location("door_location", e -> {
                                Block door = getDoor(e);
                                return door == null ? null : door.getLocation();
                            }, false)
                            .build())
                    .build();

    private static final TriState.Mapper STATE_MAPPER = TriState.Mapper.builder()
            .name(TriState.TRUE, "OPEN").addVariants(true, "OPENED")
            .name(TriState.FALSE, "CLOSE").addVariants(false, "CLOSED")
            .name(TriState.UNSET, "ANY")
            .build();

    private final TriState state;
    private final ImplicitPosition lowerPos;

    private DoorActivator(Logic base, TriState state, ImplicitPosition lowerPos) {
        super(base);
        this.state = state;
        this.lowerPos = lowerPos;
    }

    public static DoorActivator create(Logic base, Parameters params) {
        ImplicitPosition pos = params.contains("location")
                ? ImplicitPosition.byString(params.getString("location", null))
                : ImplicitPosition.fromParameters(params);
        TriState state = STATE_MAPPER.parse(params.getString("state", null));
        return new DoorActivator(base, state, pos);
    }

    @Override
    public boolean matches(@NotNull PlayerInteractEvent event) {
        Block door = getDoor(event);
        return door != null && state.isValidFor(BlockUtils.isOpen(door)) && lowerPos.isValidAt(door.getLocation());
    }

    @Override
    public boolean isLocatedAt(@NotNull World world, int x, int y, int z) {
        return lowerPos.isValidAt(world.getName(), x, y, z);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        lowerPos.intoConfiguration(cfg);
        cfg.set("state", STATE_MAPPER.name(state));
    }

    private static @Nullable Block getDoor(@NotNull PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        return clicked == null ? null : BlockUtils.getBottomDoor(clicked);
    }
}
