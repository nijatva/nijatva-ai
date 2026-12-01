package com.nijatva.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * On-device OCR. The language data travels in the APK and is copied once into the app's private
 * storage, because Tesseract reads it from a directory, not from assets.
 *
 * <p>Runs off the UI thread; the caller decides what to do with an empty result.
 */
final class TesseractOcr {

    private static final String TAG = "NijatvaOcr";
    private static final String ASSET_DIR = "tessdata";

    private TesseractOcr() {
    }

    /** False when the build has no language data, which is the only thing that can be missing. */
    static boolean isBundled(Context context) {
        try {
            String[] names = context.getAssets().list(ASSET_DIR);
            return names != null && names.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** Null when nothing readable was found. */
    static String extract(Context context, Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }
        File root = new File(context.getFilesDir(), "tesseract");
        File tessdata = new File(root, ASSET_DIR);
        try {
            copyIfMissing(context, tessdata);
        } catch (Exception e) {
            Log.w(TAG, "Could not unpack language data: " + e.getMessage());
            return null;
        }

        TessBaseAPI api = new TessBaseAPI();
        try {
            if (!api.init(root.getAbsolutePath(), OcrText.LANGUAGES)) {
                Log.w(TAG, "Tesseract could not initialise from " + root.getAbsolutePath());
                return null;
            }
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);
            api.setImage(bitmap);
            String text = OcrText.tidy(api.getUTF8Text());
            return OcrText.isUseful(text) ? text : null;
        } catch (Throwable error) {
            Log.w(TAG, "Recognition failed: " + error.getMessage());
            return null;
        } finally {
            try {
                api.recycle();
            } catch (Throwable ignored) {
                // Recycling twice is not worth a crash on the way out.
            }
        }
    }

    private static void copyIfMissing(Context context, File tessdata) throws Exception {
        String[] names = context.getAssets().list(ASSET_DIR);
        if (names == null) {
            return;
        }
        if (!tessdata.exists() && !tessdata.mkdirs()) {
            throw new java.io.IOException("could not create " + tessdata);
        }
        for (String name : names) {
            File target = new File(tessdata, name);
            if (target.exists() && target.length() > 0) {
                continue;
            }
            try (InputStream in = context.getAssets().open(ASSET_DIR + "/" + name);
                 OutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
        }
    }
}
