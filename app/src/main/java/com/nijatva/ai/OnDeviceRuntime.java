package com.nijatva.ai;

/**
 * The piece that actually runs a GGUF file on the phone.
 *
 * <p>Nothing in this build implements it: shipping llama.cpp or MediaPipe LLM Inference means a
 * native library and a model format contract, and both are a separate piece of work. The app
 * therefore says "runtime not linked" instead of pretending, and the moment a runtime calls
 * {@link Registry#register}, the on-device engine starts working everywhere.
 */
interface OnDeviceRuntime {

    /** Blocking generation, used when the caller does not want a stream. */
    String generate(String systemPrompt, String userPrompt);

    /** Streaming generation. Implementations may call {@code onDone} with the full text. */
    default void generateStreaming(String systemPrompt, String userPrompt, Assistant.Listener listener) {
        generateStreaming(systemPrompt, userPrompt, null, listener);
    }

    /** Streaming generation with the conversation so far, so a follow-up question has a referent. */
    void generateStreaming(String systemPrompt, String userPrompt,
                           java.util.List<Assistant.Turn> history, Assistant.Listener listener);

    final class Registry {

        private static volatile OnDeviceRuntime runtime;

        private Registry() {
        }

        static void register(OnDeviceRuntime implementation) {
            runtime = implementation;
        }

        static OnDeviceRuntime current() {
            return runtime;
        }
    }
}
