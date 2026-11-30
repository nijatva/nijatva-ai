package com.nijatva.ai;

/** What the assistant is asked to do with the text. Six jobs, no free-form prompt. */
public enum Mode {

    CHAT("chat"),
    SUMMARISE("summarise"),
    BULLETS("bullets"),
    CLEAN("clean"),
    SHORTEN("shorten"),
    REPLY("reply"),
    ACTIONS("actions");

    public final String key;

    Mode(String key) {
        this.key = key;
    }

    public static Mode fromKey(String key) {
        if (key != null) {
            for (Mode mode : values()) {
                if (mode.key.equals(key)) {
                    return mode;
                }
            }
        }
        return CHAT;
    }
}
