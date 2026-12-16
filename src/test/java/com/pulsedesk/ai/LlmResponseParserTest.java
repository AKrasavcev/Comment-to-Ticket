package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmResponseParserTest {

    private final LlmResponseParser parser = new LlmResponseParser();

    private AnalysisResult parse(String reply) {
        return parser.parse(reply, "The app crashes on start. Please fix.", "model");
    }

    @Test
    void parsesCleanTicketJson() {
        AnalysisResult r = parse("""
                {"isTicket": true, "title": "App crashes on start", "category": "bug",
                 "priority": "high", "summary": "The app crashes on launch."}""");

        assertThat(r).isEqualTo(new AnalysisResult(true, "App crashes on start", TicketCategory.BUG,
                TicketPriority.HIGH, "The app crashes on launch.", "model"));
    }

    @Test
    void parsesNoTicket() {
        assertThat(parse("{\"isTicket\": false, \"title\": null}")).isEqualTo(AnalysisResult.noTicket("model"));
    }

    @Test
    void toleratesCodeFencesAndChatter() {
        AnalysisResult r = parse("""
                Sure! Here is the JSON:
                ```json
                {"isTicket": "yes", "title": "Crash", "category": "BUG", "priority": "Medium", "summary": "x"}
                ```
                Hope this helps.""");

        assertThat(r.ticket()).isTrue();
        assertThat(r.category()).isEqualTo(TicketCategory.BUG);
        assertThat(r.priority()).isEqualTo(TicketPriority.MEDIUM);
    }

    @Test
    void acceptsSnakeCaseDecision() {
        assertThat(parse("{\"is_ticket\": false}").ticket()).isFalse();
    }

    @Test
    void fillsMissingFieldsFromTheComment() {
        AnalysisResult r = parse("{\"isTicket\": true}");

        assertThat(r.title()).isEqualTo("The app crashes on start.");
        assertThat(r.summary()).isEqualTo("The app crashes on start. Please fix.");
        assertThat(r.category()).isEqualTo(TicketCategory.OTHER);
        assertThat(r.priority()).isEqualTo(TicketPriority.MEDIUM);
    }

    @Test
    void boundsLongFields() {
        AnalysisResult r = parse("{\"isTicket\": true, \"title\": \"" + "t".repeat(200)
                + "\", \"summary\": \"" + "s".repeat(1000) + "\"}");

        assertThat(r.title()).hasSize(Texts.MAX_TITLE_LENGTH).endsWith("…");
        assertThat(r.summary()).hasSize(Texts.MAX_SUMMARY_LENGTH);
    }

    @ParameterizedTest
    @CsvSource({"bug,BUG", "Bug report,BUG", "feature request,FEATURE", "payment,BILLING",
            "login,ACCOUNT", "question,OTHER", "'',OTHER"})
    void mapsCategorySynonyms(String value, TicketCategory expected) {
        assertThat(LlmResponseParser.category(value)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"high,HIGH", "URGENT,HIGH", "critical,HIGH", "low,LOW", "minor,LOW", "medium,MEDIUM", "'',MEDIUM"})
    void mapsPrioritySynonyms(String value, TicketPriority expected) {
        assertThat(LlmResponseParser.priority(value)).isEqualTo(expected);
    }

    @Test
    void rejectsRepliesWithoutUsableJson() {
        assertThatThrownBy(() -> parse("I think this is a bug.")).isInstanceOf(HuggingFaceException.class)
                .hasMessageContaining("no JSON");
        assertThatThrownBy(() -> parse("{not json}")).isInstanceOf(HuggingFaceException.class);
        assertThatThrownBy(() -> parse("{\"title\": \"x\"}")).isInstanceOf(HuggingFaceException.class)
                .hasMessageContaining("isTicket");
    }
}
