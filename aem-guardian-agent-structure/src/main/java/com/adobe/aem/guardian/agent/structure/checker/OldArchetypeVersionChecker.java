package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OldArchetypeVersionChecker implements Checker {

    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)");
    private static final Set<String> EXPECTED = Set.of("core", "ui.apps", "ui.content", "ui.config", "ui.frontend", "all");

    @Override
    public String checkerKey() {
        return "old-archetype-version";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        String archetypeVersion = context.archetypeVersion();
        if (archetypeVersion == null) {
            return List.of();
        }
        int minVersion = 41;
        JsonNode config = rule.checkerConfig();
        if (config != null && config.has("minVersion")) {
            minVersion = config.get("minVersion").asInt();
        }
        Matcher matcher = VERSION_PATTERN.matcher(archetypeVersion);
        if (matcher.find()) {
            int version = Integer.parseInt(matcher.group(1));
            if (version < minVersion) {
                return List.of(Issue.fromRule(rule, context.repoRoot().resolve("pom.xml").toString(), null));
            }
        }
        return List.of();
    }
}
