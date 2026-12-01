package com.nijatva.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Turns a photo into the one thing a vision endpoint understands: a JPEG data URL.
 *
 * <p>Downscaled to 1024 px on the long edge and re-encoded at 80%, which is enough to read a page
 * and small enough to post over a phone connection.
 */
final class ImageUtil {

    private static final int MAX_EDGE = 1024;
    private static final int MAX_BYTES = 12 * 1024 * 1024;

    private ImageUtil() {
    }

    static String dataUrl(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            int total = 0;
            while ((read = in.read(chunk)) != -1) {
                raw.write(chunk, 0, read);
                total += read;
                if (total > MAX_BYTES) {
                    return null;
                }
            }
            return dataUrl(raw.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    static String dataUrl(byte[] bytes) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        int longest = Math.max(bounds.outWidth, bounds.outHeight);

        int sample = 1;
        while (longest / sample > MAX_EDGE) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        return dataUrl(bitmap);
    }

    static String dataUrl(Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, jpeg);
        String encoded = Base64.encodeToString(jpeg.toByteArray(), Base64.NO_WRAP);
        return "data:image/jpeg;base64," + encoded;
    }

    /** The other direction: the data URL we already hold, back as a Bitmap for the on-device reader. */
    static Bitmap bitmap(String dataUrl) {
        if (dataUrl == null) {
            return null;
        }
        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            return null;
        }
        try {
            byte[] bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Throwable error) {
            return null;
        }
    }
}
