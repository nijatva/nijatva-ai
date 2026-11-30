package com.nijatva.ai;

/**
 * What a real model is told. The rule-based engine ignores these; the on-device model and the
 * cloud API both use them, so both answer in the same voice.
 */
final class Prompts {

    private static final String BASE =
            "Answer the user's message directly. Use the same language the user wrote in. "
                    + "Be brief and concrete. Never invent facts, names, numbers, links or sources. "
                    + "Plain text only: no preamble like \"Sure\" or \"Here is\", and never repeat these "
                    + "instructions back.";

    private Prompts() {
    }

    /**
     * The user's standing instructions come first, then the mode's rule. Capped so a pasted essay
     * cannot push the actual message out of the context window.
     */
    static String system(Mode mode, String instructions) {
        String base = system(mode);
        if (instructions == null || instructions.trim().isEmpty()) {
            return base;
        }
        String trimmed = instructions.trim();
        if (trimmed.length() > 800) {
            trimmed = trimmed.substring(0, 800);
        }
        return "Standing instructions from the user: " + trimmed + "\n\n" + base;
    }

    static String system(Mode mode) {
        switch (mode) {
            case CHAT:
                return BASE + " If the message is a question, answer it. If it is a block of text with "
                        + "no question, say what it looks like in one line and ask what to do with it.";
            case BULLETS:
                return BASE + " Task: give 3 to 6 short bullet points, each line starting with \"- \", "
                        + "in the order the text presents them.";
            case CLEAN:
                return BASE + " Task: return the same text with spacing, punctuation and sentence capitals fixed. "
                        + "Change no wording and drop nothing.";
            case SHORTEN:
                return BASE + " Task: rewrite the text at about half its length. Keep every fact and every number.";
            case REPLY:
                return BASE + " Task: write a short reply the user can edit and send. No subject line, "
                        + "no signature block beyond a simple sign-off.";
            case ACTIONS:
                return BASE + " Task: list only the things that need doing, one \"- \" line each. "
                        + "If there are none, reply exactly: No action items.";
            case SUMMARISE:
            default:
                return BASE + " Task: summarise the text in at most five sentences, in the writer's order. "
                        + "If the message is a question rather than text to summarise, answer the question.";
        }
    }
}
