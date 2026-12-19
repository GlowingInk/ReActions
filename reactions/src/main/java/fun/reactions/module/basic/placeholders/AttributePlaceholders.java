package fun.reactions.module.basic.placeholders;

import fun.reactions.model.environment.Environment;
import fun.reactions.placeholders.Placeholder;
import fun.reactions.util.mob.AttributeUtils;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.num.NumberUtils;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Aliased.Names({"attribute_base", "attribute_default"})
public class AttributePlaceholders implements Placeholder {
    @Override
    public @Nullable String resolve(@NotNull Environment env, @NotNull String key, @NotNull String param) {
        Player player = env.getPlayer();
        if (player == null || param.isEmpty()) return null;
        AttributeInstance instance = AttributeUtils.getInstance(player, param);
        if (instance == null) return null;
        double value = switch (key) {
            case "attribute_base" -> instance.getBaseValue();
            case "attribute_default" -> AttributeUtils.getDefaultValue(instance);
            default -> instance.getValue();
        };
        return NumberUtils.simpleFormat(value);
    }

    @Override
    public @NotNull String getName() {
        return "attribute";
    }
}
