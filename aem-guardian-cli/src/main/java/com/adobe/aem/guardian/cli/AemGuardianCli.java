package com.adobe.aem.guardian.cli;

import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.Severity;
import com.adobe.aem.guardian.api.ValidationReport;
import com.adobe.aem.guardian.git.PullRequestAgent;
import com.adobe.aem.guardian.git.PullRequestResult;
import com.adobe.aem.guardian.orchestrator.Orchestrator;
import com.adobe.aem.guardian.remediation.FilterXmlFixStrategy;
import com.adobe.aem.guardian.remediation.RemediationEngine;
import com.adobe.aem.guardian.remediation.RemediationResult;
import com.adobe.aem.guardian.report.ReportGenerator;
import com.adobe.aem.guardian.rules.RuleLoader;
import com.adobe.aem.guardian.rules.RuleRegistry;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;

@Command(name = "aem-guardian", mixinStandardHelpOptions = true,
        description = "AEM Guardian AI - Health Auditor + Best Practice Validator",
        subcommands = {ScanCommand.class, RulesCommand.class, FixCommand.class, PrCommand.class})
public class AemGuardianCli implements Callable<Integer> {

    @Override
    public Integer call() {
        CommandLine.usage(this, System.out);
        return 0;
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new AemGuardianCli()).execute(args);
        System.exit(exitCode);
    }

    static Path resolveRulesRoot() {
        Path cwd = Path.of(System.getProperty("user.dir"));
        if (Files.exists(cwd.resolve("rules/catalog-index.json"))) {
            return cwd.resolve("rules");
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.exists(parent.resolve("rules/catalog-index.json"))) {
            return parent.resolve("rules");
        }
        return cwd.resolve("rules");
    }

    static String resolveOpenAiKey() {
        return System.getenv("OPENAI_API_KEY");
    }
}

@Command(name = "scan", description = "Scan an AEM repository for governance issues")
class ScanCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "Path to AEM repository")
    private Path repoPath;

    @Option(names = {"--format"}, defaultValue = "json", description = "Output format: json or html")
    private String format;

    @Option(names = {"--output", "-o"}, description = "Output file path")
    private Path output;

    @Option(names = {"--project-type"}, defaultValue = "auto", description = "Project type override")
    private String projectType;

    @Override
    public Integer call() throws Exception {
        Path rulesRoot = AemGuardianCli.resolveRulesRoot();
        Orchestrator orchestrator = new Orchestrator(rulesRoot, AemGuardianCli.resolveOpenAiKey());

        ProjectType type = "auto".equalsIgnoreCase(projectType)
                ? null
                : ProjectType.valueOf(projectType.toUpperCase());

        ValidationReport report = orchestrator.scan(repoPath, type);
        ReportGenerator generator = new ReportGenerator();

        if ("html".equalsIgnoreCase(format)) {
            String html = generator.toHtml(report);
            if (output != null) {
                generator.writeHtml(report, output);
                System.out.println("Report written to " + output);
            } else {
                System.out.println(html);
            }
        } else {
            String json = generator.toJson(report);
            if (output != null) {
                generator.writeJson(report, output);
                System.out.println("Report written to " + output);
            } else {
                System.out.println(json);
            }
        }

        printSummary(report);
        return report.success() ? 0 : 1;
    }

    private void printSummary(ValidationReport report) {
        System.err.println("\n--- AEM Guardian Summary ---");
        System.err.println(report.summary());
        report.issueCountsBySeverity().forEach((severity, count) -> {
            if (count > 0) {
                System.err.println("  " + severity.name() + ": " + count);
            }
        });
    }
}

@Command(name = "rules", description = "List and describe governance rules")
class RulesCommand implements Callable<Integer> {

    @Option(names = {"--category"}, description = "Filter by category")
    private String category;

    @Option(names = {"--severity"}, description = "Minimum severity")
    private String severity;

    @Option(names = {"describe"}, description = "Describe a specific rule by ID")
    private String describeRuleId;

