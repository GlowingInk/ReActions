package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.enums.DamageType;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 23/07/2017
 */
// TODO: Assemble to one activator
public class DamageActivator extends Activator implements Activator.Matchable<EntityDamageEvent> {
    public static final ActivatorType.Typed<DamageActivator, EntityDamageEvent> TYPE =
            ActivatorType.builder(DamageActivator.class, "DAMAGE", DamageActivator::create)
                    .schema(ContextSchema.<EntityDamageEvent>builder()
                            .player(e -> e.getEntity() instanceof Player p ? p : null)
                            .cancellable()
                            .doubleVar("damage", EntityDamageEvent::getDamage, EntityDamageEvent::setDamage)
                            .doubleVar("final_damage", EntityDamageEvent::getFinalDamage)
                            .enumVar("cause", EntityDamageEvent::getCause)
                            .var("source", DamageActivator::damageSource)
                            .build())
                    .build();

    private final String damageCause;
    private final DamageType source;

    private DamageActivator(Logic base, String cause, DamageType source) {
        super(base);
        this.damageCause = cause;
        this.source = source;
    }

    public static DamageActivator create(Logic base, Parameters param) {
        String cause = param.getString("cause", "ANY");
        DamageType source = DamageType.getByName(param.getString("source", "ANY"));
        return new DamageActivator(base, cause, source);
    }

    private static String damageSource(EntityDamageEvent event) {
        return event instanceof EntityDamageByEntityEvent ? "ENTITY"
                : event instanceof EntityDamageByBlockEvent ? "BLOCK"
                : "OTHER";
    }

    @Override
    public boolean matches(@NotNull EntityDamageEvent event) {
        return damageCauseCheck(event.getCause()) && sourceCheck(damageSource(event));
    }

    private boolean damageCauseCheck(EntityDamageEvent.DamageCause dc) {
        if (damageCause.equals("ANY")) return true;
        return dc.name().equals(damageCause);
    }

    private boolean sourceCheck(String st) {
        if (source.name().equals("ANY")) return true;
        return st.equals(source.name());
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("cause", this.damageCause);
        cfg.set("source", this.source.name());
    }
}
