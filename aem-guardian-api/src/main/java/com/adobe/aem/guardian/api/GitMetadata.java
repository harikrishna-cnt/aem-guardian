package com.adobe.aem.guardian.api;

public record GitMetadata(
        String branch,
        String commitHash,
        String remoteUrl,
        Integer pullRequestNumber
) {
    public static GitMetadata empty() {
        return new GitMetadata(null, null, null, null);
    }
}
