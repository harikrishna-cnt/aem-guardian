package com.adobe.aem.guardian.api;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record ValidationReport(
        ScanMetadata metadata,
        List<Issue> issues,
        Map<Severity, Long> issueCountsBySeverity,
        String summary,
        boolean success,
        List<String> errors,
        List<String> warnings
) {
    public static ValidationReport fromScanResult(ScanResult result, String summary) {
        Map<Severity, Long> counts = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            counts.put(severity, 0L);
        }
        for (Issue issue : result.issues()) {
            counts.merge(issue.severity(), 1L, Long::sum);
        }
        return new ValidationReport(
                result.metadata(),
                result.issues(),
                counts,
                summary,
                result.success(),
                result.errors(),
                result.warnings()
        );
    }
}
