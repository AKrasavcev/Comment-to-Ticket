package com.pulsedesk.ai;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Caps how many comments per day (UTC) go to the paid AI analyzer, so the credit can't be drained.
 * Past the cap it throws {@link DailyLimitReachedException}, and the fallback analyzer takes over.
 */
public class DailyLimitedTicketAnalyzer implements TicketAnalyzer {

    private final TicketAnalyzer delegate;
    private final int dailyLimit;
    private final Clock clock;
    private LocalDate day;
    private int used;

    public DailyLimitedTicketAnalyzer(TicketAnalyzer delegate, int dailyLimit, Clock clock) {
        this.delegate = delegate;
        this.dailyLimit = dailyLimit;
        this.clock = clock;
    }

    @Override
    public AnalysisResult analyze(String commentText) {
        reserveCall();
        return delegate.analyze(commentText);
    }

    private synchronized void reserveCall() {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(day)) {
            day = today;
            used = 0;
        }
        if (used >= dailyLimit) {
            throw new DailyLimitReachedException(dailyLimit);
        }
        used++;
    }

    public static class DailyLimitReachedException extends RuntimeException {
        public DailyLimitReachedException(int limit) {
            super("Daily AI call limit of " + limit + " reached");
        }
    }
}
