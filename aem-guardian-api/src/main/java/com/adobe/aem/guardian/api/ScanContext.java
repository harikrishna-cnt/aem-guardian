package com.adobe.aem.guardian.api;

import java.nio.file.Path;

public record ScanContext(
        Path repoRoot,
        ProjectType projectType,
        double classificationConfidence,
        AemVersion aemVersion,
        String archetypeVersion,
        JdkVersion jdkVersion,
        String mavenVersion,
        DeploymentModel deploymentModel,
        GitMetadata gitMetadata,
        FileIndex fileIndex
) {
    public ScanMetadata toMetadata() {
        return new ScanMetadata(
                repoRoot,
                projectType,
                classificationConfidence,
                aemVersion,
                archetypeVersion,
                jdkVersion,
                mavenVersion,
                deploymentModel,
                gitMetadata,
                java.time.Instant.now()
        );
    }
}
