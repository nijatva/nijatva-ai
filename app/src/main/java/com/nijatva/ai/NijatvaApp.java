package com.nijatva.ai;

import android.app.Application;

/** Runs before any screen, so the engine is either ready or honestly absent by the first tap. */
public class NijatvaApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ModelCatalog.loadCustom(this);
        RuntimeLoader.install(this);
    }
}
