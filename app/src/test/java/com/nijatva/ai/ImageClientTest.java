package com.nijatva.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The shape chips and the sizes they ask for. */
public class ImageClientTest {

    @Test
    public void theThreeShapesMapToSizesTheApiKnows() {
        assertEquals("1024x1024", ImageClient.sizeFor(0));
        assertEquals("1024x1536", ImageClient.sizeFor(1));
        assertEquals("1536x1024", ImageClient.sizeFor(2));
    }

    @Test
    public void anUnknownIndexFallsBackToSquare() {
        assertEquals("1024x1024", ImageClient.sizeFor(7));
        assertEquals("1:1", ImageClient.aspectLabel(7));
    }

    @Test
    public void labelsMatchTheSizes() {
        assertEquals("1:1", ImageClient.aspectLabel(0));
        assertEquals("2:3", ImageClient.aspectLabel(1));
        assertEquals("3:2", ImageClient.aspectLabel(2));
    }
}
