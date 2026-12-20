package fun.reactions.util.mob;

import fun.reactions.ReActions;
import fun.reactions.model.environment.Variables;
import fun.reactions.model.environment.variables.EntityLiveVariable;
import fun.reactions.module.basic.activators.FunctionActivator;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

public final class EntityLinks {
    private EntityLinks() { }

    public static @Nullable Trigger parseTrigger(@NotNull String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "attack" -> Trigger.ATTACK;
            case "damaged", "damage" -> Trigger.DAMAGED;
            case "death", "die" -> Trigger.DEATH;
            case "click", "interact" -> Trigger.CLICK;
            default -> null;
        };
    }

    public static void set(@NotNull Entity entity, @NotNull Trigger trigger, @Nullable String functionId) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (functionId == null || functionId.isEmpty()) {
            pdc.remove(trigger.key);
        } else {
            pdc.set(trigger.key, PersistentDataType.STRING, functionId);
        }
    }

    public static @Nullable String get(@NotNull Entity entity, @NotNull Trigger trigger) {
        return entity.getPersistentDataContainer().get(trigger.key, PersistentDataType.STRING);
    }

    public static void fire(
            @NotNull Entity entity,
            @NotNull Trigger trigger,
            @Nullable Player player,
            @NotNull Supplier<@NotNull Variables> varsSupplier
    ) {
        String functionId = get(entity, trigger);
        if (functionId == null || functionId.isEmpty()) return;
        Variables vars = varsSupplier.get();
        vars.setVariable("entity", new EntityLiveVariable(entity));
        FunctionActivator.trigger(player, functionId, vars);
    }

    public enum Trigger {
        ATTACK("link_attack"),
        DAMAGED("link_damaged"),
        DEATH("link_death"),
        CLICK("link_click");

        private final NamespacedKey key;

        Trigger(String key) {
            this.key = new NamespacedKey(ReActions.NAMESPACE, key);
        }
    }
}
