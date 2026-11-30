package com.nijatva.ai;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;

/** Where a downloaded model lives, and whether it is really the file we expected. */
final class ModelStore {

    private ModelStore() {
    }

    static File dir(Context context) {
        File dir = new File(context.getFilesDir(), "models");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    static File file(Context context, ModelCatalog.Model model) {
        return new File(dir(context), model.id + ".gguf");
    }

    static boolean isReady(Context context, ModelCatalog.Model model) {
        File file = file(context, model);
        return file.exists() && file.length() == model.bytes;
    }

    static void delete(Context context, ModelCatalog.Model model) {
        File file = file(context, model);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    static long bytesOnDisk(Context context, ModelCatalog.Model model) {
        File file = file(context, model);
        return file.exists() ? file.length() : 0L;
    }

    /** Streams the file once. A 469 MB model takes a couple of seconds on a modern phone. */
    static boolean verify(File file, String expectedSha256) {
        if (file == null || !file.exists()) {
            return false;
        }
        if (expectedSha256 == null || expectedSha256.isEmpty()) {
            // Nothing to compare against: the byte count was already checked when the file was moved.
            return true;
        }
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[1 << 16];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return toHex(digest.digest()).equalsIgnoreCase(expectedSha256);
        } catch (Exception e) {
            return false;
        }
    }

    static boolean move(File from, File to) {
        if (from == null || !from.exists()) {
            return false;
        }
        if (to.exists()) {
            //noinspection ResultOfMethodCallIgnored
            to.delete();
        }
        if (from.renameTo(to)) {
            return true;
        }
        try (InputStream in = new FileInputStream(from);
             java.io.FileOutputStream out = new java.io.FileOutputStream(to)) {
            byte[] buffer = new byte[1 << 16];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            //noinspection ResultOfMethodCallIgnored
            from.delete();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static String humanSize(long bytes) {
        if (bytes <= 0) {
            return "0 MB";
        }
        double mb = bytes / (1024d * 1024d);
        if (mb < 1000) {
            return String.format(Locale.US, "%.0f MB", mb);
        }
        return String.format(Locale.US, "%.1f GB", mb / 1024d);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            out.append(String.format(Locale.US, "%02x", value));
        }
        return out.toString();
    }
}
