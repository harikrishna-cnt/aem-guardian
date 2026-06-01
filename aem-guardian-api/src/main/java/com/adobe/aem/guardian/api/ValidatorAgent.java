package com.adobe.aem.guardian.api;

import java.util.Set;

public interface ValidatorAgent {
    String agentId();

    Set<ProjectType> supportedTypes();

    ScanResult validate(ScanContext context);
}
