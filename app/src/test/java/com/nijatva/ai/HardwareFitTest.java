package com.nijatva.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Downloading a gigabyte the phone cannot load is the failure this prevents. */
public class HardwareFitTest {

    private static final long GB = 1024L * 1024L * 1024L;

    @Test
    public void aPhoneWithEnoughMemoryFits() {
        assertTrue(RuntimeLoader.fits(6 * GB, 2 * GB));
        assertTrue(RuntimeLoader.fits(2 * GB, 2 * GB));
    }

    @Test
    public void aSmallPhoneDoesNot() {
        assertFalse(RuntimeLoader.fits(2 * GB, 3 * GB));
        assertFalse(RuntimeLoader.fits(1 * GB, 2 * GB));
    }

    @Test
    public void unknownNumbersNeverClaimAFit() {
        assertFalse(RuntimeLoader.fits(0, 2 * GB));
        assertFalse(RuntimeLoader.fits(4 * GB, 0));
    }

    @Test
    public void gigabytesReadLikeGigabytes() {
        assertTrue(RuntimeLoader.gb(2 * GB).startsWith("2.0"));
        assertTrue(RuntimeLoader.gb(3 * GB / 2).startsWith("1.5"));
    }
}
