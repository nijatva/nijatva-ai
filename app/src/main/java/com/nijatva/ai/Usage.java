package com.nijatva.ai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What each run cost in time and text, kept locally.
 *
 * <p>No token counts are invented: a client cannot see the provider's billing. What it can see is
 * which engine and model answered, how long it took, how much text went in and came out, and whether
 * it failed — so that is what is recorded, and the screen says so.
 */
final class Usage {

    static final class Record {
        final long at;
        final String engine;
        final String model;
        final long ms;
        final int charsIn;
        final int charsOut;
        final boolean ok;

        Record(long at, String engine, String model, long ms, int charsIn, int charsOut, boolean ok) {
            this.at = at;
            this.engine = engine;
            this.model = model;
            this.ms = ms;
            this.charsIn = charsIn;
            this.charsOut = charsOut;
            this.ok = ok;
        }
    }

    static final class Summary {
        final int runs;
        final int failures;
        final long averageMs;
        final long charsIn;
        final long charsOut;
        final Map<String, Integer> byModel;

        Summary(int runs, int failures, long averageMs, long charsIn, long charsOut,
                Map<String, Integer> byModel) {
            this.runs = runs;
            this.failures = failures;
            this.averageMs = averageMs;
            this.charsIn = charsIn;
            this.charsOut = charsOut;
            this.byModel = byModel;
        }
    }

    private static final int MAX = 500;
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final File file;

    Usage(Context context) {
        file = new File(context.getFilesDir(), "usage.json");
    }

    synchronized void add(Record record) {
        List<Record> records = all();
        records.add(0, record);
        while (records.size() > MAX) {
            records.remove(records.size() - 1);
        }
        JSONArray array = new JSONArray();
        for (Record item : records) {
            JSONObject object = new JSONObject();
            try {
                object.put("at", item.at);
                object.put("engine", item.engine);
                object.put("model", item.model);
                object.put("ms", item.ms);
                object.put("in", item.charsIn);
                object.put("out", item.charsOut);
                object.put("ok", item.ok);
            } catch (Exception ignored) {
                continue;
            }
            array.put(object);
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(array.toString().getBytes(UTF8));
        } catch (Exception ignored) {
            // Usage is a nicety; losing a row must never break a run.
        }
    }

    synchronized List<Record> all() {
        List<Record> records = new ArrayList<>();
        if (!file.exists()) {
            return records;
        }
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) file.length()];
            int read = in.read(bytes);
            if (read <= 0) {
                return records;
            }
            JSONArray array = new JSONArray(new String(bytes, 0, read, UTF8));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                records.add(new Record(
                        object.optLong("at", 0L),
                        object.optString("engine", ""),
                        object.optString("model", ""),
                        object.optLong("ms", 0L),
                        object.optInt("in", 0),
                        object.optInt("out", 0),
                        object.optBoolean("ok", true)));
            }
        } catch (Exception ignored) {
            // A corrupt file reads as empty rather than crashing the screen.
        }
        return records;
    }

    synchronized void clear() {
        if (file.exists()) {
            file.delete();
        }
    }

    /** Pure, so the arithmetic can be tested without a device. */
    static Summary summarise(List<Record> records) {
        int runs = 0;
        int failures = 0;
        long totalMs = 0;
        long charsIn = 0;
        long charsOut = 0;
        Map<String, Integer> byModel = new LinkedHashMap<>();
        for (Record record : records) {
            runs++;
            if (!record.ok) {
                failures++;
            }
            totalMs += record.ms;
            charsIn += record.charsIn;
            charsOut += record.charsOut;
            String key = record.model == null || record.model.isEmpty() ? record.engine : record.model;
            if (key == null || key.isEmpty()) {
                key = "unknown";
            }
            Integer count = byModel.get(key);
            byModel.put(key, count == null ? 1 : count + 1);
        }
        long average = runs == 0 ? 0 : totalMs / runs;
        return new Summary(runs, failures, average, charsIn, charsOut,
                Collections.unmodifiableMap(byModel));
    }
}
