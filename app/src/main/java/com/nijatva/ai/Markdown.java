package com.nijatva.ai;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.BackgroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;

import com.nijatva.signature.SignatureTheme;

import java.util.ArrayList;
import java.util.List;

/**
 * Just enough Markdown for model answers: headings, bullets, quotes, fenced code, bold, italic and
 * inline code. No library, no WebView — a few spans on a TextView.
 */
final class Markdown {

    static final int PARAGRAPH = 0;
    static final int HEADING = 1;
    static final int BULLET = 2;
    static final int QUOTE = 3;
    static final int CODE = 4;

    static final class Block {
        final int kind;
        final String text;

        Block(int kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private Markdown() {
    }

    /** Splits the answer into blocks. Pure text in, pure text out: testable on the JVM. */
    static List<Block> blocks(String source) {
        List<Block> blocks = new ArrayList<>();
        if (source == null || source.trim().isEmpty()) {
            return blocks;
        }
        String[] lines = source.replace("\r\n", "\n").split("\n", -1);
        boolean inCode = false;
        StringBuilder code = new StringBuilder();
        StringBuilder paragraph = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.startsWith("```")) {
                if (inCode) {
                    blocks.add(new Block(CODE, code.toString().trim()));
                    code.setLength(0);
                    inCode = false;
                } else {
                    flush(blocks, paragraph);
                    inCode = true;
                }
                continue;
            }
            if (inCode) {
                if (code.length() > 0) {
                    code.append('\n');
                }
                code.append(line);
                continue;
            }

            if (trimmed.isEmpty()) {
                flush(blocks, paragraph);
                continue;
            }
            if (trimmed.startsWith("#")) {
                flush(blocks, paragraph);
                blocks.add(new Block(HEADING, trimmed.replaceFirst("^#+\\s*", "")));
                continue;
            }
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("\u2022 ")) {
                flush(blocks, paragraph);
                blocks.add(new Block(BULLET, trimmed.substring(2).trim()));
                continue;
            }
            if (trimmed.startsWith("> ")) {
                flush(blocks, paragraph);
                blocks.add(new Block(QUOTE, trimmed.substring(2).trim()));
                continue;
            }
            if (paragraph.length() > 0) {
                paragraph.append(' ');
            }
            paragraph.append(trimmed);
        }

        if (inCode && code.length() > 0) {
            blocks.add(new Block(CODE, code.toString().trim()));
        }
        flush(blocks, paragraph);
        return blocks;
    }

    private static void flush(List<Block> blocks, StringBuilder paragraph) {
        if (paragraph.length() > 0) {
            blocks.add(new Block(PARAGRAPH, paragraph.toString().trim()));
            paragraph.setLength(0);
        }
    }

    /** Renders blocks to a Spannable for a TextView. */
    static CharSequence render(Context context, String source) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        List<Block> blocks = blocks(source);
        int accent = SignatureTheme.accent(context);
        int codeBackground = SignatureTheme.soft(accent, 0x1A);

        for (Block block : blocks) {
            int start = out.length();
            switch (block.kind) {
                case HEADING:
                    out.append(block.text).append('\n');
                    out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length() - 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new RelativeSizeSpan(1.12f), start, out.length() - 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case BULLET:
                    out.append("\u2022 ").append(block.text).append('\n');
                    break;
                case QUOTE:
                    out.append(block.text).append('\n');
                    out.setSpan(new StyleSpan(Typeface.ITALIC), start, out.length() - 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case CODE:
                    out.append(block.text).append('\n');
                    out.setSpan(new TypefaceSpan("monospace"), start, out.length() - 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new BackgroundColorSpan(codeBackground), start, out.length() - 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.append('\n');
                    break;
                case PARAGRAPH:
                default:
                    out.append(block.text).append('\n');
                    break;
            }
            out.append(block.kind == CODE ? "" : "");
        }

        inline(out);
        return out;
    }

    /** Bold, italic and inline code inside the text that is already there. */
    private static void inline(SpannableStringBuilder text) {
        apply(text, "**", new SpanFactory() {
            @Override
            public Object make() {
                return new StyleSpan(Typeface.BOLD);
            }
        });
        apply(text, "`", new SpanFactory() {
            @Override
            public Object make() {
                return new TypefaceSpan("monospace");
            }
        });
    }

    private interface SpanFactory {
        Object make();
    }

    private static void apply(SpannableStringBuilder text, String marker, SpanFactory factory) {
        int from = 0;
        while (true) {
            int open = text.toString().indexOf(marker, from);
            if (open < 0) {
                return;
            }
            int close = text.toString().indexOf(marker, open + marker.length());
            if (close < 0) {
                return;
            }
            text.delete(close, close + marker.length());
            text.delete(open, open + marker.length());
            text.setSpan(factory.make(), open, close - marker.length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            from = close - marker.length();
        }
    }
}
