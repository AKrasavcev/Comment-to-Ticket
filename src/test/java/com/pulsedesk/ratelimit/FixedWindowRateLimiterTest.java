package com.pulsedesk.ratelimit;

import com.pulsedesk.MutableClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FixedWindowRateLimiterTest {

    private final MutableClock clock = new MutableClock("2026-12-16T10:00:00Z");
    private final FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2, Duration.ofMinutes(1), clock);

    @Test
    void allowsUpToTheLimitThenReportsSecondsUntilNextWindow() {
        assertThat(limiter.tryAcquire("1.1.1.1")).isZero();
        assertThat(limiter.tryAcquire("1.1.1.1")).isZero();
        clock.advance(Duration.ofSeconds(15));

        assertThat(limiter.tryAcquire("1.1.1.1")).isEqualTo(45);
    }

    @Test
    void countsEachKeySeparately() {
        limiter.tryAcquire("1.1.1.1");
        limiter.tryAcquire("1.1.1.1");

        assertThat(limiter.tryAcquire("1.1.1.1")).isPositive();
        assertThat(limiter.tryAcquire("2.2.2.2")).isZero();
    }

    @Test
    void resetsInTheNextWindow() {
        limiter.tryAcquire("1.1.1.1");
        limiter.tryAcquire("1.1.1.1");
        assertThat(limiter.tryAcquire("1.1.1.1")).isPositive();

        clock.advance(Duration.ofMinutes(1));

        assertThat(limiter.tryAcquire("1.1.1.1")).isZero();
    }
}
