package com.adobe.aem.guardian.api;

import java.time.Instant;
import java.nio.file.Path;

public record ScanMetadata(
        Path repoRoot,
        ProjectType projectType,
        double classificationConfidence,
        AemVersion aemVersion,
        String archetypeVersion,
        JdkVersion jdkVersion,
        String mavenVersion,
        DeploymentModel deploymentModel,
        GitMetadata gitMetadata,
        Instant scannedAt
) {}
