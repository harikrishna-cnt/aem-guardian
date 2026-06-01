package com.adobe.aem.guardian.rules;

import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.Severity;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class IssueScorer {

    private static final double CLOUD_IMPACT_MULTIPLIER = 1.5;

    public List<Issue> scoreAndSort(List<Issue> issues, boolean cloudDeployment) {
        return issues.stream()
                .map(issue -> scoreIssue(issue, cloudDeployment))
                .sorted(Comparator.comparingDouble(Issue::priorityScore).reversed())
                .collect(Collectors.toList());
    }

    private Issue scoreIssue(Issue issue, boolean cloudDeployment) {
        double base = issue.severity().weight();
        double multiplier = 1.0;
        if (cloudDeployment && (issue.severity() == Severity.CRITICAL || issue.severity() == Severity.HIGH)) {
            multiplier = CLOUD_IMPACT_MULTIPLIER;
        }
        if (issue.filePath() != null && issue.filePath().contains("core/")) {
            multiplier *= 1.1;
        }
        return issue.withPriorityScore(base * multiplier);
    }
}
