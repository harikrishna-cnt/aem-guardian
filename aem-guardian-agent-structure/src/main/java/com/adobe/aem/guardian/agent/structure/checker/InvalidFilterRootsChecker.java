package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class InvalidFilterRootsChecker implements Checker {

    private static final Pattern ROOT_PATTERN = Pattern.compile("<root\\s+path=\"([^\"]+)\"");

    @Override
    public String checkerKey() {
        return "invalid-filter-roots";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        List<Issue> issues = new ArrayList<>();
        for (var filterFile : context.fileIndex().filterXmlFiles()) {
            try {
                String content = Files.readString(filterFile);
                var matcher = ROOT_PATTERN.matcher(content);
                while (matcher.find()) {
                    String path = matcher.group(1);
                    if (!isAllowedRoot(path)) {
                        issues.add(Issue.fromRule(rule, filterFile.toString(), null));
                        break;
                    }
                }
            } catch (IOException ignored) {
                // skip unreadable files
            }
        }
        return issues;
    }

    private boolean isAllowedRoot(String path) {
        return path.startsWith("/apps/") || path.startsWith("/conf/")
                || path.startsWith("/oak:index/") || path.startsWith("/content/cq:tags")
                || path.startsWith("/content/dam") || path.startsWith("/content/experience-fragments");
    }
}
