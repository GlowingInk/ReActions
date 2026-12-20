package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import fun.reactions.util.num.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

public final class BlockLiveVariable extends LiveVariable {
    public static final Type TYPE = Type.of("block", BlockLiveVariable::fromKey);

    private static final List<String> SNAPSHOT_KEYS = List.of("x", "y", "z", "world", "type", "location", "data");

    private final @Nullable Block block;
    private final @NotNull String worldName;
    private final int x;
    private final int y;
    private final int z;

    public BlockLiveVariable(@NotNull Block block) {
        this.block = block;
        this.worldName = block.getWorld().getName();
        this.x = block.getX();
        this.y = block.getY();
        this.z = block.getZ();
    }

    private BlockLiveVariable(@NotNull String worldName, int x, int y, int z) {
        this.block = null;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public @Nullable Block block() {
        if (block != null) return block;
        World world = Bukkit.getWorld(worldName);
        return world == null ? null : world.getBlockAt(x, y, z);
    }

    @Override
    public @NotNull String typeId() {
        return TYPE.getName();
    }

    @Override
    public @NotNull String storageKey() {
        return worldName + "," + x + "," + y + "," + z;
    }

    public static @Nullable BlockLiveVariable fromKey(@NotNull String key) {
        String[] parts = key.split(",");
        if (parts.length != 4 || parts[0].isEmpty()) return null;
        OptionalInt x = NumberUtils.parseInteger(parts[1]);
        OptionalInt y = NumberUtils.parseInteger(parts[2]);
        OptionalInt z = NumberUtils.parseInteger(parts[3]);
        if (x.isEmpty() || y.isEmpty() || z.isEmpty()) return null;
        return new BlockLiveVariable(parts[0], x.getAsInt(), y.getAsInt(), z.getAsInt());
    }

    public static @NotNull String resolve(@NotNull Block block, @NotNull String path) {
        if (path.isEmpty()) return block.getType().name();
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return LocationLiveVariable.resolve(block.getLocation(), false, index == -1 ? "" : path.substring(index + 1));
        }
        if (index != -1) return "";
        return switch (head) {
            case "x" -> Integer.toString(block.getX());
            case "y" -> Integer.toString(block.getY());
            case "z" -> Integer.toString(block.getZ());
            case "world" -> block.getWorld().getName();
            case "type" -> block.getType().name();
            case "data" -> block.getBlockData().getAsString(true);
            case "self" -> new BlockLiveVariable(block).asParameters().toString();
            default -> "";
        };
    }

    public static boolean hasPath(@NotNull String path) {
        if (path.isEmpty()) return true;
        int index = path.indexOf(':');
        String head = (index == -1 ? path : path.substring(0, index)).toLowerCase(Locale.ROOT);
        if (head.equals("location")) {
            return index == -1 || LocationLiveVariable.hasPath(path.substring(index + 1));
        }
        if (index != -1) return false;
        return switch (head) {
            case "x", "y", "z", "world", "type", "data", "self" -> true;
            default -> false;
        };
    }

    @Override
    public @NotNull String get() {
        Block resolved = block();
        return resolved == null ? "" : resolved.getType().name();
    }

    @Override
    protected @NotNull List<String> snapshotKeys() {
        return SNAPSHOT_KEYS;
    }

    @Override
    protected @Nullable Variable lookupChild(@NotNull String key) {
        return switch (key) {
            case "x" -> Variable.value(Integer.toString(x));
            case "y" -> Variable.value(Integer.toString(y));
            case "z" -> Variable.value(Integer.toString(z));
            case "world" -> Variable.value(worldName);
            case "location" -> block != null
                    ? new LocationLiveVariable(block)
                    : new LocationLiveVariable(worldName, x, y, z, 0, 0, false);
            case "type" -> {
                Block resolved = block();
                yield resolved == null ? null : Variable.value(resolved.getType());
            }
            case "data" -> {
                Block resolved = block();
                yield resolved == null ? null : Variable.value(resolved.getBlockData().getAsString(true));
            }
            default -> null;
        };
    }
}
