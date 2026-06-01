package com.adobe.aem.guardian.api;

public record AemVersion(
        String sdkVersion,
        String cloudServiceVersion,
        DeploymentModel deploymentModel
) {
    public static AemVersion unknown() {
        return new AemVersion(null, null, DeploymentModel.UNKNOWN);
    }
}
