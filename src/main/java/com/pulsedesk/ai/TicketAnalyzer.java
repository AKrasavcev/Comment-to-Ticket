package com.pulsedesk.ai;

/** Decides whether a comment should become a support ticket. */
public interface TicketAnalyzer {

    /** @throws RuntimeException if the comment could not be analyzed */
    AnalysisResult analyze(String commentText);
}
