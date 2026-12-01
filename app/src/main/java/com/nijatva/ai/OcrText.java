package com.nijatva.ai;

/**
 * Tidying for recognised text. Kept apart from {@link TesseractOcr} so it can be tested on the JVM
 * without the native library.
 */
final class OcrText {

    /** The languages bundled in the APK, in Tesseract's {@code eng+hin} form. */
    static final String LANGUAGES = "eng+hin";

    private OcrText() {
    }

    /**
     * Tesseract returns text with ragged trailing spaces, stray blank lines and often a leading
     * empty line. This makes it something a person can paste, without changing a single word.
     */
    static String tidy(String raw) {
        if (raw == null) {
            return "";
        }
        String[] lines = raw.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder out = new StringBuilder();
        int blankRun = 0;
        for (String line : lines) {
            String trimmed = line.replaceAll("[ \\t]+$", "");
            if (trimmed.trim().isEmpty()) {
                blankRun++;
                continue;
            }
            if (out.length() > 0) {
                out.append(blankRun > 0 ? "\n\n" : "\n");
            }
            out.append(trimmed);
            blankRun = 0;
        }
        return out.toString().trim();
    }

    /** True when there is something worth putting in the composer. */
    static boolean isUseful(String text) {
        return text != null && text.replaceAll("[^\\p{L}\\p{N}]", "").length() >= 3;
    }
}
