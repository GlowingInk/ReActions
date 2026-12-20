package fun.reactions.variables;

import fun.reactions.ReActions;
import fun.reactions.model.activators.ActivatorsManager;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Comparator;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.testng.Assert.*;

public class PersistentVariablesManagerTest {
    private File dataFolder;
    private ReActions.Platform platform;
    private PersistentVariablesManager manager;

    @BeforeMethod
    public void setUp() throws IOException {
        dataFolder = Files.createTempDirectory("rea-vars-test").toFile();
        platform = mockPlatform(dataFolder);
    }

    @AfterMethod
    public void tearDown() throws IOException {
        if (manager != null) {
            manager.shutdown();
            manager = null;
        }
        try (var paths = Files.walk(dataFolder.toPath())) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }

    @DataProvider
    public Object[][] persistenceData() {
        return new Object[][] {
                {"", "plain", "", "PLAIN", "a:1 b:2"},
                {"Steve", "score", "steve", "Score", "42"},
                {"o".repeat(300), "k".repeat(400), "O".repeat(300), "K".repeat(400), "long-value"}
        };
    }

    @Test(dataProvider = "persistenceData")
    public void persistenceTest(
            String player,
            String key,
            String lookupPlayer,
            String lookupKey,
            String value
    ) {
        manager = new PersistentVariablesManager(platform);
        manager.init();
        manager.setVariable(player, key, value);
        assertEquals(manager.getVariable(lookupPlayer, lookupKey), value);
        manager.shutdown();

        manager = new PersistentVariablesManager(platform);
        assertTrue(manager.load());
        assertEquals(manager.getVariable(lookupPlayer, lookupKey), value);
    }

    @Test
    public void removeTest() {
        manager = new PersistentVariablesManager(platform);
        manager.init();
        manager.setVariable("", "a", "1");
        manager.setVariable("", "b", "2");
        assertEquals(manager.size(), 2);

        assertTrue(manager.removeVariable("", "A"));
        assertFalse(manager.removeVariable("", "missing"));
        assertNull(manager.getVariable("", "a"));
        assertEquals(manager.size(), 1);
        manager.shutdown();

        manager = new PersistentVariablesManager(platform);
        assertTrue(manager.load());
        assertNull(manager.getVariable("", "a"));
        assertEquals(manager.getVariable("", "b"), "2");
    }

    @Test
    public void widenColumnsTest() throws Exception {
        File dbBase = new File(dataFolder, "variables");
        try (
                Connection connection = DriverManager.getConnection("jdbc:h2:file:" + dbBase.getAbsolutePath() + ";AUTO_SERVER=FALSE");
                Statement statement = connection.createStatement()
        ) {
            statement.execute(
                    """
                    CREATE TABLE variables (
                        owner VARCHAR(255) NOT NULL,
                        var VARCHAR(255) NOT NULL,
                        val CLOB NOT NULL,
                        PRIMARY KEY (owner, var)
                    )
                    """
            );
            statement.execute("INSERT INTO variables VALUES ('', 'existing', 'kept')");
        }

        String longKey = "x".repeat(512);
        manager = new PersistentVariablesManager(platform);
        manager.init();
        assertEquals(manager.getVariable("", "existing"), "kept");

        manager.setVariable("", longKey, "long-ok");
        manager.shutdown();

        manager = new PersistentVariablesManager(platform);
        assertTrue(manager.load());
        assertEquals(manager.getVariable("", "existing"), "kept");
        assertEquals(manager.getVariable("", longKey), "long-ok");
    }

    @Test
    public void legacyMigrationTest() throws IOException {
        File legacyFile = new File(dataFolder, "variables.yml");
        Files.writeString(legacyFile.toPath(), "general.coins: '100'\nSteve.rank: vip\n");

        manager = new PersistentVariablesManager(platform);
        manager.init();
        assertFalse(legacyFile.exists());
        assertEquals(manager.getVariable("", "coins"), "100");
        assertEquals(manager.getVariable("steve", "rank"), "vip");
        manager.shutdown();

        manager = new PersistentVariablesManager(platform);
        assertTrue(manager.load());
        assertEquals(manager.getVariable("", "coins"), "100");
        assertEquals(manager.getVariable("steve", "rank"), "vip");
    }

    private static ReActions.Platform mockPlatform(File dataFolder) {
        ReActions.Platform platform = mock(ReActions.Platform.class);
        Server server = mock(Server.class);
        AsyncScheduler scheduler = mock(AsyncScheduler.class);
        when(platform.getDataFolder()).thenReturn(dataFolder);
        when(platform.getPlugin()).thenReturn(mock(Plugin.class));
        when(platform.getServer()).thenReturn(server);
        when(platform.logger()).thenReturn(ComponentLogger.logger("test"));
        when(platform.getActivators()).thenReturn(mock(ActivatorsManager.class));
        when(server.getAsyncScheduler()).thenReturn(scheduler);
        doAnswer(inv -> {
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(null);
            return null;
        }).when(scheduler).runNow(any(), any());
        return platform;
    }
}
