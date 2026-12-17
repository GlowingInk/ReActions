package fun.reactions.model.environment.context;

import fun.reactions.ReActions;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.variables.BlockVariable;
import fun.reactions.model.environment.variables.EntityVariable;
import fun.reactions.model.environment.variables.ItemVariable;
import fun.reactions.model.environment.variables.LocationVariable;
import fun.reactions.util.item.ItemManager;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.ObjDoubleConsumer;

final class ContextStructs {
    private ContextStructs() { }

    static @NotNull ItemManager items(@Nullable ReActions.Platform platform) {
        return platform != null ? platform.getItems() : ReActions.getItems();
    }

    static @NotNull String locationString(@NotNull Location loc, boolean hasDirection) {
        return hasDirection
                ? LocationUtils.locationToString(loc)
                : loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    static boolean locationHasDirection(@NotNull Location loc) {
        return loc.getYaw() != 0 || loc.getPitch() != 0;
    }

    static @NotNull String resolveLocation(@NotNull Location loc, boolean hasDirection, @NotNull String path) {
        if (path.isEmpty()) return locationString(loc, hasDirection);
        if (path.indexOf(':') != -1) return "";
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "x" -> Integer.toString(loc.getBlockX());
            case "y" -> Integer.toString(loc.getBlockY());
            case "z" -> Integer.toString(loc.getBlockZ());
            case "world" -> loc.getWorld().getName();
            case "yaw" -> Float.toString(loc.getYaw());
            case "pitch" -> Float.toString(loc.getPitch());
            case "self" -> Parameters.fromMap(Map.of(
                    "x", Integer.toString(loc.getBlockX()),
                    "y", Integer.toString(loc.getBlockY()),
                    "z", Integer.toString(loc.getBlockZ()),
                    "world", loc.getWorld().getName(),
                    "yaw", Float.toString(loc.getYaw()),
                    "pitch", Float.toString(loc.getPitch())
            )).toString();
            default -> "";
        };
    }

