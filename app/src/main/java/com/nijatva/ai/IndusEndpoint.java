package com.nijatva.ai;

/**
 * Turns whatever the user pastes into one request URL, and keeps the Indus model id in one place.
 * Pure functions, so the rules are pinned by tests rather than by hope.
 */
final class IndusEndpoint {

    static final String DEFAULT_MODEL = "indus-1.1b";
    static final String PATH = "/chat/completions";

    private IndusEndpoint() {
    }

    /**
     * Accepts all three shapes people actually paste: the bare host, the version root, or the full
     * endpoint. A trailing slash never produces a double slash.
     */
    static String normalise(String pasted) {
        if (pasted == null) {
            return "";
        }
        String url = pasted.trim();
        if (url.isEmpty()) {
            return "";
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith(PATH)) {
            return url;
        }
        if (url.endsWith("/v1") || url.endsWith("/v2") || url.endsWith("/v3")) {
            return url + PATH;
        }
        return url + "/v1" + PATH;
    }

    static String modelOrDefault(String model) {
        if (model == null || model.trim().isEmpty()) {
            return DEFAULT_MODEL;
        }
        // Kept inline so this class stays free of Android and can be tested on the JVM.
        return model.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
    }
}
