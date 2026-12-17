package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.parameter.Parameters;
import ink.glowing.utils.EnumUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author MaxDikiy
 * @since 14/05/2017
 */
public class EntityClickActivator extends Activator implements Activator.Matchable<PlayerInteractEntityEvent> {
    public static final ActivatorType.Typed<EntityClickActivator, PlayerInteractEntityEvent> TYPE =
            ActivatorType.builder(EntityClickActivator.class, "ENTITY_CLICK", EntityClickActivator::create)
                    .schema(ContextSchema.<PlayerInteractEntityEvent>builder()
                            .player(PlayerEvent::getPlayer)
                            .cancellable()
                            .enumVar("entitytype", e -> e.getRightClicked().getType())
                            .var("entity_name", e -> EntityUtils.getEntityDisplayName(e.getRightClicked()))
                            .entity("entity", PlayerInteractEntityEvent::getRightClicked)
                            .build())
                    .build();

    private final EntityType entityType;

    private EntityClickActivator(Logic base, String entityType) {
        super(base);
        this.entityType = EnumUtils.parseEnum(entityType, EntityType.class, null);
    }

    public static EntityClickActivator create(Logic base, Parameters param) {
        String entityType = param.getString("entity-type", null);
        return new EntityClickActivator(base, entityType);
    }

    @Override
    public boolean matches(@NotNull PlayerInteractEntityEvent event) {
        return isActivatorEntity(event.getRightClicked());
    }

    private boolean isActivatorEntity(Entity entity) {
        return this.entityType == null || entity.getType() == entityType;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("entity-type", entityType == null ? null : entityType.name());
    }
}
