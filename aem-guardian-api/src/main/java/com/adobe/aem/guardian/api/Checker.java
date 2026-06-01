package com.adobe.aem.guardian.api;

import java.util.List;

public interface Checker {
    String checkerKey();

    List<Issue> check(ScanContext context, GovernanceRule rule);
}
