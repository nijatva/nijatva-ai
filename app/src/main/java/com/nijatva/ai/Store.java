package com.nijatva.ai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Everything the app remembers: runs, which of them are starred, and which project they belong to.
 *
 * <p>Two files in the app's private directory, both plain JSON: {@code history.json} for the runs
 * and {@code projects.json} for the project names. No database, and an entry written by an older
 * version (no id, no project) still opens.
 */
final class Store {

    static final int MAX_ENTRIES = 200;
    private static final Charset UTF8 = Charset.forName("UTF-8");

    static final class Entry {
        final String id;
        final String mode;
        final String input;
        final String output;
        final long at;
        final String project;
        final boolean starred;
        final String thread;

        Entry(String id, String mode, String input, String output, long at, String project,
              boolean starred, String thread) {
            this.id = id;
            this.mode = mode;
            this.input = input;
            this.output = output;
            this.at = at;
            this.project = project == null ? "" : project;
            this.starred = starred;
            this.thread = thread == null || thread.isEmpty() ? id : thread;
        }
    }

    /** One conversation: a title, when it last moved, and whether it is pinned. */
    static final class Thread {
        final String id;
        final String title;
        final long updatedAt;
        final int count;
        final boolean pinned;

        Thread(String id, String title, long updatedAt, int count, boolean pinned) {
            this.id = id;
            this.title = title;
            this.updatedAt = updatedAt;
            this.count = count;
            this.pinned = pinned;
        }
    }

    private final File file;
    private final File projectsFile;
    private final File threadsFile;

    Store(Context context) {
        file = new File(context.getFilesDir(), "history.json");
        projectsFile = new File(context.getFilesDir(), "projects.json");
        threadsFile = new File(context.getFilesDir(), "threads.json");
    }

    // ------------------------------------------------------------------ entries

    synchronized void add(Mode mode, String input, String output, String threadId) {
        List<Entry> entries = list();
        String id = "r" + System.currentTimeMillis() + "-" + Math.abs(UUID.randomUUID().hashCode() % 1000);
        entries.add(0, new Entry(id, mode.key, input, output, System.currentTimeMillis(), "",
                false, threadId));
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        write(entries);
    }

