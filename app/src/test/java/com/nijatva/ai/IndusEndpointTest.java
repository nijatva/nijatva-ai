package com.nijatva.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Whatever the user pastes has to become one correct request URL. */
public class IndusEndpointTest {

    @Test
    public void theFullEndpointIsLeftAlone() {
        assertEquals("https://api.example.com/v1/chat/completions",
                IndusEndpoint.normalise("https://api.example.com/v1/chat/completions"));
    }

    @Test
    public void aVersionRootGetsThePath() {
        assertEquals("https://api.example.com/v1/chat/completions",
                IndusEndpoint.normalise("https://api.example.com/v1"));
    }

    @Test
    public void aBareHostGetsVersionAndPath() {
        assertEquals("https://api.example.com/v1/chat/completions",
                IndusEndpoint.normalise("https://api.example.com"));
    }

    @Test
    public void trailingSlashesNeverDoubleUp() {
        assertEquals("https://api.example.com/v1/chat/completions",
                IndusEndpoint.normalise("https://api.example.com/v1///"));
    }

    @Test
    public void nothingPastedStaysNothing() {
        assertEquals("", IndusEndpoint.normalise(null));
        assertEquals("", IndusEndpoint.normalise("   "));
    }

    @Test
    public void theModelFallsBackToIndus() {
        assertEquals("indus-1.1b", IndusEndpoint.modelOrDefault(""));
        assertEquals("indus-1.1b", IndusEndpoint.modelOrDefault(null));
        assertEquals("indus-1.1b", IndusEndpoint.modelOrDefault("Indus 1.1B"));
    }
}
