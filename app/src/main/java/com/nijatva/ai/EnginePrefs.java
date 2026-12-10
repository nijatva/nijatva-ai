package com.nijatva.ai;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Which engine answers: the built-in rules, a downloaded model, or a cloud API.
 *
 * <p>The API key is never stored here in the clear — see {@link SecurePrefs}, which keeps it
 * in the Android keystore.
 */
final class EnginePrefs {

    static final int RULES = 0;
    static final int ON_DEVICE = 1;
    static final int CLOUD = 2;
    /** Picks a saved provider and model per message. */
    static final int AUTO = 3;

    static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    static final String DEFAULT_CLOUD_MODEL = "gpt-4o-mini";

    private static final String PREFS = "nijatva_ai_engine";
    private static final String KEY_ENGINE = "engine";
    private static final String KEY_BASE_URL = "base_url";
    private static final String KEY_CLOUD_MODEL = "cloud_model";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_ON_DEVICE_MODEL = "on_device_model";
    private static final String KEY_INDUS = "indus_enabled";
    private static final String KEY_INDUS_BASE = "indus_base_url";
    private static final String KEY_INDUS_MODEL = "indus_model";

    private EnginePrefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int engine(Context context) {
        return prefs(context).getInt(KEY_ENGINE, RULES);
    }

    static void setEngine(Context context, int engine) {
        prefs(context).edit().putInt(KEY_ENGINE, engine).apply();
    }

    static String baseUrl(Context context) {
        String stored = Providers.active(context).baseUrl;
        return stored == null || stored.trim().isEmpty() ? DEFAULT_BASE_URL : stored.trim();
    }

    static void setBaseUrl(Context context, String value) {
        Providers.Profile profile = Providers.active(context);
        profile.baseUrl = value == null ? "" : value.trim();
        Providers.update(context, profile);
    }

    static String cloudModel(Context context) {
        String stored = Providers.active(context).model;
        return stored == null || stored.trim().isEmpty() ? DEFAULT_CLOUD_MODEL : stored.trim();
    }

    static void setCloudModel(Context context, String value) {
        Providers.Profile profile = Providers.active(context);
        profile.model = normaliseModel(value);
        Providers.update(context, profile);
    }

    /**
     * "Sarvam 105B" is a label on a dashboard; "sarvam-105b" is the model. Model ids are lower
     * case with hyphens, so a pasted display name is made to look like one instead of failing
     * with a 404 the user cannot interpret.
     */
    static String normaliseModel(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().toLowerCase(java.util.Locale.ROOT);
        return trimmed.replaceAll("\\s+", "-");
    }

    /** The key itself, decrypted. Null when none is stored or the keystore has been reset. */
    static String apiKey(Context context) {
        return Providers.key(context, Providers.active(context).id);
    }

    static void setApiKey(Context context, String value) {
        Providers.setKey(context, Providers.active(context).id, value);
    }

    static boolean hasApiKey(Context context) {
        String key = apiKey(context);
        return key != null && !key.isEmpty();
    }

    /**
     * Skips the reasoning phase where the provider offers one. Reasoning tokens are billed and
     * slow, and none of the six text jobs needs a chain of thought to summarise a paragraph.
     */
    /** The Indus toggle. It changes routing, not the chat model that is already selected. */
    static boolean indusEnabled(Context context) {
        return prefs(context).getBoolean(KEY_INDUS, false);
    }

    static void setIndusEnabled(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_INDUS, value).apply();
    }

    /** Where Indus answers from, when the user has set an endpoint. */
    static String indusBaseUrl(Context context) {
        return prefs(context).getString(KEY_INDUS_BASE, "");
    }

    static void setIndusBaseUrl(Context context, String value) {
        prefs(context).edit().putString(KEY_INDUS_BASE, value == null ? "" : value.trim()).apply();
    }

    static String indusModel(Context context) {
        return prefs(context).getString(KEY_INDUS_MODEL, "");
    }

    static void setIndusModel(Context context, String value) {
        prefs(context).edit().putString(KEY_INDUS_MODEL, value == null ? "" : value.trim()).apply();
    }

    static boolean fastAnswers(Context context) {
        return prefs(context).getBoolean("fast_answers", true);
    }

    static void setFastAnswers(Context context, boolean value) {
        prefs(context).edit().putBoolean("fast_answers", value).apply();
    }

    /** The user's own standing instructions, prepended to every system prompt. */
    static String customInstructions(Context context) {
        String stored = prefs(context).getString("instructions", "");
        return stored == null ? "" : stored.trim();
    }

    static void setCustomInstructions(Context context, String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.length() > 800) {
            trimmed = trimmed.substring(0, 800);
        }
        prefs(context).edit().putString("instructions", trimmed).apply();
    }

    /** Unsent text, so leaving the app does not throw away a long paste. */
    static void setDraft(Context context, String text, String modeKey) {
        if (text == null || text.trim().isEmpty()) {
            prefs(context).edit().remove("draft_text").remove("draft_mode").apply();
        } else {
            prefs(context).edit().putString("draft_text", text).putString("draft_mode", modeKey).apply();
        }
    }

    static String draftText(Context context) {
        return prefs(context).getString("draft_text", "");
    }

    static String draftMode(Context context) {
        return prefs(context).getString("draft_mode", "chat");
    }

    /** A model's licence has to be shown and accepted once, before its download starts. */
    static boolean licenceAccepted(Context context, String modelId) {
        return prefs(context).getBoolean("licence_" + modelId, false);
    }

    static void acceptLicence(Context context, String modelId) {
        prefs(context).edit().putBoolean("licence_" + modelId, true).apply();
    }

    /** The DownloadManager id, so a download survives the screen being closed. */
    static long downloadId(Context context, String modelId) {
        return prefs(context).getLong("download_" + modelId, ModelDownloader.UNKNOWN);
    }

    static void setDownloadId(Context context, String modelId, long id) {
        prefs(context).edit().putLong("download_" + modelId, id).apply();
    }

    static String onDeviceModel(Context context) {
        return prefs(context).getString(KEY_ON_DEVICE_MODEL, ModelCatalog.DEFAULT_ID);
    }

    static void setOnDeviceModel(Context context, String id) {
        prefs(context).edit().putString(KEY_ON_DEVICE_MODEL, id).apply();
    }
}
