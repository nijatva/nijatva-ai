package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The router is a rule, so the rule can be pinned. */
public class AutoPilotTest {

    @Test
    public void aVisionModelBeatsATextModelForAnImage() {
        int vision = AutoPilot.score("glm5.3-flash", "what is this", true);
        int text = AutoPilot.score("sarvam-105b", "what is this", true);
        assertTrue(vision > text);
    }

    @Test
    public void aShortGreetingFavoursAFastModel() {
        int fast = AutoPilot.score("glm5.3-flash", "hi", false);
        int big = AutoPilot.score("sarvam-105b", "hi", false);
        assertTrue(fast >= big);
    }

    @Test
    public void aLongMessageFavoursALargerModel() {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 400; i++) {
            longText.append("word ");
        }
        int big = AutoPilot.score("sarvam-105b", longText.toString(), false);
        int small = AutoPilot.score("glm5.3-flash", longText.toString(), false);
        assertTrue(big > small);
    }

    @Test
    public void hindiTextFavoursAnIndicModel() {
        int indic = AutoPilot.score("sarvam-105b", "इसे हिंदी में समझाओ", false);
        int generic = AutoPilot.score("gpt-4o-mini", "इसे हिंदी में समझाओ", false);
        assertTrue(indic > generic);
    }

    @Test
    public void codeFavoursACodingModel() {
        int coder = AutoPilot.score("deepseek-chat", "fix this kotlin bug", false);
        int chat = AutoPilot.score("sarvam-105b", "fix this kotlin bug", false);
        assertTrue(coder > chat);
    }

    @Test
    public void theReasonMatchesTheRuleThatFired() {
        assertEquals("an image is attached, so a model that reads images was used",
                AutoPilot.reasonFor("anything", true));
        assertTrue(AutoPilot.reasonFor("fix this kotlin bug", false).contains("code"));
        assertTrue(AutoPilot.reasonFor("इसे हिंदी में कहो", false).contains("Indic"));
        assertTrue(AutoPilot.reasonFor("hi", false).contains("short"));
    }
}
