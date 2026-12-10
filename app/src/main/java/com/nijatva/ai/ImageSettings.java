package com.nijatva.ai;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The endpoint used for image generation, kept apart from the chat provider on purpose: a phone may
 * chat with a cheap text model and draw with a different one, and changing one must not break the
 * other. The key is encrypted like every other key in the app.
 */
final class ImageSettings {

    static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    static final String DEFAULT_MODEL = "gpt-image-1";

    private static final String PREFS = "nijatva_ai_image";
    private static final String KEY_BASE_URL = "base_url";
    private static final String KEY_MODEL = "model";
    private static final String KEY_SECRET = "image_key";

    private ImageSettings() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String baseUrl(Context context) {
        String stored = prefs(context).getString(KEY_BASE_URL, null);
        return stored == null || stored.trim().isEmpty() ? DEFAULT_BASE_URL : stored.trim();
    }

    static void setBaseUrl(Context context, String value) {
        prefs(context).edit().putString(KEY_BASE_URL, value == null ? "" : value.trim()).apply();
    }

    static String model(Context context) {
        String stored = prefs(context).getString(KEY_MODEL, null);
        return stored == null || stored.trim().isEmpty() ? DEFAULT_MODEL : stored.trim();
    }

    static void setModel(Context context, String value) {
        prefs(context).edit().putString(KEY_MODEL,
                EnginePrefs.normaliseModel(value == null ? "" : value)).apply();
    }

    static String key(Context context) {
        return SecurePrefs.get(context, KEY_SECRET);
    }

    static void setKey(Context context, String value) {
        if (value == null || value.trim().isEmpty()) {
            SecurePrefs.remove(context, KEY_SECRET);
        } else {
            SecurePrefs.put(context, KEY_SECRET, value.trim());
        }
    }

    static boolean isConfigured(Context context) {
        String key = key(context);
        return key != null && !key.trim().isEmpty();
    }
}
