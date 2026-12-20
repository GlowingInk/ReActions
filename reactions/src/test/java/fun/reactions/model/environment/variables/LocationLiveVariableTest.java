package fun.reactions.model.environment.variables;

import fun.reactions.util.location.LocationUtils;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.*;

public class LocationLiveVariableTest {
    private static World mockWorld() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        return world;
    }

    @DataProvider
    public Object[][] resolveData() {
        Location location = new Location(mockWorld(), 1, 2, 3, 90f, 45f);
        return new Object[][] {
                {location, "", LocationUtils.locationToString(location)},
                {location, "x", "1"},
                {location, "y", "2"},
                {location, "z", "3"},
                {location, "world", "world"},
                {location, "yaw", "90.0"},
                {location, "pitch", "45.0"}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(Location location, String path, String expected) {
        assertEquals(new LocationLiveVariable(location).resolve(path), expected);
    }

    @Test
    public void zeroDirectionTest() {
        Location location = new Location(mockWorld(), 1, 2, 3);
        assertEquals(new LocationLiveVariable(location).get(), "world,1,2,3");

        Block block = mock(Block.class);
        when(block.getLocation()).thenReturn(location);
        LocationLiveVariable fromBlock = new LocationLiveVariable(block);
        assertEquals(fromBlock.get(), "world,1,2,3");
        assertEquals(fromBlock.resolve("x"), "1");
    }

    @Test
    public void fractionalStorageKeyAndLazyFromKeyTest() {
        Location fractional = new Location(mockWorld(), 10.5, 64.25, -3.75);
        LocationLiveVariable var = new LocationLiveVariable(fractional);
        assertEquals(var.get(), "world,10,64,-4");
        assertEquals(var.storageKey(), "world,10.5,64.25,-3.75");

        LocationLiveVariable restored = LocationLiveVariable.fromKey(var.storageKey());
        assertNotNull(restored);
        assertEquals(restored.storageKey(), "world,10.5,64.25,-3.75");
        assertEquals(restored.get(), "world,10,64,-4");
        assertEquals(restored.resolve("world"), "world");
        assertEquals(restored.resolve("x"), "10");
        assertEquals(restored.resolve("y"), "64");
        assertEquals(restored.resolve("z"), "-4");
        assertNull(LocationLiveVariable.fromKey("bad_key"));
    }
}
