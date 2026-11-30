package com.nijatva.ai;

import android.content.Context;

/** Picks the engine the user chose, and names it for the result card. */
final class EngineRouter {

    private EngineRouter() {
    }

    static Assistant forCurrentEngine(Context context) {
        switch (EnginePrefs.engine(context)) {
            case EnginePrefs.ON_DEVICE:
                return new ModelAssistant(context);
            case EnginePrefs.CLOUD:
                return new CloudAssistant(context);
            case EnginePrefs.AUTO:
                return new CloudAssistant(context);
            case EnginePrefs.RULES:
            default:
                return new LocalAssistant();
        }
    }

    /** The one or two words that fit in the badge on the main screen. */
    static String shortLabel(Context context) {
        switch (EnginePrefs.engine(context)) {
            case EnginePrefs.ON_DEVICE:
                return "On-device";
            case EnginePrefs.CLOUD:
                return "Cloud";
            case EnginePrefs.AUTO:
                return "Auto";
            case EnginePrefs.RULES:
            default:
                return "Rules";
        }
    }

    static String label(Context context) {
        switch (EnginePrefs.engine(context)) {
            case EnginePrefs.ON_DEVICE:
                return ModelCatalog.byId(EnginePrefs.onDeviceModel(context)).label + " · on-device";
            case EnginePrefs.CLOUD:
                return EnginePrefs.cloudModel(context) + " · cloud";
            case EnginePrefs.AUTO:
                return "Auto · best of your providers";
            case EnginePrefs.RULES:
            default:
                return "Rules on this device";
        }
    }
}
