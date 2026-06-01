package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.util.List;

public class MissingFilterXmlChecker implements Checker {

    @Override
    public String checkerKey() {
        return "missing-filter-xml";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        if (!context.fileIndex().filterXmlFiles().isEmpty()) {
            return List.of();
        }
        if (context.fileIndex().hasModule("ui.apps")) {
            return List.of(Issue.fromRule(rule, "ui.apps", null));
        }
        return List.of();
    }
}
