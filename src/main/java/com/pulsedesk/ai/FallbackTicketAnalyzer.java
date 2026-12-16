package com.pulsedesk.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tries the primary analyzer and, if it throws, answers with the fallback instead. */
public class FallbackTicketAnalyzer implements TicketAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(FallbackTicketAnalyzer.class);

    private final TicketAnalyzer primary;
    private final TicketAnalyzer fallback;

    public FallbackTicketAnalyzer(TicketAnalyzer primary, TicketAnalyzer fallback) {
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public AnalysisResult analyze(String commentText) {
        try {
            return primary.analyze(commentText);
        } catch (RuntimeException e) {
            log.warn("AI analysis failed, using keyword fallback: {}", e.getMessage());
            AnalysisResult result = fallback.analyze(commentText);
            String reason = e instanceof DailyLimitedTicketAnalyzer.DailyLimitReachedException
                    ? "daily AI limit reached" : "AI unavailable";
            return result.withAnalyzedBy(result.analyzedBy() + " (fallback: " + reason + ")");
        }
    }
}
