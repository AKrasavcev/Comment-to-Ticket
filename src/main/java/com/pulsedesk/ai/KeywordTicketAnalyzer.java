package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rule-based analyzer that needs no network. Used until the Hugging Face analyzer exists,
 * and later as its fallback when the AI API is unavailable.
 */
@Component
public class KeywordTicketAnalyzer implements TicketAnalyzer {

    static final int MAX_TITLE_LENGTH = 80;
    static final int MAX_SUMMARY_LENGTH = 300;

    // Checked in order: the first category with a matching keyword wins.
    private static final Map<TicketCategory, List<String>> KEYWORDS = new java.util.LinkedHashMap<>();
    static {
        KEYWORDS.put(TicketCategory.BILLING, List.of("charge", "refund", "invoice", "payment", "billing",
                "bill ", "subscription", "price", "paid"));
        KEYWORDS.put(TicketCategory.ACCOUNT, List.of("log in", "login", "sign in", "password", "account",
                "email address", "username", "2fa", "locked out"));
        KEYWORDS.put(TicketCategory.FEATURE, List.of("would be great", "would be nice", "please add",
                "could you add", "feature request", "wish", "suggest", "it would help"));
        KEYWORDS.put(TicketCategory.BUG, List.of("bug", "crash", "error", "broken", "doesn't work",
                "does not work", "not working", "fails", "failed", "freez", "stuck", "slow", "can't", "cannot"));
    }

    private static final List<String> URGENT = List.of("can't", "cannot", "unable", "twice", "crash",
            "data loss", "lost", "urgent", "asap", "down", "locked out", "outage", "security");

    @Override
    public AnalysisResult analyze(String commentText) {
        String text = commentText.toLowerCase(Locale.ROOT);
        TicketCategory category = KEYWORDS.entrySet().stream()
                .filter(e -> e.getValue().stream().anyMatch(text::contains))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (category == null) {
            return AnalysisResult.noTicket();
        }
        TicketPriority priority = category == TicketCategory.FEATURE ? TicketPriority.LOW
                : URGENT.stream().anyMatch(text::contains) ? TicketPriority.HIGH
                : TicketPriority.MEDIUM;
        return new AnalysisResult(true, title(category, commentText), category, priority,
                truncate(commentText.strip(), MAX_SUMMARY_LENGTH));
    }

    private static String title(TicketCategory category, String text) {
        String firstSentence = text.strip().split("(?<=[.!?])\\s+|\\R", 2)[0];
        String label = category.name().charAt(0) + category.name().substring(1).toLowerCase(Locale.ROOT);
        return truncate(label + ": " + firstSentence, MAX_TITLE_LENGTH);
    }

    static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1).strip() + "…";
    }
}
