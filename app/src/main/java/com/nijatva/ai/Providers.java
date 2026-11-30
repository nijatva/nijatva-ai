package com.nijatva.ai;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Saved endpoints, so switching provider is one tap instead of re-typing a URL, a model and a key.
 *
 * <p>Each profile keeps its own key, encrypted separately. The app still talks to exactly one
 * endpoint at a time — there is no Nijatva server and no router in the middle. What this adds is the
 * ability to hold OpenAI, Sarvam, DeepSeek, Groq and a local Ollama side by side and pick one.
 */
final class Providers {

    static final class Profile {
        String id;
        String name;
        String baseUrl;
        String model;

        Profile(String id, String name, String baseUrl, String model) {
            this.id = id;
            this.name = name;
            this.baseUrl = baseUrl;
            this.model = model;
        }
    }

    /** Starting points. Model ids are a first guess the user can edit — providers rename them. */
    static final String[][] PRESETS = {
            {"Sarvam", "https://api.sarvam.ai/v2", "sarvam-105b"},
            {"OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"},
            {"DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"},
            {"Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"},
            {"Mistral", "https://api.mistral.ai/v1", "mistral-small-latest"},
            {"OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini"},
            {"Ollama (LAN)", "http://192.168.1.10:11434/v1", "llama3.1"},
            {"Custom", "", ""}
    };

    private static final String PREFS = "nijatva_ai_providers";
    private static final String KEY_LIST = "list";
    private static final String KEY_ACTIVE = "active";

    private Providers() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static List<Profile> all(Context context) {
        List<Profile> profiles = new ArrayList<>();
        String raw = prefs(context).getString(KEY_LIST, null);
        if (raw != null) {
            try {
                JSONArray array = new JSONArray(raw);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject object = array.optJSONObject(i);
                    if (object == null) {
                        continue;
                    }
                    profiles.add(new Profile(
                            object.optString("id", "p" + i),
                            object.optString("name", "Provider"),
                            object.optString("baseUrl", ""),
                            object.optString("model", "")));
                }
            } catch (Exception ignored) {
                // A broken list is rebuilt from the legacy settings below.
            }
        }
        if (profiles.isEmpty()) {
            profiles.add(migrate(context));
        }
        return profiles;
    }

    /** Takes the single endpoint the app used before profiles existed and makes it profile one. */
    private static Profile migrate(Context context) {
        SharedPreferences legacy = context.getSharedPreferences("nijatva_ai_engine", Context.MODE_PRIVATE);
        String baseUrl = legacy.getString("base_url", EnginePrefs.DEFAULT_BASE_URL);
        String model = legacy.getString("cloud_model", EnginePrefs.DEFAULT_CLOUD_MODEL);
        Profile profile = new Profile("p" + System.currentTimeMillis(), nameFor(baseUrl),
                baseUrl == null || baseUrl.isEmpty() ? EnginePrefs.DEFAULT_BASE_URL : baseUrl,
                model == null || model.isEmpty() ? EnginePrefs.DEFAULT_CLOUD_MODEL : model);
        String legacyKey = SecurePrefs.get(context, "api_key");
        if (legacyKey != null && !legacyKey.isEmpty()) {
            SecurePrefs.put(context, "key_" + profile.id, legacyKey);
            SecurePrefs.remove(context, "api_key");
        }
        save(context, java.util.Collections.singletonList(profile), profile.id);
        return profile;
    }

    private static String nameFor(String baseUrl) {
        String url = baseUrl == null ? "" : baseUrl.toLowerCase(java.util.Locale.ROOT);
        if (url.contains("sarvam")) {
            return "Sarvam";
        }
        if (url.contains("openai")) {
            return "OpenAI";
        }
        if (url.contains("deepseek")) {
            return "DeepSeek";
        }
        if (url.contains("groq")) {
            return "Groq";
        }
        return "Provider";
    }

    static Profile active(Context context) {
        List<Profile> profiles = all(context);
        String activeId = prefs(context).getString(KEY_ACTIVE, "");
        for (Profile profile : profiles) {
            if (profile.id.equals(activeId)) {
                return profile;
            }
        }
        Profile first = profiles.get(0);
        prefs(context).edit().putString(KEY_ACTIVE, first.id).apply();
        return first;
    }

    static void setActive(Context context, String id) {
        prefs(context).edit().putString(KEY_ACTIVE, id).apply();
    }

    static Profile add(Context context, String name, String baseUrl, String model) {
        List<Profile> profiles = all(context);
        Profile profile = new Profile("p" + System.currentTimeMillis(), name, baseUrl, model);
        profiles.add(profile);
        save(context, profiles, profile.id);
        return profile;
    }

    static void update(Context context, Profile profile) {
        List<Profile> profiles = all(context);
        List<Profile> updated = new ArrayList<>();
        for (Profile existing : profiles) {
            updated.add(existing.id.equals(profile.id) ? profile : existing);
        }
        save(context, updated, profile.id);
    }

    static void remove(Context context, String id) {
        List<Profile> profiles = all(context);
        List<Profile> kept = new ArrayList<>();
        for (Profile profile : profiles) {
            if (!profile.id.equals(id)) {
                kept.add(profile);
            }
        }
        if (kept.isEmpty()) {
            kept.add(new Profile("p" + System.currentTimeMillis(), "Provider",
                    EnginePrefs.DEFAULT_BASE_URL, EnginePrefs.DEFAULT_CLOUD_MODEL));
        }
        SecurePrefs.remove(context, "key_" + id);
        save(context, kept, kept.get(0).id);
    }

    static String key(Context context, String profileId) {
        return SecurePrefs.get(context, "key_" + profileId);
    }

    static void setKey(Context context, String profileId, String value) {
        if (value == null || value.trim().isEmpty()) {
            SecurePrefs.remove(context, "key_" + profileId);
        } else {
            SecurePrefs.put(context, "key_" + profileId, value.trim());
        }
    }

    private static void save(Context context, List<Profile> profiles, String activeId) {
        JSONArray array = new JSONArray();
        for (Profile profile : profiles) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", profile.id);
                object.put("name", profile.name);
                object.put("baseUrl", profile.baseUrl);
                object.put("model", profile.model);
            } catch (Exception ignored) {
                continue;
            }
            array.put(object);
        }
        prefs(context).edit().putString(KEY_LIST, array.toString()).putString(KEY_ACTIVE, activeId).apply();
    }
}
