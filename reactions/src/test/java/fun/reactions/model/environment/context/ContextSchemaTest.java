package fun.reactions.model.environment.context;

import fun.reactions.ReActions;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.Variables;
import fun.reactions.module.basic.activators.CommandActivator;
import fun.reactions.module.basic.activators.MessageActivator;
import fun.reactions.util.item.ItemManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.*;

public class ContextSchemaTest {
    private static final class SampleContext implements Cancellable {
        boolean cancelled;
        double damage = 5.0;
        Location to;
        final Block block;
        final Entity entity;

        SampleContext(Location to, Block block) {
            this(to, block, null);
        }

        SampleContext(Location to, Block block, Entity entity) {
            this.to = to;
            this.block = block;
            this.entity = entity;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public void setCancelled(boolean cancel) {
            this.cancelled = cancel;
        }
    }

    private static final ContextSchema<SampleContext> SCHEMA = ContextSchema.<SampleContext>builder()
            .cancellable()
            .doubleVar("damage", c -> c.damage, (c, v) -> c.damage = v)
            .var("source", _ -> "ENTITY")
            .location("loc_to", c -> c.to, (c, loc) -> c.to = loc)
            .alias("location_to", "loc_to")
            .block("block", c -> c.block)
            .entity("entity", c -> c.entity)
            .dynamic(new DynamicContextVars<>() {
                @Override
                public boolean has(@NotNull SampleContext context, @NotNull String path) {
                    return path.equalsIgnoreCase("dyn1");
                }

                @Override
                public @Nullable String resolve(@NotNull SampleContext context, @NotNull String path) {
                    return path.equalsIgnoreCase("dyn1") ? "hello" : null;
                }

                @Override
                public void materialize(@NotNull SampleContext context, @NotNull Map<String, Variable> out) {
                    out.put("dyn1", Variable.value("hello"));
                }
            })
            .build();

    private static World mockWorld() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        return world;
    }

