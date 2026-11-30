package com.nijatva.ai;

/**
 * The text a model actually sees.
 *
 * <p>Two families, two formats. Qwen2.5 and SmolLM2 use ChatML with a system role. Project Indus
 * has no system role at all — its markers are the Devanagari words for user and assistant — so
 * the system prompt is folded into the user turn, and the stop token is {@code </s>}.
 */
final class PromptFormat {

    private PromptFormat() {
    }

    static String forModel(ModelCatalog.Model model, String systemPrompt, String userPrompt) {
        return forModel(model, systemPrompt, userPrompt, null);
    }

    static String forModel(ModelCatalog.Model model, String systemPrompt, String userPrompt,
                           java.util.List<Assistant.Turn> history) {
        if (model.promptStyle == ModelCatalog.INDUS) {
            return indus(systemPrompt, userPrompt, model.contextSize, history);
        }
        return chatml(systemPrompt, userPrompt, model.contextSize, history);
    }

    private static java.util.List<Assistant.Turn> recent(java.util.List<Assistant.Turn> history) {
        if (history == null) {
            return java.util.Collections.emptyList();
        }
        return history.subList(Math.max(0, history.size() - 8), history.size());
    }

    static String chatml(String systemPrompt, String userPrompt, int contextSize) {
        return chatml(systemPrompt, userPrompt, contextSize, null);
    }

    static String chatml(String systemPrompt, String userPrompt, int contextSize,
                         java.util.List<Assistant.Turn> history) {
        StringBuilder out = new StringBuilder();
        out.append("<|im_start|>system\n").append(systemPrompt).append("<|im_end|>\n");
        for (Assistant.Turn turn : recent(history)) {
            out.append("<|im_start|>").append(turn.user ? "user" : "assistant").append('\n')
                    .append(fit(turn.text, budgetFor(contextSize) / 2)).append("<|im_end|>\n");
        }
        out.append("<|im_start|>user\n").append(fit(userPrompt, budgetFor(contextSize)))
                .append("<|im_end|>\n<|im_start|>assistant\n");
        return out.toString();
    }

    /** Indus 1.1B: {@code <s>उपयोगकर्ता … </s>\n<s>सहायक}, with the instructions folded in. */
    static String indus(String systemPrompt, String userPrompt, int contextSize) {
        return indus(systemPrompt, userPrompt, contextSize, null);
    }

    static String indus(String systemPrompt, String userPrompt, int contextSize,
                        java.util.List<Assistant.Turn> history) {
        String body = fit(userPrompt, budgetFor(contextSize));
        String instructions = systemPrompt == null ? "" : systemPrompt.trim();
        if (!instructions.isEmpty()) {
            body = "[\u0928\u093f\u0930\u094d\u0926\u0947\u0936] " + instructions + "\n\n" + body;
        }
        StringBuilder out = new StringBuilder();
        for (Assistant.Turn turn : recent(history)) {
            out.append("<s>")
                    .append(turn.user ? "\u0909\u092a\u092f\u094b\u0917\u0915\u0930\u094d\u0924\u093e" : "\u0938\u0939\u093e\u092f\u0915")
                    .append('\n').append(fit(turn.text, budgetFor(contextSize) / 2)).append("</s>\n");
        }
        out.append("<s>\u0909\u092a\u092f\u094b\u0917\u0915\u0930\u094d\u0924\u093e\n").append(body).append("</s>\n")
                .append("<s>\u0938\u0939\u093e\u092f\u0915\n");
        return out.toString();
    }
    /** Roughly three characters per token, minus room for the answer. */
    static int budgetFor(int contextSize) {
        int tokens = Math.max(128, contextSize - 640);
        return tokens * 3;
    }

    /**
     * Keeps the start and the end and drops the middle, because the end of a pasted document
     * usually carries the ask, and the start carries the subject.
     */
    static String fit(String text, int budget) {
        if (text == null) {
            return "";
        }
        if (text.length() <= budget) {
            return text;
        }
        int half = budget / 2;
        return text.substring(0, half) + "\n\n[\u2026 middle trimmed to fit the context window \u2026]\n\n"
                + text.substring(text.length() - half);
    }
}
