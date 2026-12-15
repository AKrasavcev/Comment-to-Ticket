package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;

/** What an analyzer decided about one comment. Ticket fields are null when {@code ticket} is false. */
public record AnalysisResult(boolean ticket, String title, TicketCategory category,
                             TicketPriority priority, String summary) {

    public static AnalysisResult noTicket() {
        return new AnalysisResult(false, null, null, null, null);
    }
}