    private static SampleContext createContext() {
        World world = mockWorld();
        Block block = mock(Block.class);
        BlockData data = mock(BlockData.class);
        when(data.getAsString(true)).thenReturn("minecraft:stone");
        when(block.getType()).thenReturn(Material.STONE);
        when(block.getWorld()).thenReturn(world);
        when(block.getX()).thenReturn(1);
        when(block.getY()).thenReturn(2);
        when(block.getZ()).thenReturn(3);
        when(block.getLocation()).thenReturn(new Location(world, 1, 2, 3));
        when(block.getBlockData()).thenReturn(data);
        Entity entity = mock(Entity.class);
        when(entity.getUniqueId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        when(entity.isInWorld()).thenReturn(true);
        when(entity.getType()).thenReturn(EntityType.ZOMBIE);
        when(entity.getWorld()).thenReturn(world);
        when(entity.getLocation()).thenReturn(new Location(world, 4, 5, 6));
        return new SampleContext(new Location(world, 10, 64, -5), block, entity);
    }

    @DataProvider
    public Object[][] resolveData() {
        return new Object[][] {
                {"cancel_event", "false"},
                {"damage", "5.0"},
                {"source", "ENTITY"},
                {"loc_to:x", "10"},
                {"location_to:z", "-5"},
                {"block:location:world", "world"},
                {"block:type", "STONE"},
                {"entity:type", "ZOMBIE"},
                {"entity:is_loaded", "true"},
                {"entity:is_alive", "true"},
                {"dyn1", "hello"},
                {"missing", null}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(String path, @Nullable String expected) {
        Variables vars = new Variables(SCHEMA, createContext());
        assertEquals(vars.resolve(path), expected);
    }

    @DataProvider
    public Object[][] hasData() {
        return new Object[][] {
                {"block:data", true},
                {"entity:is_loaded", true},
                {"entity:is_alive", true},
                {"dyn1", true},
                {"block:missing", false},
                {"entity:missing", false},
                {"missing", false}
        };
    }

    @Test(dataProvider = "hasData")
    public void hasTest(String path, boolean expected) {
        Variables vars = new Variables(SCHEMA, createContext());
        assertEquals(vars.has(path), expected);
    }

    @Test
    public void setTest() {
        SampleContext ctx = createContext();
        Variables vars = new Variables(SCHEMA, ctx);

        vars.set("cancel_event", "true");
        assertTrue(ctx.isCancelled());
        assertEquals(vars.resolve("cancel_event"), "true");

        vars.set("damage", "not-a-number");
        assertEquals(ctx.damage, 5.0);
        assertEquals(vars.resolve("damage"), "5.0");

        vars.set("damage", "12.5");
        assertEquals(ctx.damage, 12.5);
        assertEquals(vars.resolve("damage"), "12.5");

        assertTrue(vars.setPath("loc_to:x", "42"));
        assertEquals(ctx.to.getBlockX(), 42);
        assertEquals(vars.resolve("location_to:x"), "42");
        assertEquals(vars.resolve("loc_to"), "world,42,64,-5");

        assertFalse(vars.setPath("loc_to:missing", "123"));
        assertEquals(vars.resolve("loc_to:x"), "42");
    }

    @Test
    public void optionalVarTest() {
        int[] calls = {0};
        ContextSchema<String> schema = ContextSchema.<String>builder()
                .optionalVar("opt", s -> {
                    calls[0]++;
                    return s.isEmpty() ? null : s;
                })
                .build();

        assertEquals(new Variables(schema, "ok").resolve("opt"), "ok");
        assertEquals(calls[0], 1);

        assertNull(new Variables(schema, "").resolve("opt"));
        assertEquals(calls[0], 2);
    }

    @Test
    public void itemAndPlatformVarTest() {
        ReActions.Platform platform = mock(ReActions.Platform.class);
        ItemManager items = mock(ItemManager.class);
        ItemStack sword = mock(ItemStack.class);
        when(sword.getType()).thenReturn(Material.DIAMOND_SWORD);
        when(sword.getAmount()).thenReturn(1);
        ItemStack replacement = mock(ItemStack.class);
        when(items.asItemStack("EMERALD")).thenReturn(replacement);
        when(items.asString(sword)).thenReturn("DIAMOND_SWORD");
        when(platform.getItems()).thenReturn(items);

        ContextSchema<ItemStack[]> schema = ContextSchema.<ItemStack[]>builder()
                .item("item", arr -> arr[0], (arr, stack) -> arr[0] = stack, true)
                .platformVar("itemkey", (arr, p) -> p.getItems().asString(arr[0]))
                .build();

        ItemStack[] holder = {sword};
        Variables vars = new Variables(schema, holder, platform);
        assertEquals(vars.resolve("item:type"), "DIAMOND_SWORD");
        assertEquals(vars.resolve("itemkey"), "DIAMOND_SWORD");

        vars.set("item", "EMERALD");
        assertSame(holder[0], replacement);
    }

    @DataProvider
    public Object[][] messageSchemaData() {
        return new Object[][] {
                {"word1", "pay"},
                {"word2", "42"},
                {"wnum2", "42"},
                {"num1", "42"},
                {"int1", "42"},
                {"word-count", "3"},
                {"num-count", "2"},
                {"int-count", "1"}
        };
    }

    @Test(dataProvider = "messageSchemaData")
    public void messageSchemaTest(String key, String expected) {
        MessageActivator.Input input = new MessageActivator.Input(mock(Player.class), MessageActivator.Source.CHAT_INPUT, "pay 42 3.5");
        assertEquals(new Variables(new MessageActivator.Type().getContextSchema(), input).resolve(key), expected);
    }

    @Test
    public void messageSchemaWriteTest() {
        MessageActivator.Input input = new MessageActivator.Input(mock(Player.class), MessageActivator.Source.CHAT_INPUT, "pay 42 3.5");
        Variables vars = new Variables(new MessageActivator.Type().getContextSchema(), input);

        assertEquals(vars.fork().resolve("word3"), "3.5");
        vars.set("message", "edited");
        vars.set("cancel_event", "true");
        assertEquals(input.message(), "edited");
        assertTrue(input.isCancelled());
    }

    @DataProvider
    public Object[][] commandSchemaData() {
        return new Object[][] {
                {"prefix", "rea"},
                {"label", "help"},
                {"arg0", "rea:help"},
                {"arg1", "flags"},
                {"args1", "flags page 2"},
                {"argscount", "3"}
        };
    }

    @Test(dataProvider = "commandSchemaData")
    public void commandSchemaTest(String key, String expected) {
        CommandActivator.Input input = new CommandActivator.Input(mock(Player.class), mock(CommandSender.class), "rea:help flags page 2");
        assertEquals(new Variables(CommandActivator.TYPE.getContextSchema(), input).resolve(key), expected);
    }

    @Test
    public void commandSchemaWriteAndForkTest() {
        CommandActivator.Input input = new CommandActivator.Input(mock(Player.class), mock(CommandSender.class), "rea:help flags page 2");
        Variables vars = new Variables(CommandActivator.TYPE.getContextSchema(), input);

        assertEquals(vars.fork().resolve("args2"), "page 2");
        vars.set("cancel_event", "true");
        assertTrue(input.isCancelled());
    }

    @Test
    public void forkTest() {
        SampleContext ctx = new SampleContext(new Location(mockWorld(), 1, 2, 3), null);
        Variables vars = new Variables(SCHEMA, ctx);

        vars.set("source", "CUSTOM_SHADOW");
        vars.set("extra", "value");

        Variables forked = vars.fork();
        forked.set("cancel_event", "true");
        forked.set("damage", "99");
        forked.set("extra", "changed");

        assertFalse(ctx.isCancelled());
        assertEquals(ctx.damage, 5.0);
        assertEquals(vars.resolve("extra"), "value");

        assertEquals(forked.resolve("dyn1"), "hello");
        assertEquals(forked.resolve("source"), "CUSTOM_SHADOW");
        assertEquals(forked.resolve("damage"), "99");
        assertEquals(forked.resolve("location_to:x"), "1");
    }
}
