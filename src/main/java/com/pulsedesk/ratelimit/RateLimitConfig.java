package com.pulsedesk.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;
import java.time.Duration;

/**
 * Limits comment submissions per client IP, because each one can cost a paid AI call.
 * Reading endpoints are not limited.
 */
@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfig implements WebMvcConfigurer {

    private final RateLimitProperties props;
    private final Clock clock;

    public RateLimitConfig(RateLimitProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (props.commentsPerMinute() <= 0) {
            return;
        }
        FixedWindowRateLimiter limiter =
                new FixedWindowRateLimiter(props.commentsPerMinute(), Duration.ofMinutes(1), clock);
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if ("POST".equals(request.getMethod())) {
                    // Behind a proxy this is the real client IP.
                    long retryAfter = limiter.tryAcquire(request.getRemoteAddr());
                    if (retryAfter > 0) {
                        throw new RateLimitExceededException(retryAfter);
                    }
                }
                return true;
            }
        }).addPathPatterns("/comments");
    }
}
