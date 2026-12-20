package fun.reactions.module.basic.flags;

import fun.reactions.model.activity.flags.Flag;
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

import java.util.OptionalDouble;

public record AttributeFlags(@NotNull Type flagType) implements Flag {
    @Override
    public boolean proceed(@NotNull Environment env, @NotNull String paramsStr) {
        Parameters params = Parameters.fromString(paramsStr);
        Player player = params.get("player", Bukkit::getPlayerExact, env.getPlayer());
        if (player == null) return false;

        String attrKey = params.findKey(null, "attribute", "attr", "type");
        if (attrKey == null) return false;
        AttributeInstance instance = AttributeUtils.getInstance(player, params.getString(attrKey));
        if (instance == null) return false;

        return switch (flagType) {
            case VALUE -> checkValue(instance, params);
            case MODIFIER -> checkModifier(instance, params);
        };
    }

    private static boolean checkValue(AttributeInstance instance, Parameters params) {
        String valueKey = params.findKey(null, "value", "amount");
        if (valueKey == null) return false;
        OptionalDouble targetOpt = NumberUtils.parseDouble(params.getString(valueKey));
        if (targetOpt.isEmpty()) return false;

        double actual = params.getBoolean("base", false)
                ? instance.getBaseValue()
                : instance.getValue();
        String opKey = params.findKey(null, "compare", "op");
        String op = opKey == null ? ">=" : params.getString(opKey);
        return AttributeUtils.compare(actual, op, targetOpt.getAsDouble());
    }

    private static boolean checkModifier(AttributeInstance instance, Parameters params) {
        String keyParam = params.findKey(null, "key", "id");
        if (keyParam == null) return false;
        NamespacedKey key = Utils.parseReaNamespacedKey(params.getString(keyParam));
        if (key == null) return false;

        AttributeModifier modifier = instance.getModifier(key);
        if (modifier == null) return false;

        String valueKey = params.findKey(null, "value", "amount");
        if (valueKey != null) {
            OptionalDouble targetOpt = NumberUtils.parseDouble(params.getString(valueKey));
            if (targetOpt.isEmpty()) return false;
            String opKey = params.findKey(null, "compare", "op");
            String op = opKey == null ? "==" : params.getString(opKey);
            if (!AttributeUtils.compare(modifier.getAmount(), op, targetOpt.getAsDouble())) {
                return false;
            }
        }

        if (params.contains("operation")) {
            AttributeModifier.Operation expected = AttributeUtils.parseOperation(params.getString("operation"));
            if (expected == null || modifier.getOperation() != expected) return false;
        }

        if (params.contains("slot")) {
            EquipmentSlotGroup expected = AttributeUtils.parseSlotGroup(params.getString("slot"));
            return modifier.getSlotGroup().equals(expected);
        }

        return true;
    }

    @Override
    public @NotNull String getName() {
        return flagType.name;
    }

    public enum Type {
        VALUE("ATTRIBUTE"),
        MODIFIER("ATTRIBUTE_MODIFIER");

        private final String name;

        Type(String name) {
            this.name = name;
        }
    }
}
