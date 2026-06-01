package com.adobe.aem.guardian.api;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record FileIndex(
        Map<String, Path> modules,
        List<Path> javaFiles,
        List<Path> htlFiles,
        List<Path> contentXmlFiles,
        List<Path> osgiConfigFiles,
        List<Path> pomFiles,
        List<Path> filterXmlFiles,
        List<Path> repoInitFiles,
        List<Path> dispatcherFiles,
        List<Path> frontendFiles,
        Set<String> detectedModuleNames
) {
    public boolean hasModule(String moduleName) {
        return detectedModuleNames.contains(moduleName);
    }

    public Path modulePath(String moduleName) {
        return modules.get(moduleName);
    }
}
