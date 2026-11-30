package com.nijatva.ai;

import java.util.Locale;

/**
 * Which model can read an image, for the hosts the app already knows.
 *
 * <p>Nothing is guessed for an unknown host: the app reports what the server said and stops there.
 * For a known host it names the model to switch to, because "image input is not supported" is a
 * dead end without one.
 */
final class ModelSuggestions {

    private ModelSuggestions() {
    }

    /** A vision-capable model id for the host in the base URL, or null when it is not known. */
    static String visionModel(String baseUrl) {
        String host = baseUrl == null ? "" : baseUrl.toLowerCase(Locale.ROOT);
        if (host.contains("sarvam.ai")) {
            return "glm5.3-flash";
        }
        if (host.contains("openai.com")) {
            return "gpt-4o-mini";
        }
        return null;
    }

    /** True when the model id is one this app knows reads images. */
    static boolean readsImages(String model) {
        if (model == null) {
            return false;
        }
        String id = model.toLowerCase(Locale.ROOT);
        return id.startsWith("glm5.3-flash")
                || id.startsWith("gemma4")
                || id.startsWith("deepseekv4.1-flash")
                || id.startsWith("kimi-k3.1")
                || id.startsWith("gpt-4o")
                || id.startsWith("gpt-4.1");
    }
}
