package com.adobe.aem.guardian.classifier;

import com.adobe.aem.guardian.api.ProjectType;

public record ClassificationResult(ProjectType projectType, double confidence) {}
