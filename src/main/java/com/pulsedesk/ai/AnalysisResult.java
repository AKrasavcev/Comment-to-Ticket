package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;

/**
 * What an analyzer decided about one comment. Ticket fields are null when {@code ticket} is false.
 *
 * @param analyzedBy which analyzer produced this, e.g. the model id or "keyword"
 */
public record AnalysisResult(boolean ticket, String title, TicketCategory category,
                             TicketPriority priority, String summary, String analyzedBy) {

    public static AnalysisResult noTicket(String analyzedBy) {
        return new AnalysisResult(false, null, null, null, null, analyzedBy);
    }

    public AnalysisResult withAnalyzedBy(String analyzedBy) {
        return new AnalysisResult(ticket, title, category, priority, summary, analyzedBy);
    }
}
