package com.nijatva.ai;

import android.content.Context;

import java.util.List;
import java.util.Locale;

/**
 * Picks a provider and a model for the message in hand.
 *
 * <p>This is a rule-based chooser, not a trained router: it looks at the message (length, script,
 * keywords, whether an image is attached) and at the models you have saved, and it always says why
 * it chose what it chose. It only ever picks a provider you have already set up with a key.
 */
final class AutoPilot {

    static final class Choice {
        final Providers.Profile profile;
        final String model;
        final String reason;

        Choice(Providers.Profile profile, String model, String reason) {
            this.profile = profile;
            this.model = model;
            this.reason = reason;
        }
    }

    private static final String[] CODE = {
            "code", "function", "bug", "compile", "kotlin", "java", "python", "gradle", "error",
            "stack trace", "api", "regex", "sql"
    };
    private static final String[] HINDI = {
            "hindi", "hinglish", "translate", "anuvad", "matlab", "kya", "kaise", "kyun"
    };

    private AutoPilot() {
    }

    /** Null when no saved provider has a key yet. */
    static Choice choose(Context context, String text, boolean hasImage) {
        List<Providers.Profile> profiles = Providers.all(context);
        Providers.Profile best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Providers.Profile profile : profiles) {
            String key = Providers.key(context, profile.id);
            if (key == null || key.trim().isEmpty()) {
                continue;
            }
            int score = score(profile.model, text, hasImage);
            if (score > bestScore) {
                bestScore = score;
                best = profile;
            }
        }
        if (best == null) {
            return null;
        }
        return new Choice(best, best.model, reasonFor(text, hasImage));
    }

    /**
     * Higher is better. The hints are model-name based because that is the only capability
     * information a client can honestly have without asking the provider.
     */
    static int score(String model, String text, boolean hasImage) {
        String id = model == null ? "" : model.toLowerCase(Locale.ROOT);
        String body = text == null ? "" : text.toLowerCase(Locale.ROOT);
        int score = 0;

        if (hasImage) {
            if (ModelSuggestions.readsImages(id)) {
                score += 6;
            } else {
                score -= 6;
            }
        }
        boolean big = id.contains("105b") || id.contains("70b") || id.contains("pro")
                || id.contains("large") || id.contains("1.5b");
        boolean small = id.contains("flash") || id.contains("mini") || id.contains("small")
                || id.contains("0.5b") || id.contains("360m");

        if (body.length() > 1500) {
            score += big ? 3 : 0;
            score -= small ? 1 : 0;
        } else if (body.length() < 80) {
            score += small ? 2 : 0;
        }
        if (contains(body, HINDI) || hasDevanagari(text)) {
            score += id.contains("sarvam") || id.contains("indus") || id.contains("glm") ? 3 : 0;
        }
        if (contains(body, CODE)) {
            score += id.contains("coder") || id.contains("code") || id.contains("deepseek") ? 3 : 0;
        }
        return score;
    }

    /** A sentence the user can read under the answer. */
    static String reasonFor(String text, boolean hasImage) {
        String body = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (hasImage) {
            return "an image is attached, so a model that reads images was used";
        }
        if (contains(body, CODE)) {
            return "this looks like code, so a coding-leaning model was used";
        }
        if (contains(body, HINDI) || hasDevanagari(text)) {
            return "this is Hindi or a translation ask, so an Indic model was used";
        }
        if (body.length() > 1500) {
            return "this is a long message, so a larger model was used";
        }
        if (body.length() < 80) {
            return "this is short, so a fast model was used";
        }
        return "the best-scoring model among your saved providers was used";
    }

    private static boolean contains(String body, String[] needles) {
        for (String needle : needles) {
            if (body.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasDevanagari(String text) {
        if (text == null) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x0900 && c <= 0x097F) {
                return true;
            }
        }
        return false;
    }
}
