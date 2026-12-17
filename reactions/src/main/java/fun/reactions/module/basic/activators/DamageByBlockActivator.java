package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.Locatable;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.Utils;
import fun.reactions.util.block.VirtualBlockData;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 23/07/2017
 */
// TODO: Assemble to one activator
public class DamageByBlockActivator extends Activator implements Locatable, Activator.Matchable<EntityDamageByBlockEvent> {
    public static final ActivatorType.Typed<DamageByBlockActivator, EntityDamageByBlockEvent> TYPE =
            ActivatorType.builder(DamageByBlockActivator.class, "DAMAGE_BY_BLOCK", DamageByBlockActivator::create)
                    .schema(ContextSchema.<EntityDamageByBlockEvent>builder()
                            .include(DamageActivator.TYPE.getContextSchema())
                            .flatBlock(EntityDamageByBlockEvent::getDamager)
                            .build())
                    .build();

    private final VirtualBlockData blockData;
    private final String blockLocation;
    private final String damageCause;

    private DamageByBlockActivator(Logic base, String block, String location, String cause) {
        super(base);
        this.blockData = VirtualBlockData.fromString(block.startsWith("type:") ? block.substring(5) : block);
        this.blockLocation = location;
        this.damageCause = cause;
    }

    public static DamageByBlockActivator create(Logic base, Parameters param) {
        String block = param.getString("block", "");
        String location = param.getString("loc", "");
        String cause = param.getString("cause", "ANY");
        return new DamageByBlockActivator(base, block, location, cause);
    }

    @Override
    public boolean matches(@NotNull EntityDamageByBlockEvent event) {
        Block damagerBlock = event.getDamager();
        if (damagerBlock == null) return false;
        return isActivatorBlock(damagerBlock) && damageCauseCheck(event.getCause());
    }

    private boolean checkLocations(Block block) {
        if (this.blockLocation.isEmpty()) return true;
        return this.isLocatedAt(block.getLocation());
    }

    private boolean isActivatorBlock(Block block) {
        if (blockData != null && !blockData.matches(block)) return false;
        return checkLocations(block);
    }

    public boolean isLocatedAt(Location l) {
        if (this.blockLocation.isEmpty()) return false;
        Location loc = LocationUtils.parseLocation(this.blockLocation, null);
        if (loc == null) return false;
        return l.getWorld().equals(loc.getWorld()) &&
                l.getBlockX() == loc.getBlockX() &&
                l.getBlockY() == loc.getBlockY() &&
                l.getBlockZ() == loc.getBlockZ();
    }

    @Override
    public boolean isLocatedAt(@NotNull World world, int x, int y, int z) {
        return isLocatedAt(new Location(world, x, y, z));
    }

    private boolean damageCauseCheck(EntityDamageEvent.DamageCause dc) {
        if (damageCause.equals("ANY")) return true;
        return dc.name().equals(damageCause);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("block", blockData == null ? null : blockData.asString());
        cfg.set("location", Utils.isStringEmpty(blockLocation) ? null : this.blockLocation);
        cfg.set("cause", this.damageCause);
    }
}
