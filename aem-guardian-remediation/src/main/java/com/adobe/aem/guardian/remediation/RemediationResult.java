package com.adobe.aem.guardian.remediation;

import com.adobe.aem.guardian.api.Issue;

public record RemediationResult(
        Issue issue,
        boolean applied,
        String diff,
        String message
) {}