    static boolean hasLocation(@NotNull String path) {
        if (path.isEmpty()) return true;
        if (path.indexOf(':') != -1) return false;
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "x", "y", "z", "world", "yaw", "pitch", "self" -> true;
            default -> false;
        };
    }

    static @Nullable Location updateLocation(@NotNull Location current, @NotNull String path, @NotNull String value) {
        if (path.isEmpty()) return LocationUtils.parseLocation(value);
        if (path.indexOf(':') != -1) return null;
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "x" -> cloneWithDouble(current, value, Location::setX);
            case "y" -> cloneWithDouble(current, value, Location::setY);
            case "z" -> cloneWithDouble(current, value, Location::setZ);
            case "yaw" -> cloneWithDouble(current, value, (loc, v) -> loc.setYaw((float) v));
            case "pitch" -> cloneWithDouble(current, value, (loc, v) -> loc.setPitch((float) v));
            case "world" -> {
                World world = Bukkit.getWorld(value);
                if (world == null) yield null;
                Location copy = current.clone();
                copy.setWorld(world);
                yield copy;
            }
            default -> null;
        };
    }

    private static @Nullable Location cloneWithDouble(
            @NotNull Location current,
            @NotNull String value,
            @NotNull ObjDoubleConsumer<Location> mutator
    ) {
        OptionalDouble parsed = NumberUtils.parseDouble(value);
        if (parsed.isEmpty()) return null;
        Location copy = current.clone();
        mutator.accept(copy, parsed.getAsDouble());
        return copy;
    }

    static @NotNull String resolveBlock(@NotNull Block block, @NotNull String path) {
        if (path.isEmpty()) return block.getType().name();
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return resolveLocation(block.getLocation(), false, index == -1 ? "" : path.substring(index + 1));
        }
        if (index != -1) return "";
        return switch (head) {
            case "x" -> Integer.toString(block.getX());
            case "y" -> Integer.toString(block.getY());
            case "z" -> Integer.toString(block.getZ());
            case "world" -> block.getWorld().getName();
            case "type" -> block.getType().name();
            case "data" -> block.getBlockData().getAsString(true);
            case "self" -> new BlockVariable(block).asParameters().toString();
            default -> "";
        };
    }

    static boolean hasBlock(@NotNull String path) {
        if (path.isEmpty()) return true;
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return index == -1 || hasLocation(path.substring(index + 1));
        }
        if (index != -1) return false;
        return switch (head) {
            case "x", "y", "z", "world", "type", "data", "self" -> true;
            default -> false;
        };
    }

    static @NotNull String resolveEntity(@NotNull Entity entity, @NotNull String path) {
        if (path.isEmpty()) return entity.getType().name();
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            Location loc = entity.getLocation();
            return resolveLocation(loc, locationHasDirection(loc), index == -1 ? "" : path.substring(index + 1));
        }
        if (head.equals("origin")) {
            Location origin = entity.getOrigin();
            if (origin == null) return "";
            return resolveLocation(origin, locationHasDirection(origin), index == -1 ? "" : path.substring(index + 1));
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
            case "self" -> new EntityVariable(entity).asParameters().toString();
            default -> "";
        };
    }

    static boolean hasEntity(@NotNull Entity entity, @NotNull String path) {
        if (path.isEmpty()) return true;
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return index == -1 || hasLocation(path.substring(index + 1));
        }
        if (head.equals("origin")) {
            return entity.getOrigin() != null && (index == -1 || hasLocation(path.substring(index + 1)));
        }
        if (index != -1) return false;
        return switch (head) {
            case "x", "y", "z", "world", "type", "name", "uuid", "network_id", "self" -> true;
            case "spawn_reason" -> entity.getEntitySpawnReason() != null;
            default -> false;
        };
    }

    static @NotNull String resolveItem(@NotNull ItemStack item, @NotNull ItemManager items, @NotNull String path) {
        if (path.isEmpty()) return items.fromItemStack(item).asString();
        if (path.indexOf(':') != -1) return "";
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "type" -> item.getType().name();
            case "amount" -> Integer.toString(item.getAmount());
            case "self" -> itemParameters(item, items).toString();
            default -> items.fromItemStack(item).asParameters().getString(path, "");
        };
    }

    static boolean hasItem(@NotNull ItemStack item, @NotNull ItemManager items, @NotNull String path) {
        if (path.isEmpty()) return true;
        if (path.indexOf(':') != -1) return false;
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "type", "amount", "self" -> true;
            default -> items.fromItemStack(item).asParameters().contains(path);
        };
    }

    private static @NotNull Parameters itemParameters(@NotNull ItemStack item, @NotNull ItemManager items) {
        Parameters base = items.fromItemStack(item).asParameters();
        Map<String, String> map = new HashMap<>(base.keys().size() + 2);
        for (String key : base.keys()) {
            map.put(key, base.getString(key));
        }
        map.putIfAbsent("type", item.getType().name());
        map.putIfAbsent("amount", Integer.toString(item.getAmount()));
        return Parameters.fromMap(map);
    }

    static @NotNull Variable materializeLocation(@NotNull Location loc, @Nullable Boolean fixedDirection) {
        if (fixedDirection == null) return new LocationVariable(loc);
        // LocationVariable(Location) checks yaw/pitch; LocationVariable(Block) forces no-direction.
        if (!fixedDirection) {
            Location flat = loc.clone();
            flat.setYaw(0);
            flat.setPitch(0);
            return new LocationVariable(flat);
        }
        return new LocationVariable(loc);
    }

    static @NotNull Variable materializeBlock(@NotNull Block block) {
        return new BlockVariable(block);
    }

    static @NotNull Variable materializeEntity(@NotNull Entity entity) {
        return new EntityVariable(entity);
    }

    static @NotNull Variable materializeItem(@NotNull ItemStack item) {
        return new ItemVariable(item);
    }
}
