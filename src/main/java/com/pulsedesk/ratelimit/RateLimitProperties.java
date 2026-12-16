package com.pulsedesk.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code rate-limit.*}.
 *
 * @param commentsPerMinute how many comments one client IP may submit per minute; 0 or less disables the limit
 */
@ConfigurationProperties("rate-limit")
public record RateLimitProperties(Integer commentsPerMinute) {

    public RateLimitProperties {
        commentsPerMinute = commentsPerMinute == null ? 10 : commentsPerMinute;
    }
}
