package com.nijatva.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;

/** A model added from a URL may have no published hash; the byte count still has to match. */
public class ModelStoreTest {

    @Test
    public void noHashFallsBackToTheSizeCheck() throws Exception {
        File file = File.createTempFile("nijatva", ".gguf");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(new byte[]{'G', 'G', 'U', 'F'});
        }
        assertTrue(ModelStore.verify(file, ""));
        assertTrue(ModelStore.verify(file, null));
        file.delete();
    }

    @Test
    public void aWrongHashIsRefused() throws Exception {
        File file = File.createTempFile("nijatva", ".gguf");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write("hello".getBytes("UTF-8"));
        }
        assertFalse(ModelStore.verify(file, "0000000000000000000000000000000000000000000000000000000000000000"));
        file.delete();
    }

    @Test
    public void aMissingFileIsNeverVerified() {
        assertFalse(ModelStore.verify(new File("/nonexistent/nijatva.gguf"), ""));
    }
}
