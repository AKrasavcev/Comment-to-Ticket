package com.pulsedesk.ai;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calls the Hugging Face Inference Providers chat-completions endpoint (OpenAI-compatible format).
 * Retries rate limits, server errors and timeouts with exponential backoff; other errors fail at once.
 */
public class HuggingFaceClient {

    private static final Set<Integer> RETRYABLE = Set.of(429, 500, 502, 503, 504);

    private final RestClient http;
    private final HuggingFaceProperties props;
    private final JsonMapper json = JsonMapper.builder().build();

    public HuggingFaceClient(RestClient http, HuggingFaceProperties props) {
        this.http = http;
        this.props = props;
    }

    public record Message(String role, String content) {
    }

    /** Sends the conversation and returns the model's reply text. */
    public String chat(List<Message> messages) {
        String body = json.writeValueAsString(Map.of(
                "model", props.model(),
                "messages", messages,
                "temperature", 0.1,
                "max_tokens", 300));

        for (int attempt = 0; ; attempt++) {
            try {
                String response = http.post()
                        .uri(props.apiUrl())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);
                return extractContent(response);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (!RETRYABLE.contains(status) || attempt >= props.maxRetries()) {
                    throw new HuggingFaceException("Hugging Face returned " + status + ": "
                            + errorMessage(e.getResponseBodyAsString()), e);
                }
            } catch (ResourceAccessException e) {
                if (attempt >= props.maxRetries()) {
                    throw new HuggingFaceException("Hugging Face unreachable: " + e.getMessage(), e);
                }
            }
            sleep(props.retryBackoff().multipliedBy(1L << attempt));
        }
    }

    private String extractContent(String response) {
        try {
            JsonNode content = json.readTree(response).path("choices").path(0).path("message").path("content");
            if (!content.isString() || content.asString().isBlank()) {
                throw new HuggingFaceException("Hugging Face response has no message content");
            }
            return content.asString();
        } catch (JacksonException e) {
            throw new HuggingFaceException("Hugging Face response is not valid JSON", e);
        }
    }

    /** HF errors come as {"error":"text"} or {"error":{"message":"text"}}. */
    private String errorMessage(String body) {
        try {
            JsonNode error = json.readTree(body).path("error");
            String message = error.isString() ? error.asString() : error.path("message").asString("");
            if (!message.isBlank()) {
                return message;
            }
        } catch (JacksonException ignored) {
            // not JSON; fall through to the raw body
        }
        return body.length() > 200 ? body.substring(0, 200) : body;
    }

    private static void sleep(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HuggingFaceException("Interrupted while waiting to retry");
        }
    }
}