    synchronized List<Entry> list() {
        List<Entry> entries = new ArrayList<>();
        JSONArray array = readArray(file);
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object == null) {
                continue;
            }
            long at = object.optLong("at", 0L);
            String id = object.optString("id", "old" + at + i);
            entries.add(new Entry(
                    id,
                    object.optString("mode", Mode.CHAT.key),
                    object.optString("input", ""),
                    object.optString("output", ""),
                    at,
                    object.optString("project", ""),
                    object.optBoolean("starred", false),
                    object.optString("thread", id)));
        }
        return entries;
    }

    synchronized List<Entry> starred() {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : list()) {
            if (entry.starred) {
                result.add(entry);
            }
        }
        return result;
    }

    synchronized List<Entry> inProject(String project) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : list()) {
            if (entry.project.equals(project)) {
                result.add(entry);
            }
        }
        return result;
    }

    /** Case-insensitive over the input, the answer and the mode name. */
    synchronized List<Entry> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return list();
        }
        List<Entry> result = new ArrayList<>();
        for (Entry entry : list()) {
            if (entry.input.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.output.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.mode.contains(needle)) {
                result.add(entry);
            }
        }
        return result;
    }

    synchronized void setStarred(String id, boolean starred) {
        List<Entry> entries = list();
        List<Entry> updated = new ArrayList<>();
        for (Entry entry : entries) {
            updated.add(entry.id.equals(id)
                    ? new Entry(entry.id, entry.mode, entry.input, entry.output, entry.at,
                    entry.project, starred, entry.thread)
                    : entry);
        }
        write(updated);
    }

    synchronized void setProject(String id, String project) {
        List<Entry> entries = list();
        List<Entry> updated = new ArrayList<>();
        for (Entry entry : entries) {
            updated.add(entry.id.equals(id)
                    ? new Entry(entry.id, entry.mode, entry.input, entry.output, entry.at,
                    project, entry.starred, entry.thread)
                    : entry);
        }
        write(updated);
    }

    synchronized void delete(String id) {
        List<Entry> kept = new ArrayList<>();
        for (Entry entry : list()) {
            if (!entry.id.equals(id)) {
                kept.add(entry);
            }
        }
        write(kept);
    }

    synchronized void clear() {
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    // ------------------------------------------------------------------ threads

    /** Entries of one conversation, oldest first, so they can be replayed in order. */
    synchronized List<Entry> thread(String threadId) {
        List<Entry> mine = new ArrayList<>();
        for (Entry entry : list()) {
            if (entry.thread.equals(threadId)) {
                mine.add(entry);
            }
        }
        java.util.Collections.sort(mine, new java.util.Comparator<Entry>() {
            @Override
            public int compare(Entry left, Entry right) {
                return Long.compare(left.at, right.at);
            }
        });
        return mine;
    }

    /** Newest first, pinned above the rest. */
    synchronized List<Thread> threads() {
        java.util.Map<String, List<Entry>> grouped = new java.util.LinkedHashMap<>();
        for (Entry entry : list()) {
            List<Entry> bucket = grouped.get(entry.thread);
            if (bucket == null) {
                bucket = new ArrayList<>();
                grouped.put(entry.thread, bucket);
            }
            bucket.add(entry);
        }
        JSONArray meta = readArray(threadsFile);
        java.util.Map<String, String> titles = new java.util.HashMap<>();
        java.util.Map<String, Boolean> pinned = new java.util.HashMap<>();
        for (int i = 0; i < meta.length(); i++) {
            JSONObject object = meta.optJSONObject(i);
            if (object == null) {
                continue;
            }
            String id = object.optString("id", "");
            titles.put(id, object.optString("title", ""));
            pinned.put(id, object.optBoolean("pinned", false));
        }

        List<Thread> result = new ArrayList<>();
        for (java.util.Map.Entry<String, List<Entry>> group : grouped.entrySet()) {
            List<Entry> entries = group.getValue();
            long latest = 0L;
            String firstInput = "";
            for (Entry entry : entries) {
                latest = Math.max(latest, entry.at);
                if (firstInput.isEmpty() && entry.input != null && !entry.input.trim().isEmpty()) {
                    firstInput = entry.input;
                }
            }
            String stored = titles.get(group.getKey());
            String title = stored == null || stored.isEmpty()
                    ? TextUtil.trimTo(firstInput, 42) : stored;
            if (title.isEmpty()) {
                title = "Untitled";
            }
            Boolean isPinned = pinned.get(group.getKey());
            result.add(new Thread(group.getKey(), title, latest, entries.size(),
                    isPinned != null && isPinned));
        }
        java.util.Collections.sort(result, new java.util.Comparator<Thread>() {
            @Override
            public int compare(Thread left, Thread right) {
                if (left.pinned != right.pinned) {
                    return left.pinned ? -1 : 1;
                }
                return Long.compare(right.updatedAt, left.updatedAt);
            }
        });
        return result;
    }

    /** Threads whose title, question or answer contains the query. */
    synchronized List<Thread> searchThreads(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        if (needle.isEmpty()) {
            return threads();
        }
        java.util.Set<String> matching = new java.util.HashSet<>();
        for (Entry entry : list()) {
            if (entry.input.toLowerCase(java.util.Locale.ROOT).contains(needle)
                    || entry.output.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                matching.add(entry.thread);
            }
        }
        List<Thread> result = new ArrayList<>();
        for (Thread thread : threads()) {
            if (matching.contains(thread.id)
                    || thread.title.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                result.add(thread);
            }
        }
        return result;
    }

    synchronized void renameThread(String threadId, String title) {
        writeThreadMeta(threadId, title, isPinned(threadId));
    }

    synchronized void setPinned(String threadId, boolean pinned) {
        writeThreadMeta(threadId, titleOf(threadId), pinned);
    }

    synchronized void deleteThread(String threadId) {
        List<Entry> kept = new ArrayList<>();
        for (Entry entry : list()) {
            if (!entry.thread.equals(threadId)) {
                kept.add(entry);
            }
        }
        write(kept);

        JSONArray keptMeta = new JSONArray();
        JSONArray meta = readArray(threadsFile);
        for (int i = 0; i < meta.length(); i++) {
            JSONObject object = meta.optJSONObject(i);
            if (object != null && !threadId.equals(object.optString("id", ""))) {
                keptMeta.put(object);
            }
        }
        writeFile(threadsFile, keptMeta);
    }

    private boolean isPinned(String threadId) {
        JSONArray meta = readArray(threadsFile);
        for (int i = 0; i < meta.length(); i++) {
            JSONObject object = meta.optJSONObject(i);
            if (object != null && threadId.equals(object.optString("id", ""))) {
                return object.optBoolean("pinned", false);
            }
        }
        return false;
    }

    private String titleOf(String threadId) {
        JSONArray meta = readArray(threadsFile);
        for (int i = 0; i < meta.length(); i++) {
            JSONObject object = meta.optJSONObject(i);
            if (object != null && threadId.equals(object.optString("id", ""))) {
                return object.optString("title", "");
            }
        }
        return "";
    }

    private void writeThreadMeta(String threadId, String title, boolean pinned) {
        JSONArray meta = readArray(threadsFile);
        JSONArray updated = new JSONArray();
        boolean found = false;
        for (int i = 0; i < meta.length(); i++) {
            JSONObject object = meta.optJSONObject(i);
            if (object == null) {
                continue;
            }
            if (threadId.equals(object.optString("id", ""))) {
                try {
                    object.put("title", title == null ? "" : title);
                    object.put("pinned", pinned);
                } catch (JSONException ignored) {
                    // Keep the old row.
                }
                found = true;
            }
            updated.put(object);
        }
        if (!found) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", threadId);
                object.put("title", title == null ? "" : title);
                object.put("pinned", pinned);
            } catch (JSONException ignored) {
                return;
            }
            updated.put(object);
        }
        writeFile(threadsFile, updated);
    }

    // ----------------------------------------------------------------- projects

    synchronized List<String> projects() {
        List<String> names = new ArrayList<>();
        JSONArray array = readArray(projectsFile);
        for (int i = 0; i < array.length(); i++) {
            String name = array.optString(i, "");
            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    synchronized void addProject(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        List<String> names = projects();
        if (names.contains(trimmed)) {
            return;
        }
        names.add(trimmed);
        writeNames(names);
    }

    synchronized void renameProject(String from, String to) {
        String target = to == null ? "" : to.trim();
        if (target.isEmpty()) {
            return;
        }
        List<String> names = projects();
        List<String> updated = new ArrayList<>();
        for (String name : names) {
            updated.add(name.equals(from) ? target : name);
        }
        writeNames(updated);

        List<Entry> entries = list();
        List<Entry> moved = new ArrayList<>();
        for (Entry entry : entries) {
            moved.add(entry.project.equals(from)
                    ? new Entry(entry.id, entry.mode, entry.input, entry.output, entry.at,
                    target, entry.starred, entry.thread)
                    : entry);
        }
        write(moved);
    }

    /** Deletes the project only; its runs stay, with no project. */
    synchronized void deleteProject(String name) {
        List<String> kept = new ArrayList<>();
        for (String existing : projects()) {
            if (!existing.equals(name)) {
                kept.add(existing);
            }
        }
        writeNames(kept);

        List<Entry> moved = new ArrayList<>();
        for (Entry entry : list()) {
            moved.add(entry.project.equals(name)
                    ? new Entry(entry.id, entry.mode, entry.input, entry.output, entry.at,
                    "", entry.starred, entry.thread)
                    : entry);
        }
        write(moved);
    }

    // -------------------------------------------------------------------- files

    private JSONArray readArray(File source) {
        if (!source.exists()) {
            return new JSONArray();
        }
        try (FileInputStream in = new FileInputStream(source)) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return new JSONArray(new String(buffer.toByteArray(), UTF8));
        } catch (IOException | JSONException e) {
            return new JSONArray();
        }
    }

    private void write(List<Entry> entries) {
        JSONArray array = new JSONArray();
        for (Entry entry : entries) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", entry.id);
                object.put("mode", entry.mode);
                object.put("input", entry.input);
                object.put("output", entry.output);
                object.put("at", entry.at);
                object.put("project", entry.project);
                object.put("starred", entry.starred);
                object.put("thread", entry.thread);
            } catch (JSONException e) {
                continue;
            }
            array.put(object);
        }
        writeFile(file, array);
    }

    private void writeNames(List<String> names) {
        JSONArray array = new JSONArray();
        for (String name : names) {
            array.put(name);
        }
        writeFile(projectsFile, array);
    }

    private void writeFile(File target, JSONArray array) {
        try (FileOutputStream out = new FileOutputStream(target)) {
            out.write(array.toString().getBytes(UTF8));
        } catch (IOException e) {
            // The run itself already happened; losing the index is not worth a crash.
        }
    }
}
