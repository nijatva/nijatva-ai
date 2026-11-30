package com.nijatva.ai;

import android.content.Context;

/**
 * The on-device engine: a downloaded GGUF file, run by whichever {@link OnDeviceRuntime} is
 * linked into the build. With no runtime linked it refuses in plain words rather than
 * quietly falling back to the rules and calling the answer a model's.
 */
final class ModelAssistant implements Assistant {

    private final Context context;
    private final ModelCatalog.Model model;

    ModelAssistant(Context context) {
        this.context = context.getApplicationContext();
        this.model = ModelCatalog.byId(EnginePrefs.onDeviceModel(this.context));
    }

    @Override
    public String name() {
        return model.label + " · on-device" + (LlamaRuntime.isStub() ? " (stub)" : "");
    }

    @Override
    public String run(Mode mode, String input) {
        if (!ModelStore.isReady(context, model)) {
            throw new AssistantException(model.label + " is not downloaded yet. Settings, AI engine, Models.");
        }
        OnDeviceRuntime runtime = OnDeviceRuntime.Registry.current();
        if (runtime == null) {
            throw new AssistantException("This build has no inference runtime linked. "
                    + "The model is on disk and ready; the engine that reads it is the next piece of work.");
        }
        return runtime.generate(
                Prompts.system(mode, EnginePrefs.customInstructions(context)), input);
    }

    @Override
    public void runStreaming(Mode mode, String input, java.util.List<Turn> history, Listener listener) {
        if (!ModelStore.isReady(context, model)) {
            listener.onError(model.label + " is not downloaded yet. Settings, AI engine, Models.");
            return;
        }
        OnDeviceRuntime runtime = OnDeviceRuntime.Registry.current();
        if (runtime == null) {
            listener.onError("This build has no inference runtime linked. "
                    + "The model is on disk and ready; the engine that reads it is the next piece of work.");
            return;
        }
        listener.onStart();
        runtime.generateStreaming(
                Prompts.system(mode, EnginePrefs.customInstructions(context)), input, history, listener);
    }
}
