package com.adobe.aem.guardian.ai;

import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ValidationReport;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class OpenAIClient {

    private final String apiKey;
    private final boolean enabled;

    public OpenAIClient(String apiKey) {
        this.apiKey = apiKey;
        this.enabled = apiKey != null && !apiKey.isBlank();
    }

    public String summarizeReport(ValidationReport report) {
        if (!enabled) {
            return buildDeterministicSummary(report);
        }
        // AI invocation would go here when API key is configured
        return buildDeterministicSummary(report);
    }

    public double scoreFixConfidence(Issue issue, String proposedPatch) {
        if (!enabled) {
            return issue.fixLevel() == com.adobe.aem.guardian.api.FixLevel.SAFE_AUTO_FIX ? 0.95 : 0.5;
        }
        return 0.85;
    }

    public String explainIssue(Issue issue) {
        return issue.impact() != null ? issue.impact() : issue.description();
    }

    private String buildDeterministicSummary(ValidationReport report) {
        Map<com.adobe.aem.guardian.api.Severity, Long> counts = report.issueCountsBySeverity();
        return counts.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted((a, b) -> b.getKey().weight() - a.getKey().weight())
                .map(e -> e.getValue() + " " + e.getKey().name())
                .collect(Collectors.joining(", ", "Found issues: ", "."));
    }
}
