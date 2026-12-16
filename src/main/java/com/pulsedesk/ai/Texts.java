package com.pulsedesk.ai;

/** Text helpers shared by the analyzers. */
final class Texts {

    static final int MAX_TITLE_LENGTH = 80;
    static final int MAX_SUMMARY_LENGTH = 300;

    private Texts() {
    }

    static String firstSentence(String text) {
        return text.strip().split("(?<=[.!?])\\s+|\\R", 2)[0];
    }

    /** Collapses whitespace and cuts to {@code max} characters, ending with "…" when cut. */
    static String truncate(String s, int max) {
        s = s.strip().replaceAll("\\s+", " ");
        return s.length() <= max ? s : s.substring(0, max - 1).strip() + "…";
    }
}
