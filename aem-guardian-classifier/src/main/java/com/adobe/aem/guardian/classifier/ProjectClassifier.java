package com.adobe.aem.guardian.classifier;

import com.adobe.aem.guardian.api.FileIndex;
import com.adobe.aem.guardian.api.ProjectType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;

public class ProjectClassifier {

    private static final Set<String> SITES_MODULES = Set.of("core", "ui.apps", "ui.content", "ui.config", "dispatcher", "all");

    public ClassificationResult classify(Path repoRoot, FileIndex fileIndex) {
        int sitesScore = 0;
        int edsScore = 0;
        int guidesScore = 0;

        for (String module : fileIndex.detectedModuleNames()) {
            if (SITES_MODULES.contains(module)) {
                sitesScore += 2;
            }
            if (module.contains("guides")) {
                guidesScore += 3;
            }
        }

        if (Files.exists(repoRoot.resolve("fstab.yaml"))) {
            edsScore += 5;
        }
        if (Files.isDirectory(repoRoot.resolve("blocks"))) {
            edsScore += 4;
        }
        if (Files.isDirectory(repoRoot.resolve("scripts"))) {
            edsScore += 2;
        }

        for (Path file : fileIndex.frontendFiles()) {
            String path = file.toString();
            if (path.contains("dita") || path.contains("guides")) {
                guidesScore += 2;
            }
        }

        Set<ProjectType> detected = EnumSet.noneOf(ProjectType.class);
        if (sitesScore >= 4) {
            detected.add(ProjectType.SITES);
        }
        if (edsScore >= 4) {
            detected.add(ProjectType.EDS);
        }
        if (guidesScore >= 3) {
            detected.add(ProjectType.GUIDES);
        }

        if (detected.size() > 1) {
            return new ClassificationResult(ProjectType.MIXED, 0.85);
        }
        if (detected.size() == 1) {
            ProjectType type = detected.iterator().next();
            double confidence = switch (type) {
                case SITES -> Math.min(1.0, sitesScore / 10.0);
                case EDS -> Math.min(1.0, edsScore / 10.0);
                case GUIDES -> Math.min(1.0, guidesScore / 10.0);
                default -> 0.5;
            };
            return new ClassificationResult(type, Math.max(0.6, confidence));
        }

        if (fileIndex.hasModule("core") || fileIndex.hasModule("ui.apps")) {
            return new ClassificationResult(ProjectType.SITES, 0.5);
        }
        return new ClassificationResult(ProjectType.SITES, 0.3);
    }
}
