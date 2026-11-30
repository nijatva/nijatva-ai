package com.nijatva.ai;

import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;

import java.io.File;

/**
 * Uses the system DownloadManager rather than a hand-rolled thread: it survives the app
 * being swiped away, shows a real notification, and stops on its own when there is no network.
 */
final class ModelDownloader {

    static final int UNKNOWN = -1;

    private ModelDownloader() {
    }

    static long enqueue(Context context, ModelCatalog.Model model) {
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(model.url));
        request.setTitle("Nijatva AI · " + model.label);
        request.setDescription("Model download · " + ModelStore.humanSize(model.bytes));
        request.setAllowedOverRoaming(false);
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS,
                "nijatva-ai/" + model.id + ".gguf");
        DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (manager == null) {
            return UNKNOWN;
        }
        try {
            return manager.enqueue(request);
        } catch (Exception e) {
            return UNKNOWN;
        }
    }

    static final class Status {
        int state = DownloadManager.STATUS_PENDING;
        long downloaded;
        long total;

        boolean isRunning() {
            return state == DownloadManager.STATUS_PENDING || state == DownloadManager.STATUS_RUNNING
                    || state == DownloadManager.STATUS_PAUSED;
        }

        boolean isDone() {
            return state == DownloadManager.STATUS_SUCCESSFUL;
        }

        boolean isFailed() {
            return state == DownloadManager.STATUS_FAILED;
        }
    }

    static Status status(Context context, long downloadId) {
        Status status = new Status();
        DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (manager == null || downloadId == UNKNOWN) {
            status.state = DownloadManager.STATUS_FAILED;
            return status;
        }
        try (Cursor cursor = manager.query(new DownloadManager.Query().setFilterById(downloadId))) {
            if (cursor != null && cursor.moveToFirst()) {
                status.state = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                status.downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                status.total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            } else {
                status.state = DownloadManager.STATUS_FAILED;
            }
        } catch (Exception e) {
            status.state = DownloadManager.STATUS_FAILED;
        }
        return status;
    }

    static void cancel(Context context, long downloadId) {
        DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (manager != null && downloadId != UNKNOWN) {
            try {
                manager.remove(downloadId);
            } catch (Exception ignored) {
                // Nothing to do: the download is already gone.
            }
        }
    }

    /** The file the DownloadManager wrote, before it is verified and moved into private storage. */
    static File staged(Context context, ModelCatalog.Model model) {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        return new File(new File(base, "nijatva-ai"), model.id + ".gguf");
    }
}
