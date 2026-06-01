package com.adobe.aem.guardian.git;

import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.Severity;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PullRequestAgent {

    public PullRequestResult createFixBranch(Path repoRoot, List<Issue> fixedIssues, String title, boolean approved) {
        if (!approved) {
            return new PullRequestResult(null, null, buildComment(fixedIssues), false);
        }
        try {
            Repository repository = new FileRepositoryBuilder()
                    .setGitDir(repoRoot.resolve(".git").toFile())
                    .readEnvironment()
                    .findGitDir()
                    .build();
            String branchName = "aem-guardian/fixes-" + System.currentTimeMillis();
            try (Git git = new Git(repository)) {
                git.checkout().setCreateBranch(true).setName(branchName).call();
                git.add().addFilepattern(".").call();
                String message = title != null ? title : "AEM Guardian auto-fixes";
                git.commit().setMessage(message).call();
                return new PullRequestResult(branchName, message, buildComment(fixedIssues), true);
            }
        } catch (Exception e) {
            return new PullRequestResult(null, null, "Failed: " + e.getMessage(), false);
        }
    }

    public String buildComment(List<Issue> issues) {
        Map<Severity, Long> counts = issues.stream()
                .collect(Collectors.groupingBy(Issue::severity, Collectors.counting()));
        StringBuilder sb = new StringBuilder("## AEM Guardian Scan Results\n\n");
        counts.forEach((severity, count) ->
                sb.append("- **").append(severity.name()).append("**: ").append(count).append("\n"));
        sb.append("\n### Issues\n");
        for (Issue issue : issues.stream().limit(20).toList()) {
            sb.append("- `").append(issue.ruleId()).append("` ").append(issue.title());
            if (issue.filePath() != null) {
                sb.append(" (").append(issue.filePath()).append(")");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
