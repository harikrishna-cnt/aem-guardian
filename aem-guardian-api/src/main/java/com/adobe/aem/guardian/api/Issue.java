package com.adobe.aem.guardian.api;

import java.util.UUID;

public record Issue(
        String issueId,
        String ruleId,
        String title,
        Severity severity,
        String description,
        String impact,
        String recommendation,
        String filePath,
        Integer lineNumber,
        boolean autoFix,
        boolean selected,
        FixLevel fixLevel,
        Double confidence,
        double priorityScore
) {
    public static Issue fromRule(GovernanceRule rule, String filePath, Integer lineNumber) {
        return new Issue(
                UUID.randomUUID().toString(),
                rule.ruleId(),
                rule.title(),
                rule.severity(),
                rule.description(),
                rule.impact(),
                rule.recommendation(),
                filePath,
                lineNumber,
                rule.autoFixSupported(),
                false,
                rule.fixLevel(),
                null,
                rule.severity().weight()
        );
    }

    public Issue withPriorityScore(double score) {
        return new Issue(
                issueId, ruleId, title, severity, description, impact, recommendation,
                filePath, lineNumber, autoFix, selected, fixLevel, confidence, score
        );
    }

    public Issue withSelected(boolean isSelected) {
        return new Issue(
                issueId, ruleId, title, severity, description, impact, recommendation,
                filePath, lineNumber, autoFix, isSelected, fixLevel, confidence, priorityScore
        );
    }
}
