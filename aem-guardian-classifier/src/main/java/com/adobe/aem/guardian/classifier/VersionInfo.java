package com.adobe.aem.guardian.classifier;

import com.adobe.aem.guardian.api.AemVersion;
import com.adobe.aem.guardian.api.DeploymentModel;
import com.adobe.aem.guardian.api.JdkVersion;

public record VersionInfo(
        AemVersion aemVersion,
        String archetypeVersion,
        JdkVersion jdkVersion,
        String mavenVersion,
        DeploymentModel deploymentModel
) {}
