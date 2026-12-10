package com.nijatva.ai;

/**
 * Indus is a model, not a library: there is no code to merge. What the toggle really does is choose
 * where the next request goes — to the Indus weights on this phone, to an endpoint that serves them,
 * or nowhere if neither is ready.
 *
 * <p>The decision is kept here, away from the screens, so it can be tested without a device.
 */
final class Indus {

    static final String MODEL_ID = "indus-1.1b";
    static final String DISPLAY = "Indus 1.1B";

    /** The licence shown before the download; the model is not Apache-2.0 like this app. */
    static final String LICENCE = "Project Indus model licence, May 2024";

    /** Indus was trained with a 1024-token window; longer prompts are cut, not sent and rejected. */
    static final int CONTEXT_TOKENS = 1024;

    /** No system role: the instruction goes in the first user turn, inside these markers. */
    static final String USER_OPEN = "<s>\u0909\u092a\u092f\u094b\u0917\u0915\u0930\u094d\u0924\u093e ";
    static final String TURN_CLOSE = "</s>";
    static final String ASSISTANT_OPEN = "<s>\u0938\u0939\u093e\u092f\u0915";

    static final String OFF = "off";
    static final String LOCAL = "local";
    static final String CLOUD = "cloud";
    static final String UNAVAILABLE = "unavailable";

    private Indus() {
    }

    /**
     * @param enabled       the toggle
     * @param localReady    a verified Indus file is on this phone and a runtime can load it
     * @param cloudServesIt the configured provider answers with an Indus model id
     */
    static String route(boolean enabled, boolean localReady, boolean cloudServesIt) {
        if (!enabled) {
            return OFF;
        }
        if (localReady) {
            return LOCAL;
        }
        if (cloudServesIt) {
            return CLOUD;
        }
        return UNAVAILABLE;
    }

    /** One plain line for the chip, so the toggle never lies about what it is doing. */
    static String explain(String route) {
        if (LOCAL.equals(route)) {
            return "On, on this phone";
        }
        if (CLOUD.equals(route)) {
            return "On, through your provider";
        }
        if (UNAVAILABLE.equals(route)) {
            return "On, but no Indus model is ready";
        }
        return "Off";
    }

    /** Wraps a prompt the way Indus was trained, since it has no system role. */
    static String wrap(String instruction, String message) {
        String rules = instruction == null ? "" : instruction.trim();
        String asked = message == null ? "" : message.trim();
        String first = rules.isEmpty() ? asked : rules + "\n\n" + asked;
        return USER_OPEN + first + TURN_CLOSE + ASSISTANT_OPEN;
    }
}
