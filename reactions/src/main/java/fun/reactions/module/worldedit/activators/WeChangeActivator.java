package fun.reactions.module.worldedit.activators;

import fun.reactions.ReActions;
import fun.reactions.areas.AreaProvider;
import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.item.ItemUtils;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 17/10/2017
 */
@Aliased.Names("WECHANGE")
public class WeChangeActivator extends Activator implements Activator.Matchable<WeChangeActivator.Input> {
    public static final ActivatorType.Typed<WeChangeActivator, Input> TYPE =
            ActivatorType.builder(WeChangeActivator.class, "WE_CHANGE", WeChangeActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .cancellable(Input::isCancelled, Input::setCancelled)
                            .enumVar("blocktype", Input::blockType)
                            .var("blocklocation", i -> LocationUtils.locationToString(i.location()))
                            .location("block_location", Input::location)
                            .build())
                    .build();

    private final Material blockType;
    private final String region;

    private WeChangeActivator(Logic base, Material blockType, String region) {
        super(base);
        this.blockType = blockType;
        this.region = region;
    }

    public static WeChangeActivator create(Logic base, Parameters param) {
        Material blockType = param.get("block-type", ItemUtils::getMaterial);
        String region = param.getString("region", "");
        return new WeChangeActivator(base, blockType, region);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        if (!checkBlockType(input.blockType())) return false;
        if (region.isEmpty()) return true;
        AreaProvider regions = ReActions.getAreas().getArea("region");
        return regions != null && regions.contains(region, input.location());
    }

    private boolean checkBlockType(Material check) {
        return blockType == null || blockType == check;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("block-type", blockType == null ? null : blockType.name());
        cfg.set("region", region);
    }

    public static final class Input {
        private final @NotNull Player player;
        private final @NotNull Location location;
        private final @NotNull Material blockType;
        private boolean cancelled;

        public Input(@NotNull Player player, @NotNull Location location, @NotNull Material blockType) {
            this.player = player;
            this.location = location;
            this.blockType = blockType;
        }

        public @NotNull Player player() {
            return player;
        }

        public @NotNull Location location() {
            return location;
        }

        public @NotNull Material blockType() {
            return blockType;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }
}
