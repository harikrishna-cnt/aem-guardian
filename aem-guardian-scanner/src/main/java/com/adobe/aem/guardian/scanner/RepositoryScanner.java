package com.adobe.aem.guardian.scanner;

import com.adobe.aem.guardian.api.FileIndex;
import com.adobe.aem.guardian.api.GitMetadata;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class RepositoryScanner {

    private static final Set<String> IGNORED_DIRS = Set.of(
            ".git", "node_modules", "target", ".idea", "dist", "build"
    );

    public Path ingestLocal(Path path) throws IOException {
        Path resolved = path.toAbsolutePath().normalize();
        if (!Files.isDirectory(resolved)) {
            throw new IOException("Path is not a directory: " + resolved);
        }
        return resolved;
    }

    public Path ingestZip(Path zipPath) throws IOException {
        Path tempDir = Files.createTempDirectory("aem-guardian-");
        try (InputStream input = Files.newInputStream(zipPath);
             ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path target = tempDir.resolve(entry.getName()).normalize();
                if (!target.startsWith(tempDir)) {
                    throw new IOException("Zip entry escapes target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zip, target);
                }
            }
        }
        return findRepoRoot(tempDir);
    }

    public Path findRepoRoot(Path start) throws IOException {
        Path current = start.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.exists(current.resolve("pom.xml"))) {
                return current;
            }
            current = current.getParent();
        }
        return start;
    }

    public FileIndex buildFileIndex(Path repoRoot) throws IOException {
        Map<String, Path> modules = new HashMap<>();
        Set<String> moduleNames = new HashSet<>();
        var javaFiles = new java.util.ArrayList<Path>();
        var htlFiles = new java.util.ArrayList<Path>();
        var contentXmlFiles = new java.util.ArrayList<Path>();
        var osgiConfigFiles = new java.util.ArrayList<Path>();
        var pomFiles = new java.util.ArrayList<Path>();
        var filterXmlFiles = new java.util.ArrayList<Path>();
        var repoInitFiles = new java.util.ArrayList<Path>();
        var dispatcherFiles = new java.util.ArrayList<Path>();
        var frontendFiles = new java.util.ArrayList<Path>();

        try (Stream<Path> walk = Files.walk(repoRoot)) {
            walk.filter(Files::isRegularFile).forEach(file -> {
                String fileName = file.getFileName().toString();
                String relative = repoRoot.relativize(file).toString();

                if (shouldIgnore(relative)) {
                    return;
                }

                if (fileName.equals("pom.xml")) {
                    pomFiles.add(file);
                    detectModule(repoRoot, file, modules, moduleNames);
                } else if (fileName.endsWith(".java")) {
                    javaFiles.add(file);
                } else if (fileName.endsWith(".html") && relative.contains("components")) {
                    htlFiles.add(file);
                } else if (fileName.equals(".content.xml")) {
                    contentXmlFiles.add(file);
                } else if (fileName.endsWith(".cfg.json") || fileName.endsWith(".config")) {
                    osgiConfigFiles.add(file);
                } else if (relative.endsWith("META-INF/vault/filter.xml")) {
                    filterXmlFiles.add(file);
                } else if (fileName.contains("repoinit") || fileName.equals("_repoinit.config")) {
                    repoInitFiles.add(file);
                } else if (fileName.equals("dispatcher.any") || relative.contains("dispatcher/")) {
                    dispatcherFiles.add(file);
                } else if (relative.contains("ui.frontend") || relative.contains("blocks/")
                        || fileName.equals("package.json") || fileName.endsWith(".scss")
                        || fileName.endsWith(".css") || fileName.endsWith(".ts")
                        || fileName.endsWith(".js")) {
                    frontendFiles.add(file);
                }
            });
        }

        return new FileIndex(
                Map.copyOf(modules),
                List.copyOf(javaFiles),
                List.copyOf(htlFiles),
                List.copyOf(contentXmlFiles),
                List.copyOf(osgiConfigFiles),
                List.copyOf(pomFiles),
                List.copyOf(filterXmlFiles),
                List.copyOf(repoInitFiles),
                List.copyOf(dispatcherFiles),
                List.copyOf(frontendFiles),
                Set.copyOf(moduleNames)
        );
    }

    public GitMetadata extractGitMetadata(Path repoRoot) {
        Path gitDir = repoRoot.resolve(".git");
        if (!Files.isDirectory(gitDir)) {
            return GitMetadata.empty();
        }
        try {
            org.eclipse.jgit.storage.file.FileRepositoryBuilder builder =
                    new org.eclipse.jgit.storage.file.FileRepositoryBuilder();
            org.eclipse.jgit.lib.Repository repository = builder.setGitDir(gitDir.toFile()).readEnvironment().findGitDir().build();
            try (repository) {
                String branch = repository.getBranch();
                String head = repository.resolve("HEAD") != null
                        ? repository.resolve("HEAD").getName()
                        : null;
                return new GitMetadata(branch, head, null, null);
            }
        } catch (Exception e) {
            return GitMetadata.empty();
        }
    }

    private void detectModule(Path repoRoot, Path pomFile, Map<String, Path> modules, Set<String> moduleNames) {
        Path moduleDir = pomFile.getParent();
        String moduleName = repoRoot.relativize(moduleDir).toString();
        if (moduleName.isEmpty()) {
            moduleName = ".";
        }
        String artifactName = moduleDir.getFileName() != null ? moduleDir.getFileName().toString() : moduleName;
        modules.put(artifactName, moduleDir);
        moduleNames.add(artifactName);
    }

    private boolean shouldIgnore(String relative) {
        for (String part : relative.split("/")) {
            if (IGNORED_DIRS.contains(part)) {
                return true;
            }
        }
        return false;
    }
}
