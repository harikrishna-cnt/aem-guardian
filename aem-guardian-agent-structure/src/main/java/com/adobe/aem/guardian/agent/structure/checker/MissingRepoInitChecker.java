package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.util.List;

public class MissingRepoInitChecker implements Checker {

    @Override
    public String checkerKey() {
        return "missing-repo-init";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        if (!context.fileIndex().repoInitFiles().isEmpty()) {
            return List.of();
        }
        if (context.fileIndex().hasModule("ui.config")) {
            return List.of(Issue.fromRule(rule, "ui.config", null));
        }
        return List.of();
    }
}
