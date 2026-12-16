package com.pulsedesk.ratelimit;

import com.pulsedesk.ai.AnalysisResult;
import com.pulsedesk.ai.TicketAnalyzer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "rate-limit.comments-per-minute=2")
@AutoConfigureMockMvc
class RateLimitApiTest {

    @Autowired MockMvc mvc;
    @MockitoBean TicketAnalyzer analyzer;

    @Test
    void limitsCommentSubmissionsPerIpButNotReads() throws Exception {
        when(analyzer.analyze(anyString())).thenReturn(AnalysisResult.noTicket("test"));

        postFrom("10.0.0.1").andExpect(status().isCreated());
        postFrom("10.0.0.1").andExpect(status().isCreated());
        postFrom("10.0.0.1")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.detail", containsString("Too many comments")));

        postFrom("10.0.0.2").andExpect(status().isCreated());
        mvc.perform(get("/comments").with(r -> { r.setRemoteAddr("10.0.0.1"); return r; }))
                .andExpect(status().isOk());
    }

    private ResultActions postFrom(String ip) throws Exception {
        return mvc.perform(post("/comments")
                .with(r -> { r.setRemoteAddr(ip); return r; })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"hello\"}"));
    }
}
