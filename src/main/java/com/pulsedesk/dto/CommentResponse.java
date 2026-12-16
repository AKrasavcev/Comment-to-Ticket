package com.pulsedesk.dto;

import com.pulsedesk.model.AnalysisStatus;
import com.pulsedesk.model.Comment;
import com.pulsedesk.model.CommentSource;

import java.time.Instant;

/** A comment with its triage outcome; {@code ticket} is null when no ticket was created. */
public record CommentResponse(Long id, String text, CommentSource source, Instant createdAt,
                              AnalysisStatus status, String analyzedBy, String analysisError, boolean ticketCreated,
                              TicketResponse ticket) {

    public static CommentResponse from(Comment c) {
        TicketResponse ticket = c.getTicket() == null ? null : TicketResponse.from(c.getTicket());
        return new CommentResponse(c.getId(), c.getText(), c.getSource(), c.getCreatedAt(),
                c.getStatus(), c.getAnalyzedBy(), c.getAnalysisError(), ticket != null, ticket);
    }
}
