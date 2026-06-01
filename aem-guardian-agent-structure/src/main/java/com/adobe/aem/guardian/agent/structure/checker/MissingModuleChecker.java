package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class MissingModuleChecker implements Checker {

    @Override
    public String checkerKey() {
        return "missing-module";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        JsonNode config = rule.checkerConfig();
        if (config == null || !config.has("moduleName")) {
            return List.of();
        }
        String moduleName = config.get("moduleName").asText();
        if (context.fileIndex().hasModule(moduleName)) {
            return List.of();
        }
        return List.of(Issue.fromRule(rule, context.repoRoot().toString(), null));
    }
}
