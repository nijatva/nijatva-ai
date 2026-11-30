package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The arithmetic behind the Usage screen, without a device. */
public class UsageTest {

    private Usage.Record record(String model, long ms, int in, int out, boolean ok) {
        return new Usage.Record(0L, "Cloud", model, ms, in, out, ok);
    }

    @Test
    public void emptyHistorySummarisesToZero() {
        Usage.Summary summary = Usage.summarise(new ArrayList<Usage.Record>());
        assertEquals(0, summary.runs);
        assertEquals(0, summary.averageMs);
        assertTrue(summary.byModel.isEmpty());
    }

    @Test
    public void countsRunsFailuresAndAverage() {
        List<Usage.Record> records = new ArrayList<>();
        records.add(record("sarvam-105b", 1000, 100, 200, true));
        records.add(record("sarvam-105b", 3000, 50, 80, false));
        Usage.Summary summary = Usage.summarise(records);
        assertEquals(2, summary.runs);
        assertEquals(1, summary.failures);
        assertEquals(2000, summary.averageMs);
        assertEquals(150, summary.charsIn);
        assertEquals(280, summary.charsOut);
    }

    @Test
    public void groupsByModelAndFallsBackToTheEngine() {
        List<Usage.Record> records = new ArrayList<>();
        records.add(record("glm5.3-flash", 10, 1, 1, true));
        records.add(record("glm5.3-flash", 10, 1, 1, true));
        records.add(record("", 10, 1, 1, true));
        Usage.Summary summary = Usage.summarise(records);
        assertEquals(Integer.valueOf(2), summary.byModel.get("glm5.3-flash"));
        assertEquals(Integer.valueOf(1), summary.byModel.get("Cloud"));
    }
}
