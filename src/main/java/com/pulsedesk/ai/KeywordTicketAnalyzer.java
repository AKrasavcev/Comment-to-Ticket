package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rule-based analyzer that needs no network. Used when no Hugging Face token is configured,
 * and as the fallback when the AI API fails.
 */
public class KeywordTicketAnalyzer implements TicketAnalyzer {

    static final String NAME = "keyword";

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
            return AnalysisResult.noTicket(NAME);
        }
        TicketPriority priority = category == TicketCategory.FEATURE ? TicketPriority.LOW
                : URGENT.stream().anyMatch(text::contains) ? TicketPriority.HIGH
                : TicketPriority.MEDIUM;
        return new AnalysisResult(true, title(category, commentText), category, priority,
                Texts.truncate(commentText, Texts.MAX_SUMMARY_LENGTH), NAME);
    }

    private static String title(TicketCategory category, String text) {
        String label = category.name().charAt(0) + category.name().substring(1).toLowerCase(Locale.ROOT);
        return Texts.truncate(label + ": " + Texts.firstSentence(text), Texts.MAX_TITLE_LENGTH);
    }
}
