package com.adobe.aem.guardian.git;

public record PullRequestResult(String branchName, String commitMessage, String commentBody, boolean created) {}
