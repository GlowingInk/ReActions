package fun.reactions.model.environment.variables;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.*;

public class BlockLiveVariableTest {
    private static BlockLiveVariable createBlockVar() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        Block block = mock(Block.class);
        when(block.getType()).thenReturn(Material.STONE);
        when(block.getX()).thenReturn(1);
        when(block.getY()).thenReturn(2);
        when(block.getZ()).thenReturn(3);
        when(block.getWorld()).thenReturn(world);
        when(block.getLocation()).thenReturn(new Location(world, 1, 2, 3));
        return new BlockLiveVariable(block);
    }

    @DataProvider
    public Object[][] resolveData() {
        return new Object[][] {
                {"", "STONE"},
                {"x", "1"},
                {"type", "STONE"},
                {"world", "world"},
                {"location", "world,1,2,3"},
                {"location:x", "1"},
                {"location:world", "world"}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(String path, String expected) {
        assertEquals(createBlockVar().resolve(path), expected);
    }

    @Test
    public void lazyFromKeyTest() {
        BlockLiveVariable var = BlockLiveVariable.fromKey("unloaded_world,10,64,-5");
        assertNotNull(var);
        assertEquals(var.storageKey(), "unloaded_world,10,64,-5");
        assertEquals(var.resolve("world"), "unloaded_world");
        assertEquals(var.resolve("x"), "10");
        assertEquals(var.resolve("y"), "64");
        assertEquals(var.resolve("z"), "-5");
        assertEquals(var.resolve("location"), "unloaded_world,10,64,-5");
        assertNull(BlockLiveVariable.fromKey("bad_key"));
    }
}
