package com.adobe.aem.guardian.api;

import java.util.ArrayList;
import java.util.List;

public record ScanResult(
        boolean success,
        ScanMetadata metadata,
        List<Issue> issues,
        List<String> errors,
        List<String> warnings
) {
    public static ScanResult failure(List<String> errors) {
        return new ScanResult(false, null, List.of(), errors, List.of());
    }

    public static ScanResult merge(List<ScanResult> results, ScanMetadata metadata) {
        List<Issue> allIssues = new ArrayList<>();
        List<String> allErrors = new ArrayList<>();
        List<String> allWarnings = new ArrayList<>();
        for (ScanResult result : results) {
            allIssues.addAll(result.issues());
            allErrors.addAll(result.errors());
            allWarnings.addAll(result.warnings());
        }
        boolean success = allErrors.isEmpty();
        return new ScanResult(success, metadata, allIssues, allErrors, allWarnings);
    }
}
