package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.Locatable;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.block.VirtualBlockData;
import fun.reactions.util.location.position.ImplicitPosition;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.block.BlockBreakEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 14/05/2017
 */
public class BlockBreakActivator extends Activator implements Locatable, Activator.Matchable<BlockBreakEvent> {
    public static final ActivatorType.Typed<BlockBreakActivator, BlockBreakEvent> TYPE =
            ActivatorType.builder(BlockBreakActivator.class, "BLOCK_BREAK", BlockBreakActivator::create)
                    .schema(ContextSchema.<BlockBreakEvent>builder()
                            .player(BlockBreakEvent::getPlayer)
                            .cancellable()
                            .boolVar("is_drop", BlockBreakEvent::isDropItems, BlockBreakEvent::setDropItems)
                            .flatBlock(BlockBreakEvent::getBlock)
                            .build())
                    .build();

    private final VirtualBlockData blockData;
    private final ImplicitPosition pos;

    private BlockBreakActivator(Logic base, VirtualBlockData block, ImplicitPosition pos) {
        super(base);
        this.blockData = block;
        this.pos = pos;
    }

    public static BlockBreakActivator create(Logic base, Parameters param) {
        VirtualBlockData block = param.get("block", VirtualBlockData::fromString);
        ImplicitPosition pos;
        if (param.contains("location")) {
            pos = ImplicitPosition.byString(param.getString("location"));
        } else if (param.contains("loc")) {
            pos = ImplicitPosition.byString(param.getString("loc"));
        } else {
            pos = ImplicitPosition.fromParameters(param);
        }
        return new BlockBreakActivator(base, block, pos);
    }

    @Override
    public boolean matches(@NotNull BlockBreakEvent event) {
        return isActivatorBlock(event.getBlock());
    }

    private boolean isActivatorBlock(Block block) {
        if (this.blockData != null && !blockData.matches(block)) return false;
        return pos.isValidAt(block.getLocation());
    }

    @Override
    public boolean isLocatedAt(@NotNull World world, int x, int y, int z) {
        return pos.isValidAt(world.getName(), x, y, z);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("block", blockData == null ? null : blockData.asString());
        pos.intoConfiguration(cfg);
    }
}
