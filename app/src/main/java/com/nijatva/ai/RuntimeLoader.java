package com.nijatva.ai;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.util.Log;

/**
 * Decides, once per process, whether this phone can run the chosen model at all — and only then
 * registers a runtime. Nothing here pretends: if the library is missing, the model is absent, or
 * the phone has too little RAM, the registry stays empty and the engine screen says why.
 */
final class RuntimeLoader {

    private static final String TAG = "NijatvaAI";
    private static final long HEADROOM_BYTES = 384L * 1024L * 1024L;

    private RuntimeLoader() {
    }

    static void install(Context context) {
        if (!LlamaRuntime.isAvailable()) {
            Log.i(TAG, "No native library in this build; the on-device engine stays unavailable.");
            return;
        }
        ModelCatalog.Model model = ModelCatalog.byId(EnginePrefs.onDeviceModel(context));
        if (!ModelStore.isReady(context, model)) {
            return;
        }
        long total = totalRam(context);
        long available = availableRam(context);
        long needed = model.ramBytes + HEADROOM_BYTES;
        if (total < model.ramBytes || available < needed / 2) {
            Log.i(TAG, "Not enough memory for " + model.label + " (" + total / (1024 * 1024) + " MB total)");
            return;
        }
        LlamaRuntime runtime = new LlamaRuntime(ModelStore.file(context, model).getAbsolutePath(),
                model, threads());
        if (runtime.open()) {
            OnDeviceRuntime.Registry.register(runtime);
            Log.i(TAG, "Runtime ready: " + LlamaRuntime.backendName() + " on " + model.id);
        }
    }

    /** Pure check, so it can be tested without a device. */
    static boolean fits(long totalRamBytes, long modelRamBytes) {
        return totalRamBytes > 0 && modelRamBytes > 0 && totalRamBytes >= modelRamBytes;
    }

    static boolean fits(Context context, ModelCatalog.Model model) {
        return fits(totalRam(context), model.ramBytes);
    }

    /** "2.9 GB", for a sentence a person reads. */
    static String gb(long bytes) {
        return String.format(java.util.Locale.US, "%.1f GB", bytes / (1024d * 1024d * 1024d));
    }

    static int threads() {
        int cores = Runtime.getRuntime().availableProcessors();
        return Math.max(2, Math.min(4, cores));
    }

    static long totalRam(Context context) {
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) {
            return 0L;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            return info.totalMem;
        }
        return 0L;
    }

    static long availableRam(Context context) {
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) {
            return 0L;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        return info.availMem;
    }
}
