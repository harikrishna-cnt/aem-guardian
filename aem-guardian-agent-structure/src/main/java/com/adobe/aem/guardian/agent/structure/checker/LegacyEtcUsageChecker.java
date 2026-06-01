package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class LegacyEtcUsageChecker implements Checker {

    @Override
    public String checkerKey() {
        return "legacy-etc-usage";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        List<Issue> issues = new ArrayList<>();
        for (var filterFile : context.fileIndex().filterXmlFiles()) {
            if (containsEtcReference(filterFile)) {
                issues.add(Issue.fromRule(rule, filterFile.toString(), null));
            }
        }
        for (var contentFile : context.fileIndex().contentXmlFiles()) {
            if (contentFile.toString().contains("/etc/")) {
                issues.add(Issue.fromRule(rule, contentFile.toString(), null));
            }
        }
        return issues;
    }

    private boolean containsEtcReference(java.nio.file.Path file) {
        try {
            return Files.readString(file).contains("/etc/");
        } catch (IOException e) {
            return false;
        }
    }
}
