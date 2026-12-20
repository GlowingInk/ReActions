package fun.reactions.model.environment.variables;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.mockito.MockedStatic;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.testng.Assert.*;

public class EntityLiveVariableTest {
    private static World mockWorld() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        return world;
    }

    private static Entity mockEntity(World world) {
        return mockEntity(world, UUID.randomUUID());
    }

    private static Entity mockEntity(World world, UUID id) {
        Entity entity = mock(Entity.class);
        when(entity.getUniqueId()).thenReturn(id);
        when(entity.isInWorld()).thenReturn(true);
        when(entity.getType()).thenReturn(EntityType.ZOMBIE);
        when(entity.getCustomName()).thenReturn("Oleg");
        when(entity.getWorld()).thenReturn(world);
        when(entity.getLocation()).thenReturn(new Location(world, 1, 2, 3));
        return entity;
    }

    @DataProvider
    public Object[][] resolveData() {
        return new Object[][] {
                {"", "ZOMBIE"},
                {"x", "1"},
                {"type", "ZOMBIE"},
                {"name", "Oleg"},
                {"world", "world"},
                {"location:x", "1"},
                {"location:world", "world"},
                {"is_loaded", "true"},
                {"is_alive", "true"}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(String path, String expected) {
        assertEquals(new EntityLiveVariable(mockEntity(mockWorld())).resolve(path), expected);
    }

    @Test
    public void liveUpdateTest() {
        World world = mockWorld();
        Entity entity = mockEntity(world);
        EntityLiveVariable var = new EntityLiveVariable(entity);

        assertEquals(var.resolve("x"), "1");
        assertEquals(var.resolve("is_alive"), "true");
        when(entity.getLocation()).thenReturn(new Location(world, 42, 64, -5));
        when(entity.isDead()).thenReturn(true);
        assertEquals(var.resolve("x"), "42");
        assertEquals(var.resolve("location:x"), "42");
        assertEquals(var.resolve("is_alive"), "false");
    }

    @Test
    public void unloadAndReloadTest() {
        World world = mockWorld();
        UUID id = UUID.randomUUID();
        Entity initial = mockEntity(world, id);
        EntityLiveVariable var = new EntityLiveVariable(initial);

        assertEquals(var.resolve("is_loaded"), "true");
        assertEquals(var.resolve("x"), "1");

        Server server = mock(Server.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);

            when(initial.isInWorld()).thenReturn(false);
            assertEquals(var.resolve("is_loaded"), "false");
            assertEquals(var.get(), "");

            Entity reloaded = mockEntity(world, id);
            when(reloaded.getLocation()).thenReturn(new Location(world, 99, 70, -10));
            when(server.getEntity(id)).thenReturn(reloaded);

            assertEquals(var.resolve("is_loaded"), "true");
            assertEquals(var.resolve("x"), "99");
        }
    }

    @Test
    public void lazyFromKeyTest() {
        UUID id = UUID.randomUUID();
        EntityLiveVariable var = EntityLiveVariable.fromKey(id.toString());
        assertNotNull(var);
        assertEquals(var.storageKey(), id.toString());
        assertEquals(var.resolve("uuid"), id.toString());
        Server server = mock(Server.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);
            assertEquals(var.resolve("is_loaded"), "false");
        }
        assertNull(EntityLiveVariable.fromKey("not-a-uuid"));
    }
}
