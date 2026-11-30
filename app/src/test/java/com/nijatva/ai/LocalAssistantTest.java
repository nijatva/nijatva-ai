package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The rules are deterministic, so they can be pinned down exactly. */
public class LocalAssistantTest {

    private final LocalAssistant assistant = new LocalAssistant();

    private static final String NOTES =
            "The review is on Friday at 4 pm. Please send the deck to Meera before Thursday. "
                    + "We need to decide whether the new flow ships this month. "
                    + "The design team finished user testing. "
                    + "The results were positive and we should schedule a follow-up. "
                    + "Remember to book the room.";

    @Test
    public void summariseKeepsOriginalOrder() {
        String summary = assistant.run(Mode.SUMMARISE, NOTES);
        assertFalse(summary.isEmpty());
        assertTrue(summary.length() < NOTES.length());
        int review = summary.indexOf("The review is on Friday");
        int decide = summary.indexOf("We need to decide");
        if (review >= 0 && decide >= 0) {
            assertTrue("sentences stay in the writer's order", review < decide);
        }
    }

    @Test
    public void bulletsAreOnePerLine() {
        String bullets = assistant.run(Mode.BULLETS, NOTES);
        String[] lines = bullets.split("\n");
        assertTrue(lines.length >= 2);
        for (String line : lines) {
            assertTrue(line.startsWith("\u2022 "));
        }
    }

    @Test
    public void cleanTightensSpacingAndCapitals() {
        String cleaned = assistant.run(Mode.CLEAN, "hello ,   world .this is fine");
        assertEquals("Hello, world. This is fine", cleaned);
    }

    @Test
    public void shortenRemovesFiller() {
        String shortened = assistant.run(Mode.SHORTEN,
                "In order to fix it, we basically just need to restart the service.");
        assertFalse(shortened.toLowerCase().contains("in order to"));
        assertFalse(shortened.toLowerCase().contains("basically"));
        assertTrue(shortened.contains("restart the service"));
    }

    @Test
    public void replyIsADraftWithAGreeting() {
        String reply = assistant.run(Mode.REPLY, "Can we meet on Monday to go through the budget?");
        assertTrue(reply.startsWith("Hi,"));
        assertTrue(reply.trim().endsWith("Regards,"));
        assertTrue(reply.toLowerCase().contains("slot"));
    }

    @Test
    public void actionsFindsTheTaskLines() {
        String actions = assistant.run(Mode.ACTIONS, NOTES);
        assertTrue(actions.contains("send the deck"));
        assertTrue(actions.contains("book the room"));
    }

    @Test
    public void actionsReturnsNothingWhenThereIsNoTask() {
        assertEquals("", assistant.run(Mode.ACTIONS, "The sky was grey all afternoon."));
    }

    @Test
    public void blankInputGivesNothing() {
        assertEquals("", assistant.run(Mode.SUMMARISE, "   "));
        assertEquals("", assistant.run(Mode.REPLY, null));
    }

    @Test
    public void hindiSentencesSplitOnDanda() {
        String summary = assistant.run(Mode.SUMMARISE,
                "\u092c\u0948\u0920\u0915 \u0936\u0941\u0915\u094d\u0930\u0935\u093e\u0930 \u0915\u094b \u0939\u0948\u0964 "
                        + "\u0915\u0943\u092a\u092f\u093e \u0930\u093f\u092a\u094b\u0930\u094d\u091f \u092d\u0947\u091c \u0926\u0940\u091c\u093f\u092f\u0947\u0964 "
                        + "\u092c\u091c\u091f \u0915\u0940 \u092e\u0902\u091c\u0942\u0930\u0940 \u0905\u092d\u0940 \u092c\u093e\u0915\u0940 \u0939\u0948\u0964");
        assertFalse(summary.isEmpty());
        assertTrue(summary.contains("\u0964"));
    }
}
