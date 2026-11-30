package com.nijatva.ai;

import android.util.Log;

/**
 * The on-device engine, implemented over a native library.
 *
 * <p>The native side is deliberately tiny and swappable: four functions, no model logic in Java.
 * This build ships a placeholder library that checks the GGUF header and echoes the prompt, so
 * the whole chain — load, generate, stream, cancel, free — is exercised on a real device. Swapping
 * in llama.cpp means replacing the C file, not this one.
 */
final class LlamaRuntime implements OnDeviceRuntime {

    /** Native calls this for every piece of text. Returning false stops generation. */
    interface TokenSink {
        boolean onToken(String piece);
    }

    private static final String TAG = "NijatvaAI";
    private static final String LIBRARY = "nijatva_llama";
    private static final boolean LOADED = load();

    private final String path;
    private final ModelCatalog.Model model;
    private final int threads;
    private long handle;

    private static boolean load() {
        try {
            System.loadLibrary(LIBRARY);
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "No native runtime in this build: " + error.getMessage());
            return false;
        }
    }

    static boolean isAvailable() {
        return LOADED;
    }

    /** "stub-echo-1", or whatever the linked library reports. */
    static String backendName() {
        if (!LOADED) {
            return "none";
        }
        try {
            String name = nativeBackend();
            return name == null ? "unknown" : name;
        } catch (Throwable error) {
            return "unknown";
        }
    }

    static boolean isStub() {
        return backendName().startsWith("stub");
    }

    LlamaRuntime(String path, ModelCatalog.Model model, int threads) {
        this.path = path;
        this.model = model;
        this.threads = threads;
    }

    /** Loads the model once. Returns false when the file cannot be opened or is not a GGUF. */
    synchronized boolean open() {
        if (!LOADED) {
            return false;
        }
        if (handle != 0) {
            return true;
        }
        try {
            handle = nativeLoad(path, model.contextSize, threads);
        } catch (Throwable error) {
            Log.w(TAG, "Model load failed: " + error.getMessage());
            handle = 0;
        }
        return handle != 0;
    }

    synchronized void close() {
        if (handle != 0 && LOADED) {
            try {
                nativeFree(handle);
            } catch (Throwable ignored) {
                // The process is going away anyway.
            }
            handle = 0;
        }
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        final StringBuilder out = new StringBuilder();
        int code = stream(systemPrompt, userPrompt, null, new TokenSink() {
            @Override
            public boolean onToken(String piece) {
                out.append(piece);
                return true;
            }
        });
        if (code < 0) {
            throw new IllegalStateException("The runtime could not generate. Is the model file intact?");
        }
        return out.toString().trim();
    }

    @Override
    public void generateStreaming(String systemPrompt, String userPrompt,
                                  java.util.List<Assistant.Turn> history, final Assistant.Listener listener) {
        final StringBuilder out = new StringBuilder();
        int code = stream(systemPrompt, userPrompt, history, new TokenSink() {
            @Override
            public boolean onToken(String piece) {
                out.append(piece);
                listener.onDelta(piece);
                return true;
            }
        });
        if (code < 0) {
            listener.onError("The runtime could not generate. Is the model file intact?");
        } else {
            listener.onDone(out.toString().trim());
        }
    }

    private int stream(String systemPrompt, String userPrompt,
                       java.util.List<Assistant.Turn> history, TokenSink sink) {
        if (!open()) {
            return -1;
        }
        String prompt = PromptFormat.forModel(model, systemPrompt, userPrompt, history);
        try {
            return nativeGenerate(handle, prompt, 512, 0.3f, sink);
        } catch (Throwable error) {
            Log.w(TAG, "Generation failed: " + error.getMessage());
            return -1;
        }
    }

    private native long nativeLoad(String path, int contextSize, int threads);

    private native int nativeGenerate(long handle, String prompt, int maxTokens, float temperature, TokenSink sink);

    private native void nativeFree(long handle);

    private static native String nativeBackend();
}
