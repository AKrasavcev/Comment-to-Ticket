package com.pulsedesk.controller;

import com.pulsedesk.ai.AnalysisResult;
import com.pulsedesk.ai.TicketAnalyzer;
import com.pulsedesk.model.AnalysisStatus;
import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import com.pulsedesk.repository.CommentRepository;
import com.pulsedesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "rate-limit.comments-per-minute=0") // limits have their own test
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired CommentRepository comments;
    @Autowired TicketRepository tickets;
    @MockitoBean TicketAnalyzer analyzer;

    @BeforeEach
    void cleanDatabase() {
        comments.deleteAllInBatch(); // comments hold the foreign key, so they go first
        tickets.deleteAllInBatch();
    }

    @Test
    void issueCommentCreatesTicket() throws Exception {
        givenAnalysis(new AnalysisResult(true, "Double charge", TicketCategory.BILLING,
                TicketPriority.HIGH, "Charged twice.", "test-model"));

        postComment("{\"text\":\"I was charged twice\",\"source\":\"EMAIL\"}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/comments/" + onlyCommentId())))
                .andExpect(jsonPath("$.status").value("ANALYZED"))
                .andExpect(jsonPath("$.source").value("EMAIL"))
                .andExpect(jsonPath("$.ticketCreated").value(true))
                .andExpect(jsonPath("$.analyzedBy").value("test-model"))
                .andExpect(jsonPath("$.ticket.category").value("BILLING"))
                .andExpect(jsonPath("$.ticket.commentId").value(onlyCommentId()));

        Long ticketId = tickets.findAll().getFirst().getId();
        mvc.perform(get("/tickets/{id}", ticketId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Double charge"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void complimentCreatesNoTicket() throws Exception {
        givenAnalysis(AnalysisResult.noTicket("test"));

        postComment("{\"text\":\"Love it!\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ANALYZED"))
                .andExpect(jsonPath("$.source").value("OTHER"))
                .andExpect(jsonPath("$.ticketCreated").value(false))
                .andExpect(jsonPath("$.ticket").value(nullValue()));

        mvc.perform(get("/tickets")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void analyzerFailureStillStoresComment() throws Exception {
        when(analyzer.analyze(anyString())).thenThrow(new IllegalStateException("HF timeout"));

        postComment("{\"text\":\"Something broke\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(AnalysisStatus.FAILED.name()))
                .andExpect(jsonPath("$.analysisError").value("HF timeout"));

        mvc.perform(get("/comments")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void listsCommentsNewestFirst() throws Exception {
        givenAnalysis(AnalysisResult.noTicket("test"));
        postComment("{\"text\":\"first\"}");
        postComment("{\"text\":\"second\"}");

        mvc.perform(get("/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("second", "first")));
    }

    @Test
    void filtersTickets() throws Exception {
        givenAnalysis(new AnalysisResult(true, "t", TicketCategory.BUG, TicketPriority.HIGH, "s", "test"));
        postComment("{\"text\":\"a\"}");
        givenAnalysis(new AnalysisResult(true, "t", TicketCategory.FEATURE, TicketPriority.LOW, "s", "test"));
        postComment("{\"text\":\"b\"}");

        mvc.perform(get("/tickets").param("category", "BUG"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].category").value("BUG"));
        mvc.perform(get("/tickets").param("priority", "LOW"))
                .andExpect(jsonPath("$[0].category").value("FEATURE"));
        mvc.perform(get("/tickets").param("category", "nonsense"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidComments() throws Exception {
        postComment("{\"text\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").value("must not be blank"));
        postComment("{\"text\":\"" + "x".repeat(2001) + "\"}").andExpect(status().isBadRequest());
        postComment("{\"text\":\"ok\",\"source\":\"PIGEON\"}").andExpect(status().isBadRequest());
        postComment("not json").andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdsReturn404ProblemJson() throws Exception {
        mvc.perform(get("/tickets/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Ticket 999 not found"));
        mvc.perform(get("/comments/999")).andExpect(status().isNotFound());
    }

    @Test
    void rootServesTheUi() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    private void givenAnalysis(AnalysisResult result) {
        when(analyzer.analyze(anyString())).thenReturn(result);
    }

    private ResultActions postComment(String json) throws Exception {
        return mvc.perform(post("/comments").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Long onlyCommentId() {
        return comments.findAll().getFirst().getId();
    }
}
