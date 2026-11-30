package com.nijatva.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The whole assistant: six jobs, each one a rule you could explain on a postcard.
 *
 * <p>No model, no download, no network. That is a limitation and the app says so —
 * it will not answer a question, invent a fact or translate. What it will do is take
 * the text in front of it and give back something shorter, cleaner or ready to edit.
 */
final class LocalAssistant implements Assistant {

    private static final String[][] FILLER = {
            {"in order to", "to"},
            {"due to the fact that", "because"},
            {"in spite of the fact that", "although"},
            {"at this point in time", "now"},
            {"in the event that", "if"},
            {"a large number of", "many"},
            {"a small number of", "a few"},
            {"it is important to note that", ""},
            {"please note that", ""},
            {"i think that", ""},
            {"in my opinion", ""},
            {"as a matter of fact", ""},
            {"kind of", ""},
            {"sort of", ""},
            {"basically", ""},
            {"actually", ""},
            {"really", ""},
            {"very", ""},
            {"just", ""},
            {"simply", ""},
            {"quite", ""},
            {"in order for", "for"},
            {"with regard to", "about"},
            {"in relation to", "about"},
            {"the majority of", "most"},
    };

    private static final String[] ACTION_MARKERS = {
            "need to", "needs to", "have to", "has to", "must", "should", "please",
            "remember to", "don't forget", "do not forget", "todo", "to-do", "action item",
            "deadline", "by monday", "by tuesday", "by wednesday", "by thursday",
            "by friday", "by saturday", "by sunday", "karna hai", "karni hai", "karna h",
            "bhejna", "bhej dena", "yaad rakhna",
    };

    private static final String[] THANKS = {"thank", "thanks", "dhanyavad", "shukriya", "thx"};
    private static final String[] MEETING = {
            "meeting", "call", "schedule", "calendar", "zoom", "meet", "appointment",
            "milte", "milna", "slot", "invite",
    };

    @Override
    public String name() {
        return "Rules on this device";
    }

    @Override
    public String run(Mode mode, String input) {
        if (TextUtil.isBlank(input)) {
            return "";
        }
        switch (mode) {
            case CHAT:
                return chatFallback();
            case BULLETS:
                return bullets(input);
            case CLEAN:
                return clean(input);
            case SHORTEN:
                return shorten(input);
            case REPLY:
                return reply(input);
            case ACTIONS:
                return actions(input);
            case SUMMARISE:
            default:
                return summarise(input);
        }
    }

    /**
     * The rules engine holds no conversation. It says what it can do and points at the engine that
     * can, instead of inventing an answer.
     */
    private String chatFallback() {
        return "The rules engine has six fixed jobs - Summarise, Bullets, Clean, Shorten, Reply and "
                + "Actions - and cannot answer a question. Switch to the Cloud or on-device engine in "
                + "Settings to ask one, or pick a job from the + menu.";
    }

    // ---------------------------------------------------------------- summarise

