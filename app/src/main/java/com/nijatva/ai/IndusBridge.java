package com.nijatva.ai;

import android.content.Context;

/**
 * What the Compose shell asks for when it needs the Indus endpoint. The key lives in SecurePrefs,
 * never in the APK and never in BuildConfig.
 */
public final class IndusBridge {

    private static final String KEY_SECRET = "indus_key";

    private IndusBridge() {
    }

    public static String baseUrl(Context context) {
        return IndusEndpoint.normalise(EnginePrefs.indusBaseUrl(context));
    }

    public static String apiKey(Context context) {
        String key = SecurePrefs.get(context, KEY_SECRET);
        return key == null ? "" : key;
    }

    public static void setApiKey(Context context, String value) {
        if (value == null || value.trim().isEmpty()) {
            SecurePrefs.remove(context, KEY_SECRET);
        } else {
            SecurePrefs.put(context, KEY_SECRET, value.trim());
        }
    }

    public static String model(Context context) {
        return IndusEndpoint.modelOrDefault(EnginePrefs.indusModel(context));
    }

    public static boolean isConfigured(Context context) {
        return !baseUrl(context).isEmpty() && !apiKey(context).isEmpty();
    }
}
