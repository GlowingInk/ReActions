package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.ObjDoubleConsumer;

public final class LocationLiveVariable extends LiveVariable {
    public static final Type TYPE = Type.of("location", LocationLiveVariable::fromKey);

    private static final List<String> SNAPSHOT_KEYS = List.of("x", "y", "z", "world", "yaw", "pitch");

    private final @Nullable Location location;
    private final @Nullable String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final boolean hasDirection;

    public LocationLiveVariable(@NotNull Location location) {
        this(location, hasDirection(location));
    }

    public LocationLiveVariable(@NotNull Block block) {
        this(block.getLocation(), false);
    }

    public LocationLiveVariable(@NotNull Location location, boolean hasDirection) {
        this.location = location;
        this.worldName = null;
        this.x = 0;
        this.y = 0;
        this.z = 0;
        this.yaw = 0;
        this.pitch = 0;
        this.hasDirection = hasDirection;
    }

    LocationLiveVariable(
            @NotNull String worldName,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            boolean hasDirection
    ) {
        this.location = null;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.hasDirection = hasDirection;
    }

    public @Nullable Location location() {
        if (location != null) return location;
        World world = Bukkit.getWorld(worldName);
        return world == null ? null : new Location(world, x, y, z, yaw, pitch);
    }

    @Override
    public @NotNull String typeId() {
        return TYPE.getName();
    }

    @Override
    public @NotNull String storageKey() {
        String world = location != null ? location.getWorld().getName() : worldName;
        double lx = location != null ? location.getX() : x;
        double ly = location != null ? location.getY() : y;
        double lz = location != null ? location.getZ() : z;
        if (hasDirection) {
            float lyaw = location != null ? location.getYaw() : yaw;
            float lpitch = location != null ? location.getPitch() : pitch;
            return world + "," +
                    NumberUtils.trimDouble(lx) + "," +
                    NumberUtils.trimDouble(ly) + "," +
                    NumberUtils.trimDouble(lz) + "," +
                    (float) NumberUtils.trimDouble(lyaw) + "," +
                    (float) NumberUtils.trimDouble(lpitch);
        }
        return world + "," +
                NumberUtils.simpleFormat(NumberUtils.trimDouble(lx)) + "," +
                NumberUtils.simpleFormat(NumberUtils.trimDouble(ly)) + "," +
                NumberUtils.simpleFormat(NumberUtils.trimDouble(lz));
    }

    public static @Nullable LocationLiveVariable fromKey(@NotNull String key) {
        if (key.isEmpty()) return null;
        String[] parts = key.split(",");
        if (parts.length != 4 && parts.length != 6) return null;
        if (parts[0].isEmpty()) return null;
        OptionalDouble x = NumberUtils.parseDouble(parts[1]);
        OptionalDouble y = NumberUtils.parseDouble(parts[2]);
        OptionalDouble z = NumberUtils.parseDouble(parts[3]);
        if (x.isEmpty() || y.isEmpty() || z.isEmpty()) return null;
        float yaw = 0;
        float pitch = 0;
        boolean hasDirection = parts.length == 6;
        if (hasDirection) {
            OptionalDouble parsedYaw = NumberUtils.parseDouble(parts[4]);
            OptionalDouble parsedPitch = NumberUtils.parseDouble(parts[5]);
            if (parsedYaw.isEmpty() || parsedPitch.isEmpty()) return null;
            yaw = (float) parsedYaw.getAsDouble();
            pitch = (float) parsedPitch.getAsDouble();
        }
        return new LocationLiveVariable(parts[0], x.getAsDouble(), y.getAsDouble(), z.getAsDouble(), yaw, pitch, hasDirection);
    }

    public static boolean hasDirection(@NotNull Location loc) {
        return loc.getYaw() != 0 || loc.getPitch() != 0;
    }

    public static @NotNull String format(@NotNull Location loc, boolean hasDirection) {
        return hasDirection
                ? LocationUtils.locationToString(loc)
                : loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    public static @NotNull String resolve(@NotNull Location loc, boolean hasDirection, @NotNull String path) {
        if (path.isEmpty()) return format(loc, hasDirection);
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

    public static boolean hasPath(@NotNull String path) {
        if (path.isEmpty()) return true;
        if (path.indexOf(':') != -1) return false;
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "x", "y", "z", "world", "yaw", "pitch", "self" -> true;
            default -> false;
        };
    }

    public static @Nullable Location update(@NotNull Location current, @NotNull String path, @NotNull String value) {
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

    @Override
    public @NotNull String get() {
        if (location != null) {
            return format(location, hasDirection);
        }
        if (hasDirection) {
            return worldName + "," +
                    NumberUtils.trimDouble(x) + "," +
                    NumberUtils.trimDouble(y) + "," +
                    NumberUtils.trimDouble(z) + "," +
                    (float) NumberUtils.trimDouble(yaw) + "," +
                    (float) NumberUtils.trimDouble(pitch);
        }
        return worldName + "," + Location.locToBlock(x) + "," + Location.locToBlock(y) + "," + Location.locToBlock(z);
    }

    @Override
    protected @NotNull List<String> snapshotKeys() {
        return SNAPSHOT_KEYS;
    }

    @Override
    protected @Nullable Variable lookupChild(@NotNull String key) {
        return switch (key) {
            case "x" -> Variable.value(Integer.toString(location != null ? location.getBlockX() : Location.locToBlock(x)));
            case "y" -> Variable.value(Integer.toString(location != null ? location.getBlockY() : Location.locToBlock(y)));
            case "z" -> Variable.value(Integer.toString(location != null ? location.getBlockZ() : Location.locToBlock(z)));
            case "world" -> Variable.value(location != null ? location.getWorld().getName() : worldName);
            case "yaw" -> Variable.value(Float.toString(location != null ? location.getYaw() : yaw));
            case "pitch" -> Variable.value(Float.toString(location != null ? location.getPitch() : pitch));
            default -> null;
        };
    }
}
