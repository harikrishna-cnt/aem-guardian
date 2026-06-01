package com.adobe.aem.guardian.agent.java;

import com.adobe.aem.guardian.agent.java.visitor.DeprecatedApiVisitor;
import com.adobe.aem.guardian.agent.java.visitor.JavaFinding;
import com.adobe.aem.guardian.agent.java.visitor.LegacyDsVisitor;
import com.adobe.aem.guardian.agent.java.visitor.PerformanceVisitor;
import com.adobe.aem.guardian.agent.java.visitor.ResourceResolverLeakVisitor;
import com.adobe.aem.guardian.agent.java.visitor.SlingModelVisitor;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.ValidatorAgent;
import com.adobe.aem.guardian.rules.RuleRegistry;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class JavaStandardsAgent implements ValidatorAgent {

    private final RuleRegistry ruleRegistry;
    private final JavaParser javaParser = new JavaParser();

    private static final Map<String, String> FINDING_TO_CHECKER = Map.ofEntries(
            Map.entry("WCMMode", "deprecated-wcmmode"),
            Map.entry("com.day.cq.wcm.api.WCMMode", "deprecated-wcmmode"),
            Map.entry("adaptTo(Node.class)", "node-adaptation"),
            Map.entry("getAdministrativeResourceResolver", "admin-resolver"),
            Map.entry("legacy-ds-annotation", "legacy-ds-annotation"),
            Map.entry("legacy-reference-injection", "legacy-reference-injection"),
            Map.entry("session-save-in-loop", "session-save-in-loop"),
            Map.entry("empty-catch-block", "empty-catch-block"),
            Map.entry("resolver-leak", "resolver-leak"),
            Map.entry("missing-default-injection-strategy", "missing-default-injection-strategy"),
            Map.entry("request-adaptable-overuse", "request-adaptable-overuse")
    );

    public JavaStandardsAgent(RuleRegistry ruleRegistry) {
        this.ruleRegistry = ruleRegistry;
    }

    @Override
    public String agentId() {
        return "java-standards";
    }

    @Override
    public Set<ProjectType> supportedTypes() {
        return EnumSet.allOf(ProjectType.class);
    }

    @Override
    public ScanResult validate(ScanContext context) {
        List<GovernanceRule> rules = ruleRegistry.filter(context.projectType(), context.jdkVersion(), null, null)
                .stream()
                .filter(r -> List.of("java", "sling", "sling-models", "security", "performance", "osgi-r7")
                        .contains(r.category()))
                .toList();

        Map<String, GovernanceRule> rulesByChecker = new HashMap<>();
        for (GovernanceRule rule : rules) {
            rulesByChecker.put(rule.checker(), rule);
        }

        List<Issue> issues = new ArrayList<>();
        for (Path javaFile : context.fileIndex().javaFiles()) {
            issues.addAll(analyzeFile(javaFile, rulesByChecker));
        }

        issues.addAll(checkSecretsInConfig(context, rulesByChecker));

        return new ScanResult(true, context.toMetadata(), issues, List.of(), List.of());
    }

    private List<Issue> analyzeFile(Path javaFile, Map<String, GovernanceRule> rulesByChecker) {
        List<Issue> issues = new ArrayList<>();
        try {
            ParseResult<CompilationUnit> result = javaParser.parse(javaFile);
            if (result.getResult().isEmpty()) {
                return issues;
            }
            CompilationUnit cu = result.getResult().get();
            List<JavaFinding> findings = new ArrayList<>();
            cu.accept(new DeprecatedApiVisitor(), findings);
            cu.accept(new LegacyDsVisitor(), findings);
            cu.accept(new PerformanceVisitor(), findings);
            cu.accept(new SlingModelVisitor(), findings);
            cu.accept(new ResourceResolverLeakVisitor(), findings);

            for (JavaFinding finding : findings) {
                String checkerKey = FINDING_TO_CHECKER.get(finding.pattern());
                if (checkerKey == null) {
                    continue;
                }
                GovernanceRule rule = rulesByChecker.get(checkerKey);
                if (rule != null) {
                    issues.add(Issue.fromRule(rule, javaFile.toString(), finding.line()));
                }
            }
        } catch (IOException ignored) {
            // skip unreadable files
        }
        return issues;
    }

    private List<Issue> checkSecretsInConfig(ScanContext context, Map<String, GovernanceRule> rulesByChecker) {
        GovernanceRule rule = rulesByChecker.get("secrets-in-config");
        if (rule == null) {
            return List.of();
        }
        List<Issue> issues = new ArrayList<>();
        List<String> secretPatterns = List.of("api.key", "password", "secret", "token", "credential");
        for (Path configFile : context.fileIndex().osgiConfigFiles()) {
            try {
                String content = Files.readString(configFile).toLowerCase();
                for (String pattern : secretPatterns) {
                    if (content.contains("\"" + pattern + "\"") && !content.contains("$[")) {
                        issues.add(Issue.fromRule(rule, configFile.toString(), null));
                        break;
                    }
                }
            } catch (IOException ignored) {
                // skip
            }
        }
        return issues;
    }
}
