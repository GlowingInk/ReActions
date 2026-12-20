package fun.reactions.model.environment;

import fun.reactions.model.environment.variables.StructVariable;
import fun.reactions.util.parameter.Parameters;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Optional;

import static org.testng.Assert.*;

public class VariableTest {
    @DataProvider
    public Object[][] resolveData() {
        return new Object[][] {
                {"", "here"},
                {"x", "1"},
                {"z", "deep"},
                {"z:w", "1"},
                {"missing", ""},
                {"z:missing", ""},
                {"x:self", "1"},
                {"z:self", "w:1"}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(String path, String expected) {
        assertEquals(StructVariable.fromRaw("here x:1 y:2 z:{deep w:1}").resolve(path), expected);
    }

    @Test
    public void setChildTest() {
        Variable root = StructVariable.fromRaw("here x:1 z:{deep w:1}");
        Variable z = root.child("z");

        assertTrue(root.setChild("z:w", "2"));
        assertEquals(root.resolve("z:w"), "2");
        assertTrue(root.changed().isPresent());
        assertTrue(z.changed().isPresent());
        assertFalse(root.setChild("missing:deep", "value"));
    }

    @Test
    public void changedTest() {
        Variable value = Variable.value("a");
        assertTrue(value.changed().isEmpty());
        assertEquals(value.set("b").changed(), Optional.of("b"));

        assertEquals(Variable.EMPTY.set("x").changed(), Optional.of("x"));

        Variable lazy = Variable.lazy(() -> "computed");
        assertTrue(lazy.changed().isEmpty());
        Variable overridden = lazy.set("override");
        assertNotSame(overridden, lazy);
        assertEquals(overridden.changed(), Optional.of("override"));
    }

    @Test
    public void selfTest() {
        Variable root = StructVariable.fromRaw("here x:1 y:2 z:{deep w:1}");

        for (String result : new String[] {root.resolve("self"), root.asParameters().toString()}) {
            Parameters params = Parameters.fromString(result);
            assertEquals(params.getString("x"), "1");
            assertEquals(params.getString("y"), "2");
            assertEquals(Parameters.fromString(params.getString("z")).getString("w"), "1");
        }

        assertTrue(Variable.value("STONE").asParameters().isEmpty());

        StructVariable shadowed = new StructVariable("here", new HashMap<>());
        shadowed.putChild("self", Variable.value("shadowed"));
        assertNotEquals(shadowed.resolve("self"), "shadowed");
        assertEquals(shadowed.child("self").get(), "shadowed");
    }

    @Test
    public void forkTest() {
        StructVariable struct = new StructVariable("here", new HashMap<>());
        struct.setChild("x", "1");
        assertTrue(struct.changed().isPresent());

        Variable forked = struct.fork();
        assertTrue(forked.changed().isEmpty());
        assertEquals(forked.resolve("x"), "1");

        forked.setChild("x", "2");
        assertEquals(forked.resolve("x"), "2");
        assertEquals(struct.resolve("x"), "1");
    }
}
