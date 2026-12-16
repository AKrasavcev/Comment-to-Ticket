package com.pulsedesk.ai;

import com.pulsedesk.ai.HuggingFaceClient.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class HuggingFaceClientTest {

    private static final String URL = "https://hf.test/v1/chat/completions";
    private static final List<Message> MESSAGES = List.of(new Message("user", "hi"));
    private static final String OK = """
            {"choices": [{"message": {"role": "assistant", "content": "{\\"isTicket\\": false}"}}]}""";

    private MockRestServiceServer server;
    private HuggingFaceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        HuggingFaceProperties props = new HuggingFaceProperties(URL, "hf_secret", "some/model",
                null, null, 2, Duration.ofMillis(1), true, null);
        client = new HuggingFaceClient(builder.build(), props);
    }

    @Test
    void sendsChatRequestAndReturnsContent() {
        server.expect(once(), requestTo(URL))
                .andExpect(header("Authorization", "Bearer hf_secret"))
                .andExpect(jsonPath("$.model").value("some/model"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("hi"))
                .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));

        assertThat(client.chat(MESSAGES)).isEqualTo("{\"isTicket\": false}");
        server.verify();
    }

    @Test
    void retriesServerErrorsAndRateLimits() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(once(), requestTo(URL)).andRespond(withTooManyRequests());
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));

        assertThat(client.chat(MESSAGES)).contains("isTicket");
        server.verify();
    }

    @Test
    void givesUpAfterMaxRetries() {
        server.expect(times(3), requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.chat(MESSAGES)).isInstanceOf(HuggingFaceException.class)
                .hasMessageStartingWith("Hugging Face returned 502");
        server.verify();
    }

    @Test
    void doesNotRetryClientErrorsAndReportsTheirMessage() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\": \"Purchase pre-paid credits to continue\"}"));

        assertThatThrownBy(() -> client.chat(MESSAGES))
                .hasMessage("Hugging Face returned 402: Purchase pre-paid credits to continue");
        server.verify();
    }

    @Test
    void reportsNestedErrorMessages() {
        server.expect(once(), requestTo(URL)).andRespond(withBadRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\": {\"message\": \"not a chat model\", \"type\": \"invalid_request_error\"}}"));

        assertThatThrownBy(() -> client.chat(MESSAGES)).hasMessage("Hugging Face returned 400: not a chat model");
    }

    @Test
    void rejectsResponsesWithoutContent() {
        server.expect(once(), requestTo(URL)).andRespond(withSuccess("{\"choices\": []}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.chat(MESSAGES)).hasMessageContaining("no message content");
    }
}
