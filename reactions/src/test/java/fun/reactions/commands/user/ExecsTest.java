package fun.reactions.commands.user;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

public class ExecsTest {
    private static final String COMMAND = """
            exec: run
            backup: usage
            error:
              no_perm: denied
            """;

    @DataProvider
    public static Object[][] commandData() {
        return new Object[][]{
                {COMMAND, Execs.Type.SUCCESS, "run"},
                {COMMAND, Execs.Type.BACKUP, "usage"},
                {COMMAND, Execs.Type.NO_PERMISSIONS, "denied"},
                {COMMAND, Execs.Type.OFFLINE, "usage"},
                {COMMAND, Execs.Type.CONSOLE_DISALLOWED, null},
                {"{exec: run, backup: usage}", Execs.Type.NO_PERMISSIONS, null},
                {"{exec: run, error: {any: oops}}", Execs.Type.NO_PERMISSIONS, "oops"}
        };
    }

    @Test(dataProvider = "commandData")
    public void commandTest(String command, Execs.Type type, String expected) throws InvalidConfigurationException {
        assertEquals(
                load(command, null).get(type),
                expected
        );
    }

    @DataProvider
    public static Object[][] chainData() {
        return new Object[][]{
                {"exec: chain", Execs.Type.SUCCESS, "chain"},
                {"exec: chain", Execs.Type.NO_PERMISSIONS, "denied"},
                {"error: {any: oops}", Execs.Type.OFFLINE, "oops"},
                {"error: {any: oops}", Execs.Type.SUCCESS, "run"},
                {"backup: ignored", Execs.Type.BACKUP, "usage"},
                {"error: {any: oops}", Execs.Type.CONSOLE_DISALLOWED, "oops"},
                {"error: {no_console: console, any: oops}", Execs.Type.CONSOLE_DISALLOWED, "console"}
        };
    }

    @Test(dataProvider = "chainData")
    public void chainTest(String chain, Execs.Type type, String expected) throws InvalidConfigurationException {
        assertEquals(
                load(chain, load(COMMAND, null)).get(type),
                expected
        );
    }

    private static Execs load(String yaml, @Nullable Execs parent) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        return Execs.load(config, parent);
    }
}
