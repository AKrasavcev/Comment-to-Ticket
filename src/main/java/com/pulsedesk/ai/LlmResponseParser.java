package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Locale;

/**
 * Turns the model's reply into an {@link AnalysisResult}. Models don't always follow the format,
 * so this tolerates code fences and text around the JSON, odd casing, synonyms and missing fields.
 * Only a reply with no readable JSON or no ticket decision is rejected.
 */
public class LlmResponseParser {

    private final JsonMapper json = JsonMapper.builder().build();

    public AnalysisResult parse(String reply, String commentText, String analyzedBy) {
        JsonNode node = readJsonObject(reply);
        Boolean isTicket = bool(node.has("isTicket") ? node.get("isTicket") : node.path("is_ticket"));
        if (isTicket == null) {
            throw new HuggingFaceException("Model reply has no isTicket decision: " + Texts.truncate(reply, 200));
        }
        if (!isTicket) {
            return AnalysisResult.noTicket(analyzedBy);
        }
        String title = text(node, "title");
        String summary = text(node, "summary");
        return new AnalysisResult(true,
                Texts.truncate(title.isEmpty() ? Texts.firstSentence(commentText) : title, Texts.MAX_TITLE_LENGTH),
                category(text(node, "category")),
                priority(text(node, "priority")),
                Texts.truncate(summary.isEmpty() ? commentText : summary, Texts.MAX_SUMMARY_LENGTH),
                analyzedBy);
    }

    private JsonNode readJsonObject(String reply) {
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end < start) {
            throw new HuggingFaceException("Model reply contains no JSON: " + Texts.truncate(reply, 200));
        }
        try {
            return json.readTree(reply.substring(start, end + 1));
        } catch (JacksonException e) {
            throw new HuggingFaceException("Model reply is not valid JSON: " + Texts.truncate(reply, 200), e);
        }
    }

    private static Boolean bool(JsonNode n) {
        if (n.isBoolean()) {
            return n.asBoolean();
        }
        return switch (n.asString("").strip().toLowerCase(Locale.ROOT)) {
            case "true", "yes" -> true;
            case "false", "no" -> false;
            default -> null;
        };
    }

    private static String text(JsonNode node, String field) {
        JsonNode n = node.path(field);
        return n.isString() ? n.asString().strip() : "";
    }

    static TicketCategory category(String value) {
        String v = value.toLowerCase(Locale.ROOT);
        if (v.contains("bug") || v.contains("error") || v.contains("defect")) return TicketCategory.BUG;
        if (v.contains("feature") || v.contains("enhancement") || v.contains("request")) return TicketCategory.FEATURE;
        if (v.contains("billing") || v.contains("payment") || v.contains("refund")) return TicketCategory.BILLING;
        if (v.contains("account") || v.contains("login") || v.contains("auth")) return TicketCategory.ACCOUNT;
        return TicketCategory.OTHER;
    }

    static TicketPriority priority(String value) {
        String v = value.toLowerCase(Locale.ROOT);
        if (v.contains("high") || v.contains("urgent") || v.contains("critical")) return TicketPriority.HIGH;
        if (v.contains("low") || v.contains("minor")) return TicketPriority.LOW;
        return TicketPriority.MEDIUM;
    }
}
