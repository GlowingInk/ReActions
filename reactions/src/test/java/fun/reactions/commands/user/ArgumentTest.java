package fun.reactions.commands.user;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;

public class ArgumentTest {
    @DataProvider
    public static Object[][] checkData() {
        return new Object[][]{
                {"give", "GIVE", Execs.Type.SUCCESS},
                {"give", "take", Execs.Type.BACKUP},
                {"a|b", "B", Execs.Type.SUCCESS},
                {"a|b", "c", Execs.Type.BACKUP},
                {"a\\|b", "a|b", Execs.Type.SUCCESS},
                {"a\\|b", "a", Execs.Type.BACKUP},
                {"\\~int|b", "~int", Execs.Type.SUCCESS},
                {"\\*", "*", Execs.Type.SUCCESS},
                {"\\*", "x", Execs.Type.BACKUP},
                {"~int", "5", Execs.Type.SUCCESS},
                {"~int", "5.5", Execs.Type.NOT_INTEGER},
                {"~float", "5.5", Execs.Type.SUCCESS},
                {"~float", "x", Execs.Type.NOT_FLOAT},
                {"*", "anything", Execs.Type.SUCCESS}
        };
    }

    @Test(dataProvider = "checkData")
    public void checkTest(String argument, String input, Execs.Type expected) {
        assertEquals(
                new Argument(argument, null).check(input),
                expected
        );
    }

    @DataProvider
    public static Object[][] tabCompleteData() {
        return new Object[][]{
                {"a|b", null, "", List.of("a", "b")},
                {"~int", List.of("1", "16", "64"), "1", List.of("1", "16")},
                {"a|b", List.of(), "", List.of()}
        };
    }

    @Test(dataProvider = "tabCompleteData")
    public void tabCompleteTest(String argument, List<String> suggestions, String input, List<String> expected) {
        List<String> complete = new ArrayList<>();
        new Argument(argument, suggestions).tabComplete(complete, input);
        complete.sort(null);
        assertEquals(complete, expected);
    }
}