    @Override
    public Integer call() throws Exception {
        Path rulesRoot = AemGuardianCli.resolveRulesRoot();
        RuleRegistry registry = new RuleRegistry();
        registry.registerAll(new RuleLoader().loadFromCatalog(rulesRoot));

        if (describeRuleId != null) {
            return registry.findById(describeRuleId)
                    .map(rule -> {
                        printRule(rule);
                        return 0;
                    })
                    .orElseGet(() -> {
                        System.err.println("Rule not found: " + describeRuleId);
                        return 1;
                    });
        }

        Severity minSeverity = severity != null ? Severity.valueOf(severity.toUpperCase()) : null;
        List<GovernanceRule> rules = registry.filter(ProjectType.ALL, null, category, minSeverity);
        rules.forEach(RulesCommand::printRule);
        System.out.println("\nTotal: " + rules.size() + " rules");
        return 0;
    }

    private static void printRule(GovernanceRule rule) {
        System.out.printf("%s [%s] %s%n", rule.ruleId(), rule.severity(), rule.title());
        System.out.printf("  Category: %s | Checker: %s | AutoFix: %s%n",
                rule.category(), rule.checker(), rule.autoFixSupported());
    }
}

@Command(name = "fix", description = "Apply auto-remediation fixes")
class FixCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "Path to AEM repository")
    private Path repoPath;

    @Option(names = {"--select"}, description = "Comma-separated rule IDs to fix")
    private String select;

    @Option(names = {"--dry-run"}, description = "Preview fixes without applying")
    private boolean dryRun;

    @Option(names = {"--apply"}, description = "Apply safe auto-fixes")
    private boolean apply;

    @Override
    public Integer call() throws Exception {
        Path rulesRoot = AemGuardianCli.resolveRulesRoot();
        Orchestrator orchestrator = new Orchestrator(rulesRoot, AemGuardianCli.resolveOpenAiKey());
        ValidationReport report = orchestrator.scan(repoPath, null);

        List<String> selectedIds = select != null
                ? Arrays.asList(select.split(","))
                : List.of();

        List<Issue> toFix = report.issues().stream()
                .filter(i -> selectedIds.isEmpty() || selectedIds.contains(i.ruleId()))
                .map(i -> i.withSelected(true))
                .toList();

        RemediationEngine engine = new RemediationEngine(List.of(new FilterXmlFixStrategy()));
        List<RemediationResult> results = engine.applyFixes(toFix, repoPath, dryRun || !apply);

        for (RemediationResult result : results) {
            System.out.printf("[%s] %s: %s%n",
                    result.applied() ? "APPLIED" : "SKIPPED",
                    result.issue().ruleId(),
                    result.message());
            if (result.diff() != null) {
                System.out.println(result.diff());
            }
        }
        return 0;
    }
}

@Command(name = "pr", subcommands = {PrCreateCommand.class})
class PrCommand implements Callable<Integer> {
    @Override
    public Integer call() {
        CommandLine.usage(this, System.out);
        return 0;
    }
}

@Command(name = "create", description = "Create a PR with fixes")
class PrCreateCommand implements Callable<Integer> {

    @Option(names = {"--repo"}, required = true, description = "Repository path")
    private Path repo;

    @Option(names = {"--title"}, description = "PR title")
    private String title;

    @Option(names = {"--approve"}, description = "Approve and create branch")
    private boolean approve;

    @Override
    public Integer call() throws Exception {
        Path rulesRoot = AemGuardianCli.resolveRulesRoot();
        Orchestrator orchestrator = new Orchestrator(rulesRoot, AemGuardianCli.resolveOpenAiKey());
        ValidationReport report = orchestrator.scan(repo, null);

        PullRequestAgent prAgent = new PullRequestAgent();
        PullRequestResult result = prAgent.createFixBranch(repo, report.issues(), title, approve);

        System.out.println(result.commentBody());
        if (result.created()) {
            System.out.println("Branch created: " + result.branchName());
        } else {
            System.out.println("PR not created (use --approve to create branch)");
        }
        return 0;
    }
}
