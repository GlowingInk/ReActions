package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 25/06/2017
 */
// TODO: Assemble to one activator
public class DamageByMobActivator extends Activator implements Activator.Matchable<EntityDamageByEntityEvent> {
    public static final ActivatorType.Typed<DamageByMobActivator, EntityDamageByEntityEvent> TYPE =
            ActivatorType.builder(DamageByMobActivator.class, "DAMAGE_BY_MOB", DamageByMobActivator::create)
                    .schema(ContextSchema.<EntityDamageByEntityEvent>builder()
                            .include(DamageActivator.TYPE.getContextSchema())
                            .var("damagerlocation", e -> LocationUtils.locationToString(e.getDamager().getLocation()))
                            .enumVar("damagertype", e -> e.getDamager().getType())
                            .enumVar("entitytype", e -> e.getDamager().getType())
                            .var("damagername", e -> EntityUtils.getEntityDisplayName(e.getDamager()))
                            .entity("entity", EntityDamageByEntityEvent::getDamager)
                            .build())
                    .build();

    private final String damagerName;
    // TODO: Use EntityType
    private final String damagerType;
    // TODO: Use EntityType
    private final String entityType;
    // TODO: Use Enum
    private final String damageCause;

    private DamageByMobActivator(Logic base, String damagerName, String damagerType, String entityType, String damageCause) {
        super(base);
        this.damagerName = damagerName;
        this.damagerType = damagerType;
        this.entityType = entityType;
        this.damageCause = damageCause;
    }

    public static DamageByMobActivator create(Logic base, Parameters param) {
        String damagerName = param.getString("damager-name", "");
        String damagerType = param.getString("damager-type", "");
        String entityType = param.getString("entity-type", "");
        String cause = param.getString("cause", "");
        return new DamageByMobActivator(base, damagerName, damagerType, entityType, cause);
    }

    @Override
    public boolean matches(@NotNull EntityDamageByEntityEvent event) {
        if (damagerType.isEmpty()) return false;
        return isActivatorDamager(event.getDamager()) && damageCauseCheck(event.getCause());
    }

    private boolean isActivatorDamager(Entity damager) {
        if (!damagerName.isEmpty() && damagerName.equals(getMobName(damager))) return false;
        if (damagerType.equalsIgnoreCase("ANY")) return true;
        return damager.getType().name().equalsIgnoreCase(this.damagerType);
    }

    private String getMobName(Entity mob) {
        return mob.getCustomName() == null ? "" : mob.getCustomName();
    }

    private boolean damageCauseCheck(EntityDamageEvent.DamageCause dc) {
        if (damageCause.equals("ANY")) return true;
        return dc.name().equals(damageCause);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("damager-type", damagerType);
        cfg.set("damager-name", damagerName);
        cfg.set("entity-type", entityType);
        cfg.set("cause", damageCause);
    }
}
