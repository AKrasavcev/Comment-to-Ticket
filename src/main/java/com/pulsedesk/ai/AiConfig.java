package com.pulsedesk.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Chooses the analyzer: Hugging Face (with keyword fallback, unless disabled) when a token is set,
 * otherwise the keyword analyzer alone, so the app also runs without a token.
 */
@Configuration
@EnableConfigurationProperties(HuggingFaceProperties.class)
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    TicketAnalyzer ticketAnalyzer(HuggingFaceProperties props) {
        TicketAnalyzer keyword = new KeywordTicketAnalyzer();
        if (!props.hasToken()) {
            log.warn("HF_TOKEN is not set: comments are analyzed by the keyword analyzer only");
            return keyword;
        }
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(props.connectTimeout()).build());
        requestFactory.setReadTimeout(props.readTimeout());
        HuggingFaceClient client = new HuggingFaceClient(
                RestClient.builder().requestFactory(requestFactory).build(), props);

        TicketAnalyzer ai = new HuggingFaceTicketAnalyzer(client, new LlmResponseParser(), props.model());
        log.info("Comments are analyzed by Hugging Face model {} (keyword fallback {})",
                props.model(), props.fallbackEnabled() ? "on" : "off");
        return props.fallbackEnabled() ? new FallbackTicketAnalyzer(ai, keyword) : ai;
    }
}
