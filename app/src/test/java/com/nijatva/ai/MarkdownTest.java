package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** The block splitter is plain text in, plain text out — so it is pinned here. */
public class MarkdownTest {

    @Test
    public void paragraphsJoinAcrossLines() {
        List<Markdown.Block> blocks = Markdown.blocks("one line\nsecond line\n\nnext para");
        assertEquals(2, blocks.size());
        assertEquals(Markdown.PARAGRAPH, blocks.get(0).kind);
        assertEquals("one line second line", blocks.get(0).text);
        assertEquals("next para", blocks.get(1).text);
    }

    @Test
    public void headingsAndBulletsAreSeparateBlocks() {
        List<Markdown.Block> blocks = Markdown.blocks("# Title\n- first\n- second");
        assertEquals(3, blocks.size());
        assertEquals(Markdown.HEADING, blocks.get(0).kind);
        assertEquals("Title", blocks.get(0).text);
        assertEquals(Markdown.BULLET, blocks.get(1).kind);
        assertEquals("first", blocks.get(1).text);
    }

    @Test
    public void fencedCodeKeepsItsLines() {
        List<Markdown.Block> blocks = Markdown.blocks("before\n```\nint x = 1;\nreturn x;\n```\nafter");
        assertEquals(3, blocks.size());
        assertEquals(Markdown.CODE, blocks.get(1).kind);
        assertEquals("int x = 1;\nreturn x;", blocks.get(1).text);
        assertEquals("after", blocks.get(2).text);
    }

    @Test
    public void quotesAreTheirOwnBlock() {
        List<Markdown.Block> blocks = Markdown.blocks("> noted");
        assertEquals(1, blocks.size());
        assertEquals(Markdown.QUOTE, blocks.get(0).kind);
        assertEquals("noted", blocks.get(0).text);
    }

    @Test
    public void plainTextIsOneBlock() {
        List<Markdown.Block> blocks = Markdown.blocks("Just a sentence with no markup at all.");
        assertEquals(1, blocks.size());
        assertTrue(blocks.get(0).text.startsWith("Just a sentence"));
    }

    @Test
    public void emptyInputGivesNoBlocks() {
        assertTrue(Markdown.blocks("").isEmpty());
        assertTrue(Markdown.blocks(null).isEmpty());
    }
}
