package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The toggle is a routing decision; these pin every branch of it. */
public class IndusTest {

    @Test
    public void offMeansOffWhateverIsInstalled() {
        assertEquals(Indus.OFF, Indus.route(false, true, true));
        assertEquals("Off", Indus.explain(Indus.OFF));
    }

    @Test
    public void thePhoneIsPreferredOverTheProvider() {
        assertEquals(Indus.LOCAL, Indus.route(true, true, true));
        assertTrue(Indus.explain(Indus.LOCAL).contains("phone"));
    }

    @Test
    public void aProviderIsBetterThanNothing() {
        assertEquals(Indus.CLOUD, Indus.route(true, false, true));
        assertTrue(Indus.explain(Indus.CLOUD).contains("provider"));
    }

    @Test
    public void onWithNothingReadySaysSoInsteadOfPretending() {
        assertEquals(Indus.UNAVAILABLE, Indus.route(true, false, false));
        assertTrue(Indus.explain(Indus.UNAVAILABLE).contains("no Indus model"));
    }

    @Test
    public void thePromptIsWrappedTheWayIndusWasTrained() {
        String wrapped = Indus.wrap("Hindi mein jawab do", "Namaste");
        assertTrue(wrapped.startsWith(Indus.USER_OPEN));
        assertTrue(wrapped.contains("Hindi mein jawab do"));
        assertTrue(wrapped.contains("Namaste"));
        assertTrue(wrapped.endsWith(Indus.ASSISTANT_OPEN));
        assertFalse("no system role", wrapped.contains("system"));
    }

    @Test
    public void anEmptyInstructionStillProducesAValidPrompt() {
        String wrapped = Indus.wrap("", "Namaste");
        assertEquals(Indus.USER_OPEN + "Namaste" + Indus.TURN_CLOSE + Indus.ASSISTANT_OPEN, wrapped);
    }
}
