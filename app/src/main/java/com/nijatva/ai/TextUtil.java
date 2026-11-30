package com.nijatva.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Small, boring text helpers. Everything here is deterministic: the same input always
 * gives the same output, which is the whole reason the app can be honest about what it does.
 */
final class TextUtil {

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "a", "an", "the", "and", "or", "but", "if", "then", "than", "so", "of", "to", "in",
            "on", "at", "by", "for", "with", "from", "as", "is", "are", "was", "were", "be",
            "been", "being", "it", "its", "this", "that", "these", "those", "i", "you", "he",
            "she", "we", "they", "me", "him", "her", "us", "them", "my", "your", "his", "their",
            "our", "not", "no", "do", "does", "did", "have", "has", "had", "will", "would",
            "can", "could", "should", "may", "might", "must", "about", "into", "over", "after",
            "before", "up", "down", "out", "just", "also", "very", "more", "most", "some", "any",
            "all", "each", "there", "here", "when", "what", "which", "who", "whom", "how", "why",
            "ki", "ka", "ke", "ko", "se", "me", "mein", "hai", "hain", "aur", "par", "bhi",
            "yeh", "ye", "vah", "vo", "ek", "tha", "thi", "the"));

    private TextUtil() {
    }

    /** Splits on sentence enders, including the Devanagari danda, and on line breaks. */
    static List<String> sentences(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) {
            return out;
        }
        for (String line : text.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            for (String part : trimmed.split("(?<=[.!?\u0964])\\s+")) {
                String sentence = part.trim();
                if (!sentence.isEmpty()) {
                    out.add(sentence);
                }
            }
        }
        return out;
    }

    static List<String> contentWords(String text) {
        List<String> words = new ArrayList<>();
        if (text == null) {
            return words;
        }
        for (String raw : text.toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (raw.length() < 2 || STOP.contains(raw)) {
                continue;
            }
            words.add(raw);
        }
        return words;
    }

    static Map<String, Integer> frequencies(List<String> words) {
        Map<String, Integer> map = new HashMap<>();
        for (String word : words) {
            Integer seen = map.get(word);
            map.put(word, seen == null ? 1 : seen + 1);
        }
        return map;
    }

    /** Score of a sentence: the weight of its content words, damped by its length. */
    static double score(String sentence, Map<String, Integer> frequencies) {
        List<String> words = contentWords(sentence);
        if (words.isEmpty()) {
            return 0d;
        }
        int total = 0;
        for (String word : words) {
            Integer weight = frequencies.get(word);
            total += weight == null ? 0 : weight;
        }
        return total / Math.sqrt(words.size() + 2d);
    }

    /** Cuts at a word boundary, adding an ellipsis only when something was actually cut. */
    static String trimTo(String text, int max) {
        if (text == null) {
            return "";
        }
        String flat = text.replaceAll("\\s+", " ").trim();
        if (flat.length() <= max) {
            return flat;
        }
        int cut = flat.lastIndexOf(' ', max - 1);
        if (cut < max / 2) {
            cut = max - 1;
        }
        return flat.substring(0, cut).trim() + "\u2026";
    }

    static String capitalise(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean start = true;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (start && Character.isLetter(c)) {
                out.append(Character.toUpperCase(c));
                start = false;
            } else {
                out.append(c);
                if (c == '.' || c == '!' || c == '?') {
                    start = true;
                } else if (!Character.isWhitespace(c) && c != '"' && c != '\'') {
                    start = false;
                }
            }
        }
        return out.toString();
    }

    static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
