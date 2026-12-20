package fun.reactions.module.basic.actions;

import fun.reactions.model.activity.actions.Action;
import fun.reactions.model.environment.Environment;
import fun.reactions.util.Utils;
import fun.reactions.util.mob.AttributeUtils;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.OptionalDouble;

public record AttributeActions(@NotNull Type actionType) implements Action {
    @Override
    public boolean proceed(@NotNull Environment env, @NotNull String paramsStr) {
        Parameters params = Parameters.fromString(paramsStr);
        Player player = params.get("player", Bukkit::getPlayerExact, env.getPlayer());
        if (player == null) return false;

        String attrKey = params.findKey(null, "attribute", "attr", "type");
        if (attrKey == null) return false;
        AttributeInstance instance = AttributeUtils.getInstance(player, params.getString(attrKey));
        if (instance == null) return false;

        return switch (actionType) {
            case SET -> setBaseValue(instance, params);
            case ADD -> addBaseValue(instance, params);
            case MODIFIER_ADD -> addModifier(instance, params);
            case MODIFIER_REMOVE -> removeModifier(instance, params);
        };
    }

    private static boolean setBaseValue(AttributeInstance instance, Parameters params) {
        String valueKey = params.findKey(null, "value", "amount");
        if (valueKey == null) return false;
        String valueStr = params.getString(valueKey);
        if (valueStr.equalsIgnoreCase("default")) {
            instance.setBaseValue(AttributeUtils.getDefaultValue(instance));
            return true;
        }
        OptionalDouble valueOpt = NumberUtils.parseDouble(valueStr);
        if (valueOpt.isEmpty()) return false;
        instance.setBaseValue(valueOpt.getAsDouble());
        return true;
    }

    private static boolean addBaseValue(AttributeInstance instance, Parameters params) {
        OptionalDouble valueOpt = parseValue(params);
        if (valueOpt.isEmpty()) return false;
        instance.setBaseValue(instance.getBaseValue() + valueOpt.getAsDouble());
        return true;
    }

    private static OptionalDouble parseValue(Parameters params) {
        String valueKey = params.findKey(null, "value", "amount");
        return valueKey == null ? OptionalDouble.empty() : NumberUtils.parseDouble(params.getString(valueKey));
    }

    private static boolean addModifier(AttributeInstance instance, Parameters params) {
        String keyParam = params.findKey(null, "key", "id");
        if (keyParam == null) return false;

        NamespacedKey key = Utils.parseReaNamespacedKey(params.getString(keyParam));
        OptionalDouble valueOpt = parseValue(params);
        if (key == null || valueOpt.isEmpty()) return false;

        String opKey = params.findKey(null, "operation", "op");
        AttributeModifier.Operation operation = opKey == null
                ? AttributeModifier.Operation.ADD_NUMBER
                : AttributeUtils.parseOperation(params.getString(opKey));
        if (operation == null) return false;

        String slotStr = params.getString("slot", "");
        EquipmentSlotGroup slotGroup = slotStr.isEmpty()
                ? EquipmentSlotGroup.ANY
                : AttributeUtils.parseSlotGroup(slotStr);
        if (slotGroup == null) return false;

        AttributeModifier existing = instance.getModifier(key);
        if (existing != null) {
            if (!params.getBoolean("replace", true)) return false;
            instance.removeModifier(existing);
        }

        AttributeModifier modifier = new AttributeModifier(key, valueOpt.getAsDouble(), operation, slotGroup);
        if (params.getBoolean("transient", false)) {
            instance.addTransientModifier(modifier);
        } else {
            instance.addModifier(modifier);
        }
        return true;
    }

    private static boolean removeModifier(AttributeInstance instance, Parameters params) {
        if (params.getBoolean("all", false)) {
            for (AttributeModifier modifier : List.copyOf(instance.getModifiers())) {
                instance.removeModifier(modifier);
            }
            return true;
        }
        String keyParam = params.findKey(null, "key", "id");
        if (keyParam == null) return false;
        NamespacedKey key = Utils.parseReaNamespacedKey(params.getString(keyParam));
        if (key == null) return false;
        AttributeModifier existing = instance.getModifier(key);
        if (existing == null) return false;
        instance.removeModifier(existing);
        return true;
    }

    @Override
    public @NotNull String getName() {
        return "ATTRIBUTE_" + actionType.name();
    }

    public enum Type {
        SET,
        ADD,
        MODIFIER_ADD,
        MODIFIER_REMOVE
    }
}
