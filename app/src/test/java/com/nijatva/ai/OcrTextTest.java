package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The tidying that turns Tesseract's raw output into something worth pasting. */
public class OcrTextTest {

    @Test
    public void trailingSpacesGoAndBlankRunsCollapse() {
        String raw = "Invoice 1234   \n\n\n\nTotal: 500  \n\n";
        assertEquals("Invoice 1234\n\nTotal: 500", OcrText.tidy(raw));
    }

    @Test
    public void aSingleBlankLineIsKeptAsAParagraphBreak() {
        assertEquals("first\n\nsecond", OcrText.tidy("first\n\nsecond"));
    }

    @Test
    public void wordsAreNeverChanged() {
        String raw = "  हिन्दी  के अक्षर\n";
        assertTrue(OcrText.tidy(raw).contains("हिन्दी"));
    }

    @Test
    public void nothingAtAllStaysNothing() {
        assertEquals("", OcrText.tidy(null));
        assertEquals("", OcrText.tidy("   \n\n  \n"));
    }

    @Test
    public void usefulnessNeedsThreeRealCharacters() {
        assertFalse(OcrText.isUseful(""));
        assertFalse(OcrText.isUseful("ab"));
        assertFalse(OcrText.isUseful(" ... "));
        assertTrue(OcrText.isUseful("abc"));
        assertTrue(OcrText.isUseful("अबस"));
    }

    @Test
    public void theBundledLanguagesAreEnglishAndHindi() {
        assertEquals("eng+hin", OcrText.LANGUAGES);
    }
}
