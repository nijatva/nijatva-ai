package com.nijatva.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The exact bug a user hit: a dashboard label pasted where the model id belongs. */
public class EnginePrefsTest {

    @Test
    public void displayNameBecomesModelId() {
        assertEquals("sarvam-105b", EnginePrefs.normaliseModel("Sarvam 105B"));
        assertEquals("sarvam-105b", EnginePrefs.normaliseModel("  sarvam-105b  "));
        assertEquals("gpt-4o-mini", EnginePrefs.normaliseModel("GPT-4o-mini"));
    }

    @Test
    public void messySpacingCollapses() {
        assertEquals("a-b-c", EnginePrefs.normaliseModel("A   B\tC"));
    }

    @Test
    public void emptyStaysEmpty() {
        assertEquals("", EnginePrefs.normaliseModel(null));
        assertEquals("", EnginePrefs.normaliseModel("   "));
    }
}
