package com.pulsedesk.ai;

import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordTicketAnalyzerTest {

    private final KeywordTicketAnalyzer analyzer = new KeywordTicketAnalyzer();

    @Test
    void complimentIsNotATicket() {
        assertThat(analyzer.analyze("Love the new dashboard, great job!").ticket()).isFalse();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I was charged twice this month          | BILLING | HIGH",
            "Please send me last month's invoice      | BILLING | MEDIUM",
            "I can't log in since the update          | ACCOUNT | HIGH",
            "How do I change my email address?        | ACCOUNT | MEDIUM",
            "Would be great to have dark mode         | FEATURE | LOW",
            "The export button shows an error         | BUG     | MEDIUM",
            "App crashes when I open settings         | BUG     | HIGH",
    })
    void classifiesCategoryAndPriority(String text, TicketCategory category, TicketPriority priority) {
        AnalysisResult result = analyzer.analyze(text);

        assertThat(result.ticket()).isTrue();
        assertThat(result.category()).isEqualTo(category);
        assertThat(result.priority()).isEqualTo(priority);
    }

    @Test
    void titleIsCategoryPlusFirstSentenceAndBothFieldsAreBounded() {
        String text = "The app crashes on start. " + "It happens every time. ".repeat(30);

        AnalysisResult result = analyzer.analyze(text);

        assertThat(result.title()).isEqualTo("Bug: The app crashes on start.");
        assertThat(result.summary()).hasSizeLessThanOrEqualTo(KeywordTicketAnalyzer.MAX_SUMMARY_LENGTH);
        assertThat(analyzer.analyze("crash " + "x".repeat(200)).title())
                .hasSize(KeywordTicketAnalyzer.MAX_TITLE_LENGTH);
    }
}
