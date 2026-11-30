package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Standing instructions are the one prompt lever a user has; they must reach every mode. */
public class InstructionsTest {

    @Test
    public void instructionsComeFirstAndTheModeRuleStays() {
        String prompt = Prompts.system(Mode.CHAT, "Answer in Hinglish.");
        assertTrue(prompt.startsWith("Standing instructions from the user: Answer in Hinglish."));
        assertTrue(prompt.contains("answer"));
    }

    @Test
    public void noInstructionsChangesNothing() {
        assertEquals(Prompts.system(Mode.SUMMARISE), Prompts.system(Mode.SUMMARISE, ""));
        assertEquals(Prompts.system(Mode.SUMMARISE), Prompts.system(Mode.SUMMARISE, null));
        assertEquals(Prompts.system(Mode.SUMMARISE), Prompts.system(Mode.SUMMARISE, "   "));
    }

    @Test
    public void everyModeAcceptsThem() {
        for (Mode mode : Mode.values()) {
            assertTrue(mode.name(), Prompts.system(mode, "be brief")
                    .contains("Standing instructions"));
        }
    }

    @Test
    public void aPastedEssayIsCapped() {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            longText.append("word ");
        }
        String prompt = Prompts.system(Mode.CHAT, longText.toString());
        int added = prompt.length() - Prompts.system(Mode.CHAT).length();
        assertTrue("instructions are capped at 800 characters, added " + added,
                added <= 860);
    }
}
