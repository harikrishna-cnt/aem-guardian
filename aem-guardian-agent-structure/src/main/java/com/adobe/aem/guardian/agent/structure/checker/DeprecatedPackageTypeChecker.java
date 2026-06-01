package com.adobe.aem.guardian.agent.structure.checker;

import com.adobe.aem.guardian.api.Checker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ScanContext;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;

import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DeprecatedPackageTypeChecker implements Checker {

    private static final Set<String> DEPRECATED_PACKAGING = Set.of("bundle", "jar");

    @Override
    public String checkerKey() {
        return "deprecated-package-type";
    }

    @Override
    public List<Issue> check(ScanContext context, GovernanceRule rule) {
        List<Issue> issues = new ArrayList<>();
        for (var pomFile : context.fileIndex().pomFiles()) {
            try (Reader reader = Files.newBufferedReader(pomFile)) {
                var model = new MavenXpp3Reader().read(reader);
                String packaging = model.getPackaging();
                if (packaging != null && DEPRECATED_PACKAGING.contains(packaging)
                        && pomFile.toString().contains("ui.")) {
                    issues.add(Issue.fromRule(rule, pomFile.toString(), null));
                }
            } catch (Exception ignored) {
                // skip
            }
        }
        return issues;
    }
}
