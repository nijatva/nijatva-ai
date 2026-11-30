package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The presets are the only place model ids are hard-coded, so they are pinned here. */
public class ProvidersTest {

    @Test
    public void everyPresetHasANameAndAUrl() {
        for (String[] preset : Providers.PRESETS) {
            assertEquals(3, preset.length);
            assertTrue(preset[0] != null && !preset[0].isEmpty());
            if (!preset[0].startsWith("Custom")) {
                assertTrue(preset[0] + " needs a URL", preset[1].startsWith("http"));
            }
        }
    }

    @Test
    public void sarvamIsListedWithItsModelIdNotItsLabel() {
        String url = null;
        String model = null;
        for (String[] preset : Providers.PRESETS) {
            if ("Sarvam".equals(preset[0])) {
                url = preset[1];
                model = preset[2];
            }
        }
        assertEquals("https://api.sarvam.ai/v2", url);
        assertEquals("sarvam-105b", model);
    }

    @Test
    public void theLocalOptionPointsAtALanAddress() {
        for (String[] preset : Providers.PRESETS) {
            if (preset[0].startsWith("Ollama")) {
                assertTrue(preset[1].contains("11434"));
            }
        }
    }
}
