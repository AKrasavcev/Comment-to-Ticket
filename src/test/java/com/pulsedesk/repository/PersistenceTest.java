package com.pulsedesk.repository;

import com.pulsedesk.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PersistenceTest {

    @Autowired TestEntityManager em;
    @Autowired CommentRepository comments;
    @Autowired TicketRepository tickets;

    @Test
    void newCommentIsPendingWithDefaultSource() {
        Comment saved = comments.save(new Comment("Love the new dashboard!", null));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(AnalysisStatus.PENDING);
        assertThat(saved.getSource()).isEqualTo(CommentSource.OTHER);
        assertThat(saved.getTicket()).isNull();
    }

    @Test
    void analyzedCommentPersistsItsTicketBothWays() {
        Comment comment = comments.save(new Comment("I was charged twice", CommentSource.EMAIL));
        comment.markAnalyzed(new Ticket("Double charge", TicketCategory.BILLING, TicketPriority.HIGH,
                "User was charged twice this month."), "test");
        em.flush();
        em.clear();

        Comment reloaded = comments.findById(comment.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(AnalysisStatus.ANALYZED);
        Ticket ticket = tickets.findById(reloaded.getTicket().getId()).orElseThrow();
        assertThat(ticket.getCategory()).isEqualTo(TicketCategory.BILLING);
        assertThat(ticket.getComment().getId()).isEqualTo(comment.getId());
    }

    @Test
    void failedAnalysisKeepsTruncatedError() {
        Comment comment = comments.save(new Comment("text", CommentSource.CHAT));
        comment.markFailed("x".repeat(600));

        assertThat(comment.getStatus()).isEqualTo(AnalysisStatus.FAILED);
        assertThat(comment.getAnalysisError()).hasSize(500);
    }

    @Test
    void ticketSearchFiltersAndTreatsNullAsAny() {
        saveTicket(TicketCategory.BUG, TicketPriority.HIGH);
        saveTicket(TicketCategory.BUG, TicketPriority.LOW);
        saveTicket(TicketCategory.FEATURE, TicketPriority.LOW);

        assertThat(tickets.search(null, null)).hasSize(3);
        assertThat(tickets.search(TicketCategory.BUG, null)).hasSize(2);
        assertThat(tickets.search(null, TicketPriority.LOW)).hasSize(2);
        assertThat(tickets.search(TicketCategory.BUG, TicketPriority.HIGH)).hasSize(1);
    }

    private void saveTicket(TicketCategory category, TicketPriority priority) {
        Comment comment = comments.save(new Comment("c", CommentSource.OTHER));
        comment.markAnalyzed(new Ticket("t", category, priority, "s"), "test");
        em.flush();
    }
}
