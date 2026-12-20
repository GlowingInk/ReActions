package fun.reactions.model.environment.variables;

import fun.reactions.model.environment.Variable;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotSame;

public class ItemVariableTest {
    @DataProvider
    public Object[][] resolveData() {
        return new Object[][] {
                {"type", "DIAMOND_SWORD"},
                {"amount", "1"}
        };
    }

    @Test(dataProvider = "resolveData")
    public void resolveTest(String path, String expected) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.DIAMOND_SWORD);
        when(item.getAmount()).thenReturn(1);
        assertEquals(new ItemVariable(item).resolve(path), expected);
    }

    @Test
    public void forkTest() {
        ItemVariable var = new ItemVariable(mock(ItemStack.class));
        Variable forked = var.fork();
        assertNotSame(forked, var);
    }
}
