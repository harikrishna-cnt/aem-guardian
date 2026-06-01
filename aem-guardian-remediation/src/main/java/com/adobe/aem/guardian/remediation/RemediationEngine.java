package com.adobe.aem.guardian.remediation;

import com.adobe.aem.guardian.api.FixLevel;
import com.adobe.aem.guardian.api.Issue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class RemediationEngine {

    private final Map<String, FixStrategy> strategies;

    public RemediationEngine(List<FixStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(FixStrategy::ruleId, Function.identity()));
    }

    public List<RemediationResult> applyFixes(List<Issue> selectedIssues, Path repoRoot, boolean dryRun) {
        List<RemediationResult> results = new ArrayList<>();
        for (Issue issue : selectedIssues) {
            if (!issue.selected() && !issue.autoFix()) {
                results.add(new RemediationResult(issue, false, null, "Issue not selected for fix"));
                continue;
            }
            if (issue.fixLevel() == FixLevel.SUGGEST) {
                results.add(new RemediationResult(issue, false, null, "Suggest-only fix"));
                continue;
            }
            FixStrategy strategy = strategies.get(issue.ruleId());
            if (strategy == null) {
                results.add(new RemediationResult(issue, false, null, "No fix strategy for " + issue.ruleId()));
                continue;
            }
            if (dryRun) {
                results.add(new RemediationResult(issue, false, strategy.previewDiff(repoRoot, issue), "Dry run preview"));
            } else if (issue.fixLevel() == FixLevel.REQUIRES_APPROVAL) {
                results.add(new RemediationResult(issue, false, strategy.previewDiff(repoRoot, issue),
                        "Requires approval before apply"));
            } else {
                results.add(strategy.apply(repoRoot, issue));
            }
        }
        return results;
    }
}
