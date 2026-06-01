package com.adobe.aem.guardian.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GovernanceRule(
        String ruleId,
        String category,
        String title,
        Severity severity,
        String description,
        String impact,
        String recommendation,
        boolean autoFixSupported,
        FixLevel fixLevel,
        String checker,
        JsonNode checkerConfig,
        List<ProjectType> appliesTo,
        String version
) {
    public boolean appliesTo(ProjectType projectType) {
        if (appliesTo == null || appliesTo.isEmpty()) {
            return true;
        }
        if (appliesTo.contains(ProjectType.ALL)) {
            return true;
        }
        if (projectType == ProjectType.MIXED) {
            return true;
        }
        return appliesTo.contains(projectType);
    }
}
