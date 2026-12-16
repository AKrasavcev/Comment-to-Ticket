package com.pulsedesk.ai;

import com.pulsedesk.MutableClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DailyLimitedTicketAnalyzerTest {

    private final MutableClock clock = new MutableClock("2026-12-16T23:00:00Z");
    private final AtomicInteger calls = new AtomicInteger();
    private final TicketAnalyzer counting = text -> {
        calls.incrementAndGet();
        return AnalysisResult.noTicket("model");
    };
    private final DailyLimitedTicketAnalyzer limited = new DailyLimitedTicketAnalyzer(counting, 2, clock);

    @Test
    void blocksCallsPastTheDailyLimitAndResetsAtMidnightUtc() {
        limited.analyze("a");
        limited.analyze("b");

        assertThatThrownBy(() -> limited.analyze("c"))
                .isInstanceOf(DailyLimitedTicketAnalyzer.DailyLimitReachedException.class)
                .hasMessage("Daily AI call limit of 2 reached");
        assertThat(calls).hasValue(2);

        clock.advance(Duration.ofHours(1)); // 00:00 UTC next day
        limited.analyze("d");
        assertThat(calls).hasValue(3);
    }

    @Test
    void fallbackNamesTheDailyLimitAsTheReason() {
        limited.analyze("a");
        limited.analyze("b");

        AnalysisResult r = new FallbackTicketAnalyzer(limited, new KeywordTicketAnalyzer()).analyze("I was charged twice");

        assertThat(r.analyzedBy()).isEqualTo("keyword (fallback: daily AI limit reached)");
    }
}
