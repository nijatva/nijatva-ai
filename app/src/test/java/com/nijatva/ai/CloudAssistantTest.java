package com.nijatva.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The two failures a user actually hit: a dropped socket, and a wrong model name. */
public class CloudAssistantTest {

    @Test
    public void droppedConnectionsAreWorthARetry() {
        assertTrue(CloudAssistant.isTransient("software caused connection abort"));
        assertTrue(CloudAssistant.isTransient("Connection reset by peer"));
        assertTrue(CloudAssistant.isTransient("cannot reach api.sarvam.ai. check the base url"));
        assertTrue(CloudAssistant.isTransient("read timed out"));
    }

    @Test
    public void realAnswersAreNotRetried() {
        assertFalse(CloudAssistant.isTransient("the api key was refused"));
        assertFalse(CloudAssistant.isTransient("that endpoint or model was not found"));
        assertFalse(CloudAssistant.isTransient("rate limited or out of quota"));
        assertFalse(CloudAssistant.isTransient(""));
    }
}
