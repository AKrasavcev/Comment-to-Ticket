package com.pulsedesk.dto;

import com.pulsedesk.model.Ticket;
import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;

import java.time.Instant;

public record TicketResponse(Long id, Long commentId, String title, TicketCategory category,
                             TicketPriority priority, String summary, Instant createdAt) {

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(t.getId(), t.getComment() == null ? null : t.getComment().getId(),
                t.getTitle(), t.getCategory(), t.getPriority(), t.getSummary(), t.getCreatedAt());
    }
}
