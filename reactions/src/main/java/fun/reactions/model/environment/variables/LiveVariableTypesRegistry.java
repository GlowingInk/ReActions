package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LiveVariableTypesRegistry {
    public static final String TYPE_KEY = "$type";
    public static final String STORAGE_KEY = "$key";

    private final Map<String, LiveVariable.Type> typeByName = new HashMap<>();

    public LiveVariableTypesRegistry() {
        registerType(EntityLiveVariable.TYPE);
        registerType(BlockLiveVariable.TYPE);
        registerType(LocationLiveVariable.TYPE);
    }

    public void registerType(@NotNull LiveVariable.Type type) {
        String lowerId = type.getName().toLowerCase(Locale.ROOT);
        if (typeByName.containsKey(lowerId)) {
            throw new IllegalStateException("Live variable type '" + lowerId + "' is already registered");
        }
        typeByName.put(lowerId, type);
    }

    public @Nullable LiveVariable read(@NotNull String typeName, @NotNull String key) {
        LiveVariable.Type type = typeByName.get(typeName.toLowerCase(Locale.ROOT));
        return type == null ? null : type.read(key);
    }

    /**
     * Reads a variable section as a {@link LiveVariable} if {@link #TYPE_KEY} and {@link #STORAGE_KEY}
     * are present, returning {@code null} when the typed variable cannot be restored; otherwise falls back to
     * {@link StructVariable#read}.
     */
    public @Nullable Variable readVariable(@NotNull ConfigurationSection section) {
        String type = section.getString(TYPE_KEY);
        String key = section.getString(STORAGE_KEY);
        if (type == null || key == null) {
            return StructVariable.read(section, this);
        }
        return read(type, key);
    }

    public static void writeSection(@NotNull ConfigurationSection section, @NotNull LiveVariable variable) {
        section.set(TYPE_KEY, variable.typeId());
        section.set(STORAGE_KEY, variable.storageKey());
    }
}
