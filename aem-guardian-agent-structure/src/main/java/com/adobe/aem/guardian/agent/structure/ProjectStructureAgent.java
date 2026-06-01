package com.adobe.aem.guardian.agent.structure;

import com.adobe.aem.guardian.agent.structure.checker.CloudReadinessChecker;
import com.adobe.aem.guardian.agent.structure.checker.DeprecatedPackageTypeChecker;
import com.adobe.aem.guardian.agent.structure.checker.InvalidFilterRootsChecker;
import com.adobe.aem.guardian.agent.structure.checker.LegacyEtcUsageChecker;
import com.adobe.aem.guardian.agent.structure.checker.MissingFilterXmlChecker;
import com.adobe.aem.guardian.agent.structure.checker.MissingModuleChecker;
import com.adobe.aem.guardian.agent.structure.checker.MissingRepoInitChecker;
import com.adobe.aem.guardian.agent.structure.checker.OldArchetypeVersionChecker;
import com.adobe.aem.guardian.agent.structure.checker.WrongModuleNamingChecker;
import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.ProjectType;
import com.adobe.aem.guardian.api.ScanContext;
import com.adobe.aem.guardian.api.ScanResult;
import com.adobe.aem.guardian.api.ValidatorAgent;
import com.adobe.aem.guardian.rules.RuleExecutor;
import com.adobe.aem.guardian.rules.RuleRegistry;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class ProjectStructureAgent implements ValidatorAgent {

    private final RuleRegistry ruleRegistry;
    private final RuleExecutor ruleExecutor;

    public ProjectStructureAgent(RuleRegistry ruleRegistry) {
        this.ruleRegistry = ruleRegistry;
        this.ruleExecutor = new RuleExecutor();
        registerCheckers();
    }

    private void registerCheckers() {
        ruleExecutor.registerCheckers(List.of(
                new MissingModuleChecker(),
                new MissingFilterXmlChecker(),
                new InvalidFilterRootsChecker(),
                new LegacyEtcUsageChecker(),
                new MissingRepoInitChecker(),
                new DeprecatedPackageTypeChecker(),
                new OldArchetypeVersionChecker(),
                new WrongModuleNamingChecker(),
                new CloudReadinessChecker(),
                CloudReadinessChecker.classicUi(),
                CloudReadinessChecker.crxde(),
                CloudReadinessChecker.unsupportedApi(),
                CloudReadinessChecker.nonCloudRunmodes(),
                CloudReadinessChecker.missingCloudManager(),
                CloudReadinessChecker.missingFstab(),
                CloudReadinessChecker.missingBlocks()
        ));
    }

    @Override
    public String agentId() {
        return "project-structure";
    }

    @Override
    public Set<ProjectType> supportedTypes() {
        return EnumSet.allOf(ProjectType.class);
    }

    @Override
    public ScanResult validate(ScanContext context) {
        List<GovernanceRule> rules = ruleRegistry.filter(
                context.projectType(),
                context.jdkVersion(),
                null,
                null
        ).stream()
                .filter(r -> r.category().equals("project-structure")
                        || r.category().equals("cloud-readiness")
                        || r.category().equals("eds")
                        || r.category().equals("guides")
                        || r.category().equals("cicd"))
                .toList();

        var issues = ruleExecutor.execute(context, rules);
        return new ScanResult(true, context.toMetadata(), issues, List.of(), List.of());
    }
}
