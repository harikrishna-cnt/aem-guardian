package com.adobe.aem.guardian.agent.frontend;

import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.ValidatorAgent;
import com.adobe.aem.guardian.rules.RuleRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class UIFrontendAgent implements ValidatorAgent {

    private final RuleRegistry ruleRegistry;
    private final ObjectMapper mapper = new ObjectMapper();

    public UIFrontendAgent(RuleRegistry ruleRegistry) {
        this.ruleRegistry = ruleRegistry;
    }

    @Override
    public String agentId() {
        return "ui-frontend";
    }

    @Override
    public Set<ProjectType> supportedTypes() {
        return EnumSet.of(ProjectType.SITES, ProjectType.EDS, ProjectType.MIXED);
    }

    @Override
    public ScanResult validate(ScanContext context) {
        List<GovernanceRule> rules = ruleRegistry.filter(context.projectType(), context.jdkVersion(), "ui-frontend", null);
        List<Issue> issues = new ArrayList<>();
        issues.addAll(checkJquery(context, rules));
        issues.addAll(checkCssImportant(context, rules));
        issues.addAll(checkPackageJson(context, rules));
        return new ScanResult(true, context.toMetadata(), issues, List.of(), List.of());
    }

    private List<Issue> checkJquery(ScanContext context, List<GovernanceRule> rules) {
        GovernanceRule rule = findRule(rules, "jquery-usage");
        if (rule == null) {
            return List.of();
        }
        List<Issue> issues = new ArrayList<>();
        for (Path file : context.fileIndex().frontendFiles()) {
            if (!file.toString().endsWith(".js") && !file.toString().endsWith(".ts")) {
                continue;
            }
            try {
                String content = Files.readString(file);
                if (content.contains("$(") || content.contains("jQuery")) {
                    issues.add(Issue.fromRule(rule, file.toString(), null));
                }
            } catch (IOException ignored) {
                // skip
            }
        }
        return issues;
    }

    private List<Issue> checkCssImportant(ScanContext context, List<GovernanceRule> rules) {
        GovernanceRule rule = findRule(rules, "css-important-abuse");
        if (rule == null) {
            return List.of();
        }
        int threshold = 5;
        List<Issue> issues = new ArrayList<>();
        for (Path file : context.fileIndex().frontendFiles()) {
            if (!file.toString().endsWith(".css") && !file.toString().endsWith(".scss")) {
                continue;
            }
            try {
                String content = Files.readString(file);
                long count = content.lines().filter(line -> line.contains("!important")).count();
                if (count >= threshold) {
                    issues.add(Issue.fromRule(rule, file.toString(), null));
                }
            } catch (IOException ignored) {
                // skip
            }
        }
        return issues;
    }

    private List<Issue> checkPackageJson(ScanContext context, List<GovernanceRule> rules) {
        GovernanceRule rule = findRule(rules, "vulnerable-npm-deps");
        if (rule == null) {
            return List.of();
        }
        List<Issue> issues = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(context.repoRoot())) {
            paths.filter(p -> p.getFileName().toString().equals("package.json"))
                    .filter(p -> p.toString().contains("ui.frontend") || p.toString().contains("frontend"))
                    .forEach(p -> {
                        try {
                            JsonNode root = mapper.readTree(p.toFile());
                            JsonNode deps = root.get("dependencies");
                            if (deps != null && deps.has("jquery") && deps.has("react")) {
                                issues.add(Issue.fromRule(rule, p.toString(), null));
                            }
                        } catch (IOException ignored) {
                            // skip
                        }
                    });
        } catch (IOException ignored) {
            // skip
        }
        return issues;
    }

    private GovernanceRule findRule(List<GovernanceRule> rules, String checker) {
        return rules.stream().filter(r -> checker.equals(r.checker())).findFirst().orElse(null);
    }
}
