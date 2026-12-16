package com.pulsedesk.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Settings under {@code huggingface.*} in application.yml.
 *
 * @param token           API token; when blank the app runs on the keyword analyzer only
 * @param model           model id, optionally with a provider policy suffix such as {@code :cheapest}
 * @param maxRetries      extra attempts after a retryable failure (429 or 5xx, timeouts)
 * @param retryBackoff    wait before the first retry; doubles on each further retry
 * @param fallbackEnabled use the keyword analyzer when Hugging Face fails, instead of marking the comment FAILED
 * @param dailyCallLimit  most comments sent to Hugging Face per day (UTC); 0 or less means no limit
 */
@ConfigurationProperties("huggingface")
public record HuggingFaceProperties(String apiUrl, String token, String model,
                                    Duration connectTimeout, Duration readTimeout,
                                    Integer maxRetries, Duration retryBackoff, Boolean fallbackEnabled,
                                    Integer dailyCallLimit) {

    public HuggingFaceProperties {
        apiUrl = apiUrl == null ? "https://router.huggingface.co/v1/chat/completions" : apiUrl;
        model = model == null ? "meta-llama/Llama-3.1-8B-Instruct" : model;
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(30) : readTimeout;
        maxRetries = maxRetries == null ? 2 : maxRetries;
        retryBackoff = retryBackoff == null ? Duration.ofMillis(500) : retryBackoff;
        fallbackEnabled = fallbackEnabled == null || fallbackEnabled;
        dailyCallLimit = dailyCallLimit == null ? 500 : dailyCallLimit;
    }

    public boolean hasToken() {
        return token != null && !token.isBlank();
    }
}
