package fun.reactions.util.mob;

import fun.reactions.util.RegistryUtils;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class AttributeUtils {
    private AttributeUtils() { }

    public static @Nullable Attribute parseAttribute(@NotNull String name) {
        if (name.isEmpty()) return null;
        return RegistryUtils.searchRegistry(name, RegistryUtils.getRegistry(RegistryKey.ATTRIBUTE));
    }

    public static @Nullable AttributeInstance getInstance(@NotNull Player player, @NotNull String name) {
        Attribute attribute = parseAttribute(name);
        return attribute == null ? null : player.getAttribute(attribute);
    }

    public static @Nullable AttributeModifier.Operation parseOperation(@NotNull String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "add_number", "add" -> AttributeModifier.Operation.ADD_NUMBER;
            case "add_scalar", "scalar" -> AttributeModifier.Operation.ADD_SCALAR;
            case "multiply_scalar_1", "multiply" -> AttributeModifier.Operation.MULTIPLY_SCALAR_1;
            default -> null;
        };
    }

    public static double getDefaultValue(@NotNull AttributeInstance instance) {
        Attribute attribute = instance.getAttribute();
        AttributeInstance playerDefault = EntityType.PLAYER.getDefaultAttributes().getAttribute(attribute);
        return playerDefault != null ? playerDefault.getBaseValue() : attribute.getDefaultValue();
    }

    public static @Nullable EquipmentSlotGroup parseSlotGroup(@NotNull String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "any" -> EquipmentSlotGroup.ANY;
            case "mainhand" -> EquipmentSlotGroup.MAINHAND;
            case "offhand" -> EquipmentSlotGroup.OFFHAND;
            case "hand" -> EquipmentSlotGroup.HAND;
            case "feet" -> EquipmentSlotGroup.FEET;
            case "legs" -> EquipmentSlotGroup.LEGS;
            case "chest" -> EquipmentSlotGroup.CHEST;
            case "head" -> EquipmentSlotGroup.HEAD;
            case "armor" -> EquipmentSlotGroup.ARMOR;
            case "body" -> EquipmentSlotGroup.BODY;
            case "saddle" -> EquipmentSlotGroup.SADDLE;
            default -> null;
        };
    }

    public static boolean compare(double actual, @NotNull String op, double target) {
        return switch (op.toLowerCase(Locale.ROOT)) {
            case "=", "==", "eq" -> actual == target;
            case "!=", "<>", "ne" -> actual != target;
            case ">", "gt" -> actual > target;
            case ">=", "ge", "gte" -> actual >= target;
            case "<", "lt" -> actual < target;
            case "<=", "le", "lte" -> actual <= target;
            default -> false;
        };
    }
}
