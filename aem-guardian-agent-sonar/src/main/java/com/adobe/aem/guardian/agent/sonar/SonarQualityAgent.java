package com.adobe.aem.guardian.agent.sonar;

import com.adobe.aem.guardian.api.FixLevel;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.Severity;
import com.adobe.aem.guardian.api.ValidatorAgent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public class SonarQualityAgent implements ValidatorAgent {

    private static final Pattern EMPTY_CATCH = Pattern.compile("catch\\s*\\([^)]+\\)\\s*\\{\\s*\\}");

    @Override
    public String agentId() {
        return "sonar-quality";
    }

    @Override
    public Set<ProjectType> supportedTypes() {
        return EnumSet.allOf(ProjectType.class);
    }

    @Override
    public ScanResult validate(ScanContext context) {
        List<Issue> issues = new ArrayList<>();
        for (Path javaFile : context.fileIndex().javaFiles()) {
            if (!javaFile.toString().contains("/core/") && !javaFile.toString().contains("/src/main/java/")) {
                continue;
            }
            issues.addAll(checkEmptyCatch(javaFile));
        }
        return new ScanResult(true, context.toMetadata(), issues, List.of(), List.of());
    }

    private List<Issue> checkEmptyCatch(Path javaFile) {
        List<Issue> issues = new ArrayList<>();
        try {
            String content = Files.readString(javaFile);
            if (EMPTY_CATCH.matcher(content).find()) {
                issues.add(new Issue(
                        UUID.randomUUID().toString(),
                        "AEM-SQ-001",
                        "Code quality: EmptyCatchBlock",
                        Severity.MEDIUM,
                        "Empty catch block detected",
                        "Maintainability risk",
                        "Log with context or handle the exception",
                        javaFile.toString(),
                        null,
                        false,
                        false,
                        FixLevel.SUGGEST,
                        null,
                        Severity.MEDIUM.weight()
                ));
            }
        } catch (IOException ignored) {
            // skip
        }
        return issues;
    }
}
