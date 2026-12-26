package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SceneStepTest
{
    @Test
    void skipsCommentsAndBlankLinesButKeepsLineNumbers()
    {
        List<SceneStep> steps = SceneStep.parse("# about\n\n  open inventory\n");

        assertEquals(List.of(new SceneStep(3, "open inventory", "open", List.of("inventory"))), steps);
    }

    @Test
    void quotesHoldWordsTogetherAndMayBeEmpty()
    {
        assertEquals(List.of("iron ingot", ""), only("type \"iron ingot\" \"\"").arguments());
    }

    @Test
    void aCommandIsTakenWhole()
    {
        SceneStep step = only("/give @s minecraft:stone[custom_name='\"A b\"'] 2");

        assertEquals(SceneStep.COMMAND, step.verb());
        assertEquals("give @s minecraft:stone[custom_name='\"A b\"'] 2", step.argument(0));
    }

    @Test
    void anUnclosedQuoteNamesItsLine()
    {
        String message = assertThrows(SceneFailure.class, () -> SceneStep.parse("open inventory\ntype \"iron"))
                .getMessage();

        assertTrue(message.contains("line 2"), message);
    }

    @Test
    void aMissingOrMalformedArgumentSaysWhich()
    {
        assertTrue(assertThrows(SceneFailure.class, () -> only("scroll search").argument(1)).getMessage()
                .contains("'scroll' needs 2"));
        assertTrue(assertThrows(SceneFailure.class, () -> only("wait soon").number(0)).getMessage()
                .contains("'soon'"));
        assertTrue(assertThrows(SceneFailure.class, () -> only("scroll book down half").decimal(2)).getMessage()
                .contains("'half'"));
    }

    @Test
    void aScreenComesBackByWhatOpenedItNotByWhatWasDoneInIt()
    {
        List<SceneStep> played = SceneStep.parse("""
                open inventory
                use 0 -60 2
                /give @s minecraft:stone
                click button:CraftingTab
                click toggle
                tour
                tour
                """);

        assertEquals(List.of("use 0 -60 2", "click button:CraftingTab"),
                SceneStep.opening(played).stream().map(SceneStep::source).toList());
        assertEquals(List.of(), SceneStep.opening(List.of()));
    }

    private static SceneStep only(String line)
    {
        List<SceneStep> steps = SceneStep.parse(line);
        assertEquals(1, steps.size());
        return steps.get(0);
    }
}
