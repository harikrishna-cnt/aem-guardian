package com.adobe.aem.guardian.rules;

import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.JdkVersion;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.Severity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class RuleRegistry {

    private final Map<String, GovernanceRule> rulesById = new ConcurrentHashMap<>();
    private final List<GovernanceRule> allRules = new ArrayList<>();

    public void registerAll(List<GovernanceRule> rules) {
        allRules.clear();
        rulesById.clear();
        allRules.addAll(rules);
        for (GovernanceRule rule : rules) {
            rulesById.put(rule.ruleId(), rule);
        }
    }

    public Optional<GovernanceRule> findById(String ruleId) {
        return Optional.ofNullable(rulesById.get(ruleId));
    }

    public List<GovernanceRule> allRules() {
        return List.copyOf(allRules);
    }

    public List<GovernanceRule> filter(ProjectType projectType, JdkVersion jdkVersion, String category, Severity minSeverity) {
        return allRules.stream()
                .filter(rule -> category == null || rule.category().equals(category))
                .filter(rule -> minSeverity == null || rule.severity().weight() >= minSeverity.weight())
                .filter(rule -> rule.appliesTo(projectType))
                .filter(rule -> isJdkApplicable(rule, jdkVersion))
                .collect(Collectors.toList());
    }

    public List<GovernanceRule> filterByChecker(String checkerKey) {
        return allRules.stream()
                .filter(rule -> checkerKey.equals(rule.checker()))
                .collect(Collectors.toList());
    }

    private boolean isJdkApplicable(GovernanceRule rule, JdkVersion jdkVersion) {
        if (rule.ruleId().startsWith("AEM-J21-") && jdkVersion.major() < 21) {
            return false;
        }
        return true;
    }
}
