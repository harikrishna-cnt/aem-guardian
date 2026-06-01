package com.adobe.aem.guardian.it;

import com.adobe.aem.guardian.api.Severity;
import com.adobe.aem.guardian.api.ValidationReport;
import com.adobe.aem.guardian.orchestrator.Orchestrator;
import com.adobe.aem.guardian.report.ReportGenerator;
import com.adobe.aem.guardian.rules.RuleLoader;
import com.adobe.aem.guardian.rules.RuleRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class OrchestratorIntegrationTest {

    private static Path rulesRoot;
    private static Path sampleProject;

    @BeforeAll
    static void setup() {
        Path projectRoot = Paths.get(System.getProperty("user.dir"));
        if (projectRoot.getFileName().toString().equals("aem-guardian-it")) {
            projectRoot = projectRoot.getParent();
        }
        rulesRoot = projectRoot.resolve("rules");
        sampleProject = projectRoot.resolve("aem-guardian-it/src/test/resources/fixtures/sample-aem-project");
    }

    @Test
    void scanSampleProjectDetectsMissingUiConfig() throws Exception {
        Orchestrator orchestrator = new Orchestrator(rulesRoot, null);
        ValidationReport report = orchestrator.scan(sampleProject, null);

        assertThat(report.issues()).isNotEmpty();
        assertThat(report.issues()).anyMatch(i -> i.ruleId().equals("AEM-PS-001"));
    }

    @Test
    void scanSampleProjectDetectsJavaAntiPatterns() throws Exception {
        Orchestrator orchestrator = new Orchestrator(rulesRoot, null);
        ValidationReport report = orchestrator.scan(sampleProject, null);

        assertThat(report.issues()).anyMatch(i -> i.ruleId().equals("AEM-J11-001")
                || i.ruleId().equals("AEM-J11-002")
                || i.ruleId().equals("AEM-J11-005"));
    }

    @Test
    void scanSampleProjectDetectsMissingFilterXml() throws Exception {
        Orchestrator orchestrator = new Orchestrator(rulesRoot, null);
        ValidationReport report = orchestrator.scan(sampleProject, null);

        assertThat(report.issues()).anyMatch(i -> i.ruleId().equals("AEM-PS-002"));
    }

    @Test
    void reportGeneratesValidJson() throws Exception {
        Orchestrator orchestrator = new Orchestrator(rulesRoot, null);
        ValidationReport report = orchestrator.scan(sampleProject, null);
        ReportGenerator generator = new ReportGenerator();

        String json = generator.toJson(report);
        assertThat(json).contains("AEM-PS-001");
        assertThat(json).contains("issues");
    }

    @Test
    void ruleCatalogLoadsAllCategories() throws Exception {
        RuleRegistry registry = new RuleRegistry();
        registry.registerAll(new RuleLoader().loadFromCatalog(rulesRoot));

        assertThat(registry.allRules().size()).isGreaterThanOrEqualTo(30);
    }

    @Test
    void scanExternalProjectWhenAvailable() throws Exception {
        Path externalProject = Paths.get(System.getProperty("user.dir"))
                .getParent()
                .resolve("AdobeAssets-Ext");
        if (!externalProject.resolve("pom.xml").toFile().exists()) {
            externalProject = Paths.get("/Users/harikrishnagurram/Desktop/CodeAndTheory/Adobe/AdobeAssets-Ext");
        }
        if (!externalProject.resolve("pom.xml").toFile().exists()) {
            return;
        }

        Orchestrator orchestrator = new Orchestrator(rulesRoot, null);
        ValidationReport report = orchestrator.scan(externalProject, null);

        assertThat(report.metadata().projectType()).isNotNull();
        assertThat(report.issueCountsBySeverity().get(Severity.HIGH)).isNotNull();
    }
}
