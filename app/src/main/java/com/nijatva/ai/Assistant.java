package com.nijatva.ai;

/**
 * The one seam an engine plugs into. Three engines implement it today: the built-in rules,
 * a downloaded on-device model, and a cloud API the user brings a key for.
 *
 * <p>Streaming is optional. {@link #runStreaming} has a default that runs the blocking path
 * and reports the whole answer at once, so an engine that cannot stream still works.
 */
interface Assistant {

    /** Where the tokens are going while they arrive. */
    interface Listener {
        void onStart();

        void onDelta(String chunk);

        void onDone(String full);

        void onError(String message);
    }

    /** One earlier message in the conversation. */
    final class Turn {
        final boolean user;
        final String text;

        Turn(boolean user, String text) {
            this.user = user;
            this.text = text;
        }
    }

    /** Shown under the result, so the user always knows what produced the text. */
    String name();

    /** Runs one of the six jobs. Returns an empty string when there is nothing to say. */
    String run(Mode mode, String input) throws AssistantException;

    /** Stops an answer that is still arriving. Engines that cannot stop simply ignore it. */
    default void cancel() {
    }

    /**
     * The same run, with the conversation so far. Engines that cannot use context fall back to the
     * single-shot version instead of failing.
     */
    default void runStreaming(Mode mode, String input, java.util.List<Turn> history, Listener listener) {
        runStreaming(mode, input, listener);
    }

    default void runStreaming(Mode mode, String input, Listener listener) {
        try {
            String out = run(mode, input);
            if (out == null || out.isEmpty()) {
                listener.onDone("");
            } else {
                listener.onDone(out);
            }
        } catch (AssistantException e) {
            listener.onError(e.getMessage());
        } catch (Exception e) {
            listener.onError("Something went wrong: " + e.getMessage());
        }
    }
}
