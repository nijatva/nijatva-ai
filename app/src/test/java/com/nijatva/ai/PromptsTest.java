package com.nijatva.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The prompt is the product. These pin the two things that went wrong for a user. */
public class PromptsTest {

    @Test
    public void everyModeHasAPrompt() {
        for (Mode mode : Mode.values()) {
            String prompt = Prompts.system(mode);
            assertTrue(mode.name(), prompt != null && prompt.length() > 40);
        }
    }

    @Test
    public void promptIsInstructionsNotASelfDescription() {
        for (Mode mode : Mode.values()) {
            assertFalse("a model repeats a self-description back: " + mode,
                    Prompts.system(mode).contains("You are Nijatva AI"));
        }
    }

    @Test
    public void askModeAnswersQuestions() {
        assertTrue(Prompts.system(Mode.CHAT).toLowerCase().contains("answer"));
        assertTrue(Prompts.system(Mode.CHAT).toLowerCase().contains("question"));
    }

    @Test
    public void taskModesFallBackToAnswering() {
        assertTrue(Prompts.system(Mode.SUMMARISE).contains("answer the question"));
    }

    @Test
    public void chatIsTheDefaultMode() {
        assertTrue(Mode.values()[0] == Mode.CHAT);
        assertTrue(Mode.fromKey("chat") == Mode.CHAT);
        assertTrue(Mode.fromKey("nonsense") == Mode.CHAT);
        assertTrue(Mode.fromKey("summarise") == Mode.SUMMARISE);
    }

    @Test
    public void rulesEngineRefusesToPretendItCanChat() {
        String answer = new LocalAssistant().run(Mode.CHAT, "What is the capital of India?");
        assertTrue(answer.toLowerCase().contains("cannot answer"));
        assertTrue(answer.contains("Cloud"));
    }
}
