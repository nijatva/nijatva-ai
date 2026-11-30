package com.nijatva.ai;

/** A failure the user can do something about, so the message is written for them, not for a log. */
final class AssistantException extends RuntimeException {

    AssistantException(String message) {
        super(message);
    }
}
