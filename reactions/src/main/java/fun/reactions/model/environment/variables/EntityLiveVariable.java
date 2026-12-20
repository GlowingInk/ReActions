package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import fun.reactions.util.mob.EntityUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class EntityLiveVariable extends LiveVariable {
    public static final Type TYPE = Type.of("entity", EntityLiveVariable::fromKey);

    private static final List<String> SNAPSHOT_KEYS = List.of(
            "x", "y", "z", "world", "location",
            "type", "name", "uuid", "network_id",
            "origin", "spawn_reason", "is_loaded", "is_alive"
    );

    private final @NotNull UUID uuid;
    private @Nullable Entity entity;

    public EntityLiveVariable(@NotNull Entity entity) {
        this.uuid = entity.getUniqueId();
        this.entity = entity;
    }

    private EntityLiveVariable(@NotNull UUID uuid) {
        this.uuid = uuid;
        this.entity = null;
    }

    public @Nullable Entity entity() {
        if (entity != null && entity.isInWorld()) return entity;
        entity = Bukkit.getServer().getEntity(uuid);
        return entity;
    }

    @Override
    public @NotNull String typeId() {
        return TYPE.getName();
    }

    @Override
    public @NotNull String storageKey() {
        return uuid.toString();
    }

    public static @Nullable EntityLiveVariable fromKey(@NotNull String key) {
        if (key.isEmpty()) return null;
        try {
            return new EntityLiveVariable(UUID.fromString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static @NotNull String resolve(@NotNull Entity entity, @NotNull String path) {
        if (path.isEmpty()) return entity.getType().name();
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            Location loc = entity.getLocation();
            return LocationLiveVariable.resolve(
                    loc,
                    LocationLiveVariable.hasDirection(loc),
                    index == -1 ? "" : path.substring(index + 1)
            );
        }
        if (head.equals("origin")) {
            Location origin = entity.getOrigin();
            if (origin == null) return "";
            return LocationLiveVariable.resolve(
                    origin,
                    LocationLiveVariable.hasDirection(origin),
                    index == -1 ? "" : path.substring(index + 1)
            );
        }
        if (index != -1) return "";
        return switch (head) {
            case "x" -> Integer.toString(entity.getLocation().getBlockX());
            case "y" -> Integer.toString(entity.getLocation().getBlockY());
            case "z" -> Integer.toString(entity.getLocation().getBlockZ());
            case "world" -> entity.getWorld().getName();
            case "type" -> entity.getType().name();
            case "spawn_reason" -> {
                CreatureSpawnEvent.SpawnReason reason = entity.getEntitySpawnReason();
                yield reason == null ? "" : reason.name();
            }
            case "name" -> EntityUtils.getEntityDisplayName(entity);
            case "uuid" -> entity.getUniqueId().toString();
            case "network_id" -> Integer.toString(entity.getEntityId());
            case "is_loaded" -> Boolean.toString(entity.isInWorld());
            case "is_alive" -> Boolean.toString(!entity.isDead());
            case "self" -> new EntityLiveVariable(entity).asParameters().toString();
            default -> "";
        };
    }

    public static boolean hasPath(@NotNull Entity entity, @NotNull String path) {
        if (path.isEmpty()) return true;
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return index == -1 || LocationLiveVariable.hasPath(path.substring(index + 1));
        }
        if (head.equals("origin")) {
            return entity.getOrigin() != null && (index == -1 || LocationLiveVariable.hasPath(path.substring(index + 1)));
        }
        if (index != -1) return false;
        return switch (head) {
            case "x", "y", "z", "world", "type", "name", "uuid", "network_id", "is_loaded", "is_alive", "self" -> true;
            case "spawn_reason" -> entity.getEntitySpawnReason() != null;
            default -> false;
        };
    }

    @Override
    public @NotNull String get() {
        Entity resolved = entity();
        return resolved == null ? "" : resolved.getType().name();
    }

    @Override
    protected @NotNull List<String> snapshotKeys() {
        return SNAPSHOT_KEYS;
    }

    @Override
    protected @Nullable Variable lookupChild(@NotNull String key) {
        if (key.equals("uuid")) {
            return Variable.value(storageKey());
        }
        Entity resolved = entity();
        if (key.equals("is_loaded")) {
            return Variable.value(Boolean.toString(resolved != null));
        }
        if (resolved == null) return null;
        return switch (key) {
            case "x" -> Variable.value(Integer.toString(resolved.getLocation().getBlockX()));
            case "y" -> Variable.value(Integer.toString(resolved.getLocation().getBlockY()));
            case "z" -> Variable.value(Integer.toString(resolved.getLocation().getBlockZ()));
            case "world" -> Variable.value(resolved.getWorld().getName());
            case "type" -> Variable.value(resolved.getType());
            case "spawn_reason" -> {
                CreatureSpawnEvent.SpawnReason spawnReason = resolved.getEntitySpawnReason();
                yield spawnReason == null ? null : Variable.value(spawnReason);
            }
            case "name" -> Variable.value(EntityUtils.getEntityDisplayName(resolved));
            case "origin" -> {
                Location origin = resolved.getOrigin();
                yield origin == null ? null : new LocationLiveVariable(origin);
            }
            case "location" -> new LocationLiveVariable(resolved.getLocation());
            case "network_id" -> Variable.value(resolved.getEntityId());
            case "is_alive" -> Variable.value(Boolean.toString(!resolved.isDead()));
            default -> null;
        };
    }
}
