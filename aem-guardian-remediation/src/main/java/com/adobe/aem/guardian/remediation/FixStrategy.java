package com.adobe.aem.guardian.remediation;

import com.adobe.aem.guardian.api.Issue;

import java.nio.file.Path;

public interface FixStrategy {
    String ruleId();

    RemediationResult apply(Path repoRoot, Issue issue);

    String previewDiff(Path repoRoot, Issue issue);
}
