package com.adobe.aem.guardian.rules;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RuleExecutor {

    private final Map<String, Checker> checkers = new HashMap<>();

    public void registerChecker(Checker checker) {
        checkers.put(checker.checkerKey(), checker);
    }

    public void registerCheckers(List<Checker> checkerList) {
        for (Checker checker : checkerList) {
            registerChecker(checker);
        }
    }

    public List<Issue> execute(ScanContext context, List<GovernanceRule> rules) {
        List<Issue> issues = new ArrayList<>();
        for (GovernanceRule rule : rules) {
            Checker checker = checkers.get(rule.checker());
            if (checker == null) {
                continue;
            }
            issues.addAll(checker.check(context, rule));
        }
        return issues;
    }
}
