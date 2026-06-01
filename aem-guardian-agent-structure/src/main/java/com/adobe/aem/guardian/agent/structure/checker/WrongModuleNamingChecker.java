package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.util.ArrayList;
import java.util.List;

public class WrongModuleNamingChecker implements Checker {

    @Override
    public String checkerKey() {
        return "wrong-module-naming";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        List<Issue> issues = new ArrayList<>();
        for (String module : context.fileIndex().detectedModuleNames()) {
            if (module.contains("_") && !module.equals(".")) {
                issues.add(Issue.fromRule(rule, module, null));
            }
        }
        return issues;
    }
}
