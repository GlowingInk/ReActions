package fun.reactions.module.basic.aspects;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import fun.reactions.util.Utils;
import fun.reactions.util.item.MetaAspect;
import fun.reactions.util.mob.AttributeUtils;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import fun.reactions.util.parameter.ParametersUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

@Aliased.Names({"attribute", "attribute-modifiers"})
public class AttributesAspect implements MetaAspect {
    @Override
    public @NotNull String getName() {
        return "attributes";
    }

    @Override
    public @NotNull MetaAspect.Instance fromString(@NotNull String value) {
        if (value.isEmpty()) {
            return AttributesInst.EMPTY;
        }
        List<String> split = ParametersUtils.splitSafely(value, ';');
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        for (String entry : split) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;
            Parameters params = Parameters.fromString(entry);

            String attrParam = params.findKey(null, "attribute", "attr", "type");
            String keyParam = params.findKey(null, "key", "id");
            String valueParam = params.findKey(null, "value", "amount");
            if (attrParam == null || keyParam == null || valueParam == null) continue;

            Attribute attribute = AttributeUtils.parseAttribute(params.getString(attrParam));
            NamespacedKey key = Utils.parseReaNamespacedKey(params.getString(keyParam));
            OptionalDouble amountOpt = NumberUtils.parseDouble(params.getString(valueParam));
            if (attribute == null || key == null || amountOpt.isEmpty()) continue;

            String opParam = params.findKey(null, "operation", "op");
            AttributeModifier.Operation operation = opParam == null
                    ? AttributeModifier.Operation.ADD_NUMBER
                    : AttributeUtils.parseOperation(params.getString(opParam));
            if (operation == null) continue;

            String slotStr = params.getString("slot", "");
            EquipmentSlotGroup slotGroup = slotStr.isEmpty()
                    ? EquipmentSlotGroup.ANY
                    : AttributeUtils.parseSlotGroup(slotStr);
            if (slotGroup == null) continue;

            modifiers.put(attribute, new AttributeModifier(key, amountOpt.getAsDouble(), operation, slotGroup));
        }
        return modifiers.isEmpty() ? AttributesInst.EMPTY : new AttributesInst(modifiers, value);
    }

    @Override
    public @Nullable MetaAspect.Instance fromItem(@NotNull ItemMeta meta) {
        Multimap<Attribute, AttributeModifier> modifiers = meta.getAttributeModifiers();
        if (modifiers == null || modifiers.isEmpty()) {
            return null;
        }
        List<String> entries = new ArrayList<>(modifiers.size());
        for (Map.Entry<Attribute, AttributeModifier> entry : modifiers.entries()) {
            AttributeModifier modifier = entry.getValue();
            Map<String, String> map = new LinkedHashMap<>();
            map.put("attribute", entry.getKey().getKey().asMinimalString());
            map.put("key", modifier.getKey().toString());
            map.put("value", NumberUtils.simpleFormat(modifier.getAmount()));
            if (modifier.getOperation() != AttributeModifier.Operation.ADD_NUMBER) {
                map.put("operation", modifier.getOperation().name().toLowerCase(Locale.ROOT));
            }
            if (!modifier.getSlotGroup().equals(EquipmentSlotGroup.ANY)) {
                map.put("slot", modifier.getSlotGroup().toString());
            }
            entries.add(Parameters.formatMap(map));
        }
        return new AttributesInst(LinkedHashMultimap.create(modifiers), String.join("; ", entries));
    }

    private record AttributesInst(
            @NotNull Multimap<Attribute, AttributeModifier> modifiers,
            @NotNull String value
    ) implements Instance {
        public static final AttributesInst EMPTY = new AttributesInst(LinkedHashMultimap.create(), "");

        @Override
        public void apply(@NotNull ItemMeta meta) {
            for (Map.Entry<Attribute, AttributeModifier> entry : modifiers.entries()) {
                Attribute attribute = entry.getKey();
                AttributeModifier modifier = entry.getValue();
                Collection<AttributeModifier> existing = meta.getAttributeModifiers(attribute);
                if (existing != null) {
                    for (AttributeModifier current : List.copyOf(existing)) {
                        if (current.getKey().equals(modifier.getKey())) {
                            meta.removeAttributeModifier(attribute, current);
                        }
                    }
                }
                meta.addAttributeModifier(attribute, modifier);
            }
        }

        @Override
        public boolean isSimilar(@NotNull ItemMeta meta) {
            if (modifiers.isEmpty()) {
                return !meta.hasAttributeModifiers();
            }
            Multimap<Attribute, AttributeModifier> existing = meta.getAttributeModifiers();
            return modifiers.equals(existing);
        }

        @Override
        public @NotNull String getName() {
            return "attributes";
        }

        @Override
        public @NotNull String asString() {
            return value;
        }
    }
}
