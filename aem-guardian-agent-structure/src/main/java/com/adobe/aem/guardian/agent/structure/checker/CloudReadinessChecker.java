package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class CloudReadinessChecker implements Checker {

    @Override
    public String checkerKey() {
        return "mutable-var-usage";
    }

    public static Checker classicUi() {
        return new NamedChecker("classic-ui-remnants", List.of("cq/Classic", "classic-ui", "wcm/core/content/siteadmin"));
    }

    public static Checker crxde() {
        return new NamedChecker("crxde-dependency", List.of("crxde", "CRXDE Lite"));
    }

    public static Checker unsupportedApi() {
        return new NamedChecker("unsupported-api", List.of("com.day.cq.compat", "com.day.cq.contentsync"));
    }

    public static Checker nonCloudRunmodes() {
        return new ConfigFolderChecker("non-cloud-runmodes", List.of("config.author", "config.publish"));
    }

    public static Checker missingCloudManager() {
        return new PathExistsChecker("missing-cloudmanager-config", ".cloudmanager", true);
    }

    public static Checker missingFstab() {
        return new PathExistsChecker("missing-fstab", "fstab.yaml", false);
    }

    public static Checker missingBlocks() {
        return new PathExistsChecker("missing-blocks", "blocks", false);
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        List<Issue> issues = new ArrayList<>();
        for (var javaFile : context.fileIndex().javaFiles()) {
            if (containsPattern(javaFile, "/var/")) {
                issues.add(Issue.fromRule(rule, javaFile.toString(), null));
            }
        }
        for (var xmlFile : context.fileIndex().contentXmlFiles()) {
            if (xmlFile.toString().contains("/var/")) {
                issues.add(Issue.fromRule(rule, xmlFile.toString(), null));
            }
        }
        return issues;
    }

    private boolean containsPattern(java.nio.file.Path file, String pattern) {
        try {
            return Files.readString(file).contains(pattern);
        } catch (IOException e) {
            return false;
        }
    }

    private static class NamedChecker implements Checker {
        private final String key;
        private final List<String> patterns;

        NamedChecker(String key, List<String> patterns) {
            this.key = key;
            this.patterns = patterns;
        }

        @Override
        public String checkerKey() {
            return key;
        }

        @Override
        public List<Issue> check(ScanContext context, GovernanceRule rule) {
            List<Issue> issues = new ArrayList<>();
            for (var javaFile : context.fileIndex().javaFiles()) {
                if (matchesAny(javaFile)) {
                    issues.add(Issue.fromRule(rule, javaFile.toString(), null));
                }
            }
            for (var xmlFile : context.fileIndex().contentXmlFiles()) {
                if (matchesAny(xmlFile)) {
                    issues.add(Issue.fromRule(rule, xmlFile.toString(), null));
                }
            }
            return issues;
        }

        private boolean matchesAny(java.nio.file.Path file) {
            try {
                String content = Files.readString(file);
                for (String pattern : patterns) {
                    if (content.contains(pattern)) {
                        return true;
                    }
                }
            } catch (IOException ignored) {
                // skip
            }
            return false;
        }
    }

    private static class ConfigFolderChecker implements Checker {
        private final String key;
        private final List<String> folderNames;

        ConfigFolderChecker(String key, List<String> folderNames) {
            this.key = key;
            this.folderNames = folderNames;
        }

        @Override
        public String checkerKey() {
            return key;
        }

        @Override
        public List<Issue> check(ScanContext context, GovernanceRule rule) {
            List<Issue> issues = new ArrayList<>();
            for (var configFile : context.fileIndex().osgiConfigFiles()) {
                String path = configFile.toString();
                for (String folder : folderNames) {
                    if (path.contains(folder)) {
                        issues.add(Issue.fromRule(rule, configFile.toString(), null));
                        break;
                    }
                }
            }
            return issues;
        }
    }

    private static class PathExistsChecker implements Checker {
        private final String key;
        private final String relativePath;
        private final boolean shouldExist;

        PathExistsChecker(String key, String relativePath, boolean shouldExist) {
            this.key = key;
            this.relativePath = relativePath;
            this.shouldExist = shouldExist;
        }

        @Override
        public String checkerKey() {
            return key;
        }

        @Override
        public List<Issue> check(ScanContext context, GovernanceRule rule) {
            boolean exists = java.nio.file.Files.exists(context.repoRoot().resolve(relativePath))
                    || (relativePath.equals("blocks") && java.nio.file.Files.isDirectory(context.repoRoot().resolve("blocks")));
            if (shouldExist && !exists) {
                return List.of(Issue.fromRule(rule, relativePath, null));
            }
            if (!shouldExist && !exists) {
                return List.of(Issue.fromRule(rule, relativePath, null));
            }
            return List.of();
        }
    }
}
