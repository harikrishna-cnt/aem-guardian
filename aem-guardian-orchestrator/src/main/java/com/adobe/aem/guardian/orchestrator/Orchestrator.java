package com.adobe.aem.guardian.orchestrator;

import com.adobe.aem.guardian.agent.content.ContentConfigAgent;
import com.adobe.aem.guardian.agent.frontend.UIFrontendAgent;
import com.adobe.aem.guardian.agent.java.JavaStandardsAgent;
import com.adobe.aem.guardian.agent.sonar.SonarQualityAgent;
import com.adobe.aem.guardian.agent.structure.ProjectStructureAgent;
import com.adobe.aem.guardian.ai.OpenAIClient;
import com.adobe.aem.guardian.api.DeploymentModel;
import com.adobe.aem.guardian.api.FileIndex;
import com.adobe.aem.guardian.api.GitMetadata;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.ValidationReport;
import com.adobe.aem.guardian.api.ValidatorAgent;
import com.adobe.aem.guardian.classifier.ClassificationResult;
import com.adobe.aem.guardian.classifier.ProjectClassifier;
import com.adobe.aem.guardian.classifier.VersionDetector;
import com.adobe.aem.guardian.classifier.VersionInfo;
import com.adobe.aem.guardian.rules.IssueScorer;
import com.adobe.aem.guardian.rules.RuleLoader;
import com.adobe.aem.guardian.rules.RuleRegistry;
import com.adobe.aem.guardian.scanner.RepositoryScanner;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Orchestrator {

    private final Path rulesRoot;
    private final RuleRegistry ruleRegistry;
    private final RepositoryScanner scanner;
    private final ProjectClassifier classifier;
    private final VersionDetector versionDetector;
    private final IssueScorer issueScorer;
    private final OpenAIClient aiClient;
    private final List<ValidatorAgent> agents;

    public Orchestrator(Path rulesRoot, String openAiApiKey) throws IOException {
        this.rulesRoot = rulesRoot;
        this.ruleRegistry = new RuleRegistry();
        this.ruleRegistry.registerAll(new RuleLoader().loadFromCatalog(rulesRoot));
        this.scanner = new RepositoryScanner();
        this.classifier = new ProjectClassifier();
        this.versionDetector = new VersionDetector();
        this.issueScorer = new IssueScorer();
        this.aiClient = new OpenAIClient(openAiApiKey);
        this.agents = List.of(
                new ProjectStructureAgent(ruleRegistry),
                new JavaStandardsAgent(ruleRegistry),
                new UIFrontendAgent(ruleRegistry),
                new ContentConfigAgent(ruleRegistry),
                new SonarQualityAgent()
        );
    }

    public ValidationReport scan(Path repoPath, ProjectType overrideType) throws IOException {
        Path repoRoot = scanner.ingestLocal(repoPath);
        FileIndex fileIndex = scanner.buildFileIndex(repoRoot);
        GitMetadata gitMetadata = scanner.extractGitMetadata(repoRoot);
        VersionInfo versionInfo = versionDetector.detect(repoRoot, fileIndex.pomFiles());

        ClassificationResult classification = overrideType != null && overrideType != ProjectType.ALL
                ? new ClassificationResult(overrideType, 1.0)
                : classifier.classify(repoRoot, fileIndex);

        ScanContext context = new ScanContext(
                repoRoot,
                classification.projectType(),
                classification.confidence(),
                versionInfo.aemVersion(),
                versionInfo.archetypeVersion(),
                versionInfo.jdkVersion(),
                versionInfo.mavenVersion(),
                versionInfo.deploymentModel(),
                gitMetadata,
                fileIndex
        );

        List<ScanResult> agentResults = runAgentsParallel(context);
        ScanResult merged = ScanResult.merge(agentResults, context.toMetadata());

        boolean cloudDeployment = versionInfo.deploymentModel() == DeploymentModel.CLOUD;
        List<com.adobe.aem.guardian.api.Issue> scoredIssues = issueScorer.scoreAndSort(merged.issues(), cloudDeployment);

        ScanResult finalResult = new ScanResult(
                merged.success(),
                merged.metadata(),
                scoredIssues,
                merged.errors(),
                merged.warnings()
        );

        ValidationReport report = ValidationReport.fromScanResult(finalResult,
                aiClient.summarizeReport(ValidationReport.fromScanResult(finalResult, "")));
        return report;
    }

    public RuleRegistry getRuleRegistry() {
        return ruleRegistry;
    }

    private List<ScanResult> runAgentsParallel(ScanContext context) {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        List<Future<ScanResult>> futures = new ArrayList<>();
        for (ValidatorAgent agent : agents) {
            if (agent.supportedTypes().contains(context.projectType())
                    || agent.supportedTypes().contains(ProjectType.ALL)
                    || context.projectType() == ProjectType.MIXED) {
                futures.add(executor.submit(() -> agent.validate(context)));
            }
        }
        List<ScanResult> results = new ArrayList<>();
        for (Future<ScanResult> future : futures) {
            try {
                results.add(future.get());
            } catch (Exception e) {
                results.add(ScanResult.failure(List.of(e.getMessage())));
            }
        }
        executor.shutdown();
        return results;
    }
}
