package com.adobe.aem.guardian.remediation;

import com.adobe.aem.guardian.api.Issue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FilterXmlFixStrategy implements FixStrategy {

    @Override
    public String ruleId() {
        return "AEM-PS-002";
    }

    @Override
    public RemediationResult apply(Path repoRoot, Issue issue) {
        Path target = repoRoot.resolve("ui.apps/src/main/content/META-INF/vault/filter.xml");
        try {
            Files.createDirectories(target.getParent());
            if (!Files.exists(target)) {
                String content = """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <workspaceFilter version="1.0">
                            <filter root="/apps/project"/>
                        </workspaceFilter>
                        """;
                Files.writeString(target, content);
                return new RemediationResult(issue, true, content, "Created filter.xml");
            }
            return new RemediationResult(issue, false, null, "filter.xml already exists");
        } catch (IOException e) {
            return new RemediationResult(issue, false, null, e.getMessage());
        }
    }

    @Override
    public String previewDiff(Path repoRoot, Issue issue) {
        return "+ ui.apps/src/main/content/META-INF/vault/filter.xml (new file)";
    }
}