    private String summarise(String input) {
        List<String> sentences = TextUtil.sentences(input);
        if (sentences.isEmpty()) {
            return "";
        }
        if (sentences.size() <= 2) {
            return TextUtil.trimTo(join(sentences), 700);
        }
        Map<String, Integer> frequencies = TextUtil.frequencies(TextUtil.contentWords(input));
        int wanted = Math.max(2, Math.min(6, Math.round(sentences.size() * 0.35f)));
        List<Integer> picked = pick(sentences, frequencies, wanted);

        StringBuilder out = new StringBuilder();
        for (Integer index : picked) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(sentences.get(index));
        }
        String summary = out.toString().trim();
        return summary.length() > 700 ? TextUtil.trimTo(summary, 700) : summary;
    }

    // ------------------------------------------------------------------ bullets

    private String bullets(String input) {
        List<String> sentences = TextUtil.sentences(input);
        if (sentences.isEmpty()) {
            return "";
        }
        if (sentences.size() <= 2) {
            return "\u2022 " + TextUtil.trimTo(join(sentences), 220);
        }
        Map<String, Integer> frequencies = TextUtil.frequencies(TextUtil.contentWords(input));
        int wanted = Math.max(2, Math.min(6, Math.round(sentences.size() * 0.35f)));
        List<Integer> picked = pick(sentences, frequencies, wanted);

        StringBuilder out = new StringBuilder();
        for (Integer index : picked) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append("\u2022 ").append(TextUtil.trimTo(sentences.get(index), 130));
        }
        return out.toString();
    }

    /** The highest-scoring sentences, put back into the order the writer used. */
    private List<Integer> pick(List<String> sentences, Map<String, Integer> frequencies, int wanted) {
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < sentences.size(); i++) {
            indexes.add(i);
        }
        final Map<String, Integer> weights = frequencies;
        final List<String> pool = sentences;
        Collections.sort(indexes, new Comparator<Integer>() {
            @Override
            public int compare(Integer left, Integer right) {
                int byScore = Double.compare(
                        TextUtil.score(pool.get(right), weights),
                        TextUtil.score(pool.get(left), weights));
                return byScore != 0 ? byScore : left.compareTo(right);
            }
        });
        List<Integer> top = new ArrayList<>(indexes.subList(0, Math.min(wanted, indexes.size())));
        Collections.sort(top);
        return top;
    }

    // -------------------------------------------------------------------- clean

    private String clean(String input) {
        String text = input.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ');
        text = text.replaceAll("[ ]{2,}", " ");
        text = text.replaceAll(" +([,.;:!?])", "$1");
        text = text.replaceAll("([,.;:!?])(?=[^\\s\\n])", "$1 ");
        text = text.replaceAll(" +\\n", "\n");
        text = text.replaceAll("\\n +", "\n");
        text = text.replaceAll("\\n{3,}", "\n\n");

        StringBuilder out = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
                    out.append('\n');
                }
                continue;
            }
            if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
                out.append('\n');
            }
            out.append(TextUtil.capitalise(trimmed));
        }
        return out.toString().trim();
    }

    // ------------------------------------------------------------------ shorten

    private String shorten(String input) {
        String text = input;
        for (String[] pair : FILLER) {
            text = Pattern.compile("\\b" + Pattern.quote(pair[0]) + "\\b", Pattern.CASE_INSENSITIVE)
                    .matcher(text).replaceAll(pair[1]);
        }
        text = text.replaceAll("[ ]{2,}", " ").replaceAll(" +([,.;:!?])", "$1").trim();
        text = TextUtil.capitalise(text);

        int target = Math.max(90, (int) (input.trim().length() * 0.6f));
        if (text.length() <= target) {
            return text;
        }

        List<String> sentences = TextUtil.sentences(text);
        StringBuilder out = new StringBuilder();
        for (String sentence : sentences) {
            if (out.length() > 0 && out.length() + sentence.length() + 1 > target) {
                break;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(sentence);
        }
        String kept = out.toString().trim();
        return kept.isEmpty() ? TextUtil.trimTo(text, target) : kept;
    }

    // -------------------------------------------------------------------- reply

    private String reply(String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        String topic = topic(input);

        StringBuilder out = new StringBuilder("Hi,\n\n");
        if (containsAny(lower, THANKS)) {
            out.append("Thank you for the note — that helps.\n\n")
                    .append("I have it here. If anything else is needed from my side, tell me and I will send it.\n\n");
        } else if (containsAny(lower, MEETING)) {
            out.append("Thanks for the message about ").append(topic).append(".\n\n")
                    .append("I can make time for it. Send me two slots that work for you and I will confirm one.\n\n");
        } else if (lower.contains("?")) {
            out.append("Thanks for asking about ").append(topic).append(".\n\n")
                    .append("Short answer: I will check and confirm the details today.\n\n");
        } else {
            out.append("Thanks for the message about ").append(topic).append(".\n\n")
                    .append("Noted. I will go through it and get back to you.\n\n");
        }
        out.append("Regards,");
        return out.toString();
    }

    /** Up to four meaningful words, so the draft is about the right thing. */
    private String topic(String input) {
        List<String> words = TextUtil.contentWords(input);
        if (words.isEmpty()) {
            return "this";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(4, words.size()); i++) {
            if (i > 0) {
                out.append(' ');
            }
            out.append(words.get(i));
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ actions

    private String actions(String input) {
        List<String> sentences = TextUtil.sentences(input);
        StringBuilder out = new StringBuilder();
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase(Locale.ROOT);
            if (!containsAny(lower, ACTION_MARKERS)) {
                continue;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append("\u2022 ").append(TextUtil.trimTo(stripLeadIn(sentence), 140));
        }
        if (out.length() > 0) {
            return out.toString();
        }

        // Nothing matched a marker: fall back to lines that already look like list items.
        for (String line : input.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.matches("^([-*\\u2022]|\\d+[.)])\\s+.+")) {
                if (out.length() > 0) {
                    out.append('\n');
                }
                out.append("\u2022 ").append(TextUtil.trimTo(trimmed.replaceFirst("^([-*\\u2022]|\\d+[.)])\\s+", ""), 140));
            }
        }
        return out.toString();
    }

    private String stripLeadIn(String sentence) {
        return sentence.replaceFirst("(?i)^(and|also|then|so|but)\\s+", "");
    }

    // ------------------------------------------------------------------ helpers

    private String join(List<String> parts) {
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(part);
        }
        return out.toString();
    }

    private boolean containsAny(String haystack, String[] needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
