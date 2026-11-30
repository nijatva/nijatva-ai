package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** "Image input is not supported" is only useful with the name of a model that does support it. */
public class ModelSuggestionsTest {

    @Test
    public void sarvamGetsAVisionModel() {
        assertEquals("glm5.3-flash", ModelSuggestions.visionModel("https://api.sarvam.ai/v2"));
    }

    @Test
    public void openAiGetsOneToo() {
        assertEquals("gpt-4o-mini", ModelSuggestions.visionModel("https://api.openai.com/v1"));
    }

    @Test
    public void anUnknownHostGetsNoGuess() {
        assertNull(ModelSuggestions.visionModel("http://192.168.1.5:11434/v1"));
        assertNull(ModelSuggestions.visionModel(null));
    }

    @Test
    public void knownVisionModelsAreRecognised() {
        assertTrue(ModelSuggestions.readsImages("glm5.3-flash"));
        assertTrue(ModelSuggestions.readsImages("gemma4"));
        assertFalse(ModelSuggestions.readsImages("sarvam-105b"));
    }
}
