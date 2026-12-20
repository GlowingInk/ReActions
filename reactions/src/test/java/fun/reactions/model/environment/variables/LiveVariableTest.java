package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.Variables;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Set;

import static org.testng.Assert.*;

public class LiveVariableTest {
    private static class TestVariable extends LiveVariable {
        final int[] computeCount = {0};

        @Override
        public @NotNull String get() {
            return "self";
        }

        @Override
        public @NotNull String typeId() {
            return "test";
        }

        @Override
        public @NotNull String storageKey() {
            return "test-key";
        }

        @Override
        protected @NotNull List<String> snapshotKeys() {
            return List.of("a", "b");
        }

        @Override
        protected @Nullable Variable lookupChild(@NotNull String key) {
            computeCount[0]++;
            return switch (key) {
                case "a" -> Variable.value("1");
                case "b" -> Variable.value("2");
                default -> null;
            };
        }
    }

    @Test
    public void liveChildrenTest() {
        TestVariable var = new TestVariable();

        assertEquals(var.resolve("a"), "1");
        assertEquals(var.resolve("a"), "1");
        assertEquals(var.computeCount[0], 2);
        assertEquals(var.children().keySet(), Set.of("a", "b"));
        assertEquals(var.computeCount[0], 4);
        assertEquals(var.resolve("missing"), "");
    }

    @Test
    public void readOnlyTest() {
        TestVariable var = new TestVariable();
        assertFalse(var.putChild("a", Variable.value("99")));
        assertFalse(var.setChild("a", "99"));
        assertEquals(var.resolve("a"), "1");
        assertTrue(var.changed().isEmpty());
        assertSame(var.fork(), var);

        Variable replaced = var.set("override");
        assertEquals(replaced.get(), "override");
        assertEquals(replaced.changed().orElse(null), "override");
    }

    @Test
    public void persistenceTest() {
        LiveVariableTypesRegistry types = new LiveVariableTypesRegistry();
        types.registerType(LiveVariable.Type.of("test", _ -> new TestVariable()));

        Variables vars = new Variables();
        vars.setVariable("tracked", new TestVariable());

        YamlConfiguration cfg = new YamlConfiguration();
        vars.writeConfiguration(cfg);

        assertEquals(cfg.getString("tracked.$type"), "test");
        assertEquals(cfg.getString("tracked.$key"), "test-key");

        Variable restored = Variables.readConfiguration(cfg, types).getVariable("tracked");
        assertNotNull(restored);
        assertTrue(restored.changed().isEmpty());
        assertEquals(restored.resolve("a"), "1");
        assertEquals(restored.resolve("b"), "2");

        Variables missing = Variables.readConfiguration(cfg, new LiveVariableTypesRegistry());
        assertFalse(missing.has("tracked"));
        assertNull(missing.getVariable("tracked"));
    }

    @Test
    public void referencePersistenceTest() {
        LiveVariableTypesRegistry types = new LiveVariableTypesRegistry();
        types.registerType(LiveVariable.Type.of("test", _ -> new TestVariable()));

        Variables vars = new Variables();
        vars.setVariable("ref", new ReferenceVariable(new ReferenceVariable(new TestVariable())));

        YamlConfiguration cfg = new YamlConfiguration();
        vars.writeConfiguration(cfg);

        assertEquals(cfg.getString("ref.$type"), "test");
        assertEquals(cfg.getString("ref.$key"), "test-key");

        Variable restored = Variables.readConfiguration(cfg, types).getVariable("ref");
        assertTrue(restored instanceof LiveVariable);
        assertEquals(restored.resolve("a"), "1");
    }
}
