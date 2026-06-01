package com.adobe.aem.guardian.agent.content;

import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.ValidatorAgent;
import com.adobe.aem.guardian.rules.RuleRegistry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class ContentConfigAgent implements ValidatorAgent {

    private final RuleRegistry ruleRegistry;

    public ContentConfigAgent(RuleRegistry ruleRegistry) {
        this.ruleRegistry = ruleRegistry;
    }

    @Override
    public String agentId() {
        return "content-config";
    }

    @Override
    public Set<ProjectType> supportedTypes() {
        return EnumSet.of(ProjectType.SITES, ProjectType.MIXED);
    }

    @Override
    public ScanResult validate(ScanContext context) {
        List<GovernanceRule> rules = ruleRegistry.filter(
                context.projectType(), context.jdkVersion(), "content-config-governance", null);
        List<Issue> issues = new ArrayList<>();
        issues.addAll(checkHardcodedContent(context, rules));
        issues.addAll(checkAuthorManagedPaths(context, rules));
        return new ScanResult(true, context.toMetadata(), issues, List.of(), List.of());
    }

    private List<Issue> checkHardcodedContent(ScanContext context, List<GovernanceRule> rules) {
        GovernanceRule rule = rules.stream().filter(r -> "hardcoded-content".equals(r.checker())).findFirst().orElse(null);
        if (rule == null) {
            return List.of();
        }
        List<Issue> issues = new ArrayList<>();
        for (Path file : context.fileIndex().contentXmlFiles()) {
            String path = file.toString();
            if (!path.contains("/apps/") && !path.contains("/conf/")) {
                continue;
            }
            try {
                String content = Files.readString(file);
                if (content.contains("jcr:title=") && content.contains("Home Page")) {
                    issues.add(Issue.fromRule(rule, file.toString(), null));
                }
            } catch (IOException ignored) {
                // skip
            }
        }
        return issues;
    }

    private List<Issue> checkAuthorManagedPaths(ScanContext context, List<GovernanceRule> rules) {
        GovernanceRule rule = rules.stream().filter(r -> "author-managed-path".equals(r.checker())).findFirst().orElse(null);
        if (rule == null) {
            return List.of();
        }
        List<Issue> issues = new ArrayList<>();
        for (Path filterFile : context.fileIndex().filterXmlFiles()) {
            try {
                String content = Files.readString(filterFile);
                if (content.contains("/content/") && !content.contains("/content/cq:tags")
                        && !content.contains("/content/dam") && !content.contains("/content/experience-fragments")) {
                    if (content.contains("/content/") && content.matches("(?s).*<root\\s+path=\"/content/[^\"]+\".*")) {
                        issues.add(Issue.fromRule(rule, filterFile.toString(), null));
                    }
                }
            } catch (IOException ignored) {
                // skip
            }
        }
        return issues;
    }
}
