package com.pulsedesk.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Allows up to {@code limit} calls per key in each fixed time window (e.g. per IP per minute).
 * In memory, so limits are per app instance and reset on restart, which is enough for one small instance.
 */
public class FixedWindowRateLimiter {

    /** Above this many tracked keys, entries from past windows are dropped so memory stays bounded. */
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(long index, int count) {
    }

    private final int limit;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(int limit, Duration window, Clock clock) {
        this.limit = limit;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    /**
     * Records a call for {@code key}.
     *
     * @return 0 if the call is allowed, otherwise the seconds until the next window opens
     */
    public long tryAcquire(String key) {
        long now = clock.millis();
        long index = now / windowMillis;
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.index() < index);
        }
        Window w = windows.compute(key, (k, old) ->
                old == null || old.index() != index ? new Window(index, 1) : new Window(index, old.count() + 1));
        if (w.count() <= limit) {
            return 0;
        }
        long msLeft = (index + 1) * windowMillis - now;
        return Math.max(1, (msLeft + 999) / 1000);
    }
}
