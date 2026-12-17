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
import ink.glowing.utils.bool.TriState;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Switch;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;

public class LeverActivator extends Activator implements Locatable, Activator.Matchable<PlayerInteractEvent> {
    public static final ActivatorType.Typed<LeverActivator, PlayerInteractEvent> TYPE =
            ActivatorType.builder(LeverActivator.class, "LEVER", LeverActivator::create)
                    .schema(ContextSchema.<PlayerInteractEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .build())
                    .build();

    private final TriState state;
    private final ImplicitPosition pos;

    private LeverActivator(Logic base, TriState state, ImplicitPosition pos) {
        super(base);
        this.state = state;
        this.pos = pos;
    }

    public static LeverActivator create(Logic base, Parameters params) {
        TriState state = params.getTriState(params.findKey(Parameters.ORIGIN_KEY, "lever-state"));
        Block targetBlock = params instanceof BlockParameters blockParams ? blockParams.getBlock() : null;
        if (targetBlock != null && targetBlock.getType() == Material.LEVER) {
            return new LeverActivator(base, state, ImplicitPosition.byLocation(targetBlock.getLocation()));
        }
        ImplicitPosition pos = params.contains("location")
                ? ImplicitPosition.byString(params.getString("location", null))
                : ImplicitPosition.fromParameters(params);
        return new LeverActivator(base, state, pos);
    }

    @Override
    public boolean matches(@NotNull PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !pos.isValidAt(block.getLocation())) return false;
        if (!(block.getBlockData() instanceof Switch dataSwitch)) return false;
        return state.isValidFor(dataSwitch.isPowered());
    }

    @Override
    public boolean isLocatedAt(@NotNull World world, int x, int y, int z) {
        return pos.isValidAt(world.getName(), x, y, z);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        pos.intoConfiguration(cfg);
        cfg.set("lever-state", Parameters.TRI.name(state));
    }
}
