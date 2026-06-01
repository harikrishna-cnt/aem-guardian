package com.adobe.aem.guardian.classifier;

import com.adobe.aem.guardian.api.AemVersion;
import com.adobe.aem.guardian.api.DeploymentModel;
import com.adobe.aem.guardian.api.JdkVersion;
import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VersionDetector {

    private static final Pattern ARCHETYPE_PATTERN = Pattern.compile("aem-project-archetype[\\s\\S]*?<version>([^<]+)</version>");

    public VersionInfo detect(Path repoRoot, List<Path> pomFiles) {
        AemVersion aemVersion = AemVersion.unknown();
        String archetypeVersion = null;
        JdkVersion jdkVersion = JdkVersion.unknown();
        DeploymentModel deploymentModel = DeploymentModel.UNKNOWN;

        Path rootPom = repoRoot.resolve("pom.xml");
        if (Files.exists(rootPom)) {
            try {
                Model model = readModel(rootPom);
                Properties props = model.getProperties() != null ? model.getProperties() : new Properties();
                jdkVersion = detectJdk(model, props);
                aemVersion = detectAemVersion(model, props);
                archetypeVersion = detectArchetypeVersion(rootPom);
                deploymentModel = detectDeploymentModel(repoRoot, model);
            } catch (Exception ignored) {
                // fall through with defaults
            }
        }

        String mavenVersion = detectMavenWrapperVersion(repoRoot);
        return new VersionInfo(aemVersion, archetypeVersion, jdkVersion, mavenVersion, deploymentModel);
    }

    private Model readModel(Path pomFile) throws Exception {
        try (Reader reader = Files.newBufferedReader(pomFile)) {
            return new MavenXpp3Reader().read(reader);
        }
    }

    private JdkVersion detectJdk(Model model, Properties props) {
        String source = firstNonBlank(
                props.getProperty("maven.compiler.source"),
                props.getProperty("maven.compiler.release"),
                model.getProperties() != null ? model.getProperties().getProperty("maven.compiler.source") : null
        );
        if (source == null) {
            return JdkVersion.unknown();
        }
        int major = parseMajorVersion(source);
        String target = firstNonBlank(props.getProperty("maven.compiler.target"), source);
        return new JdkVersion(major, source, target);
    }

    private AemVersion detectAemVersion(Model model, Properties props) {
        String sdkVersion = props.getProperty("aem.sdk.api");
        if (sdkVersion == null && model.getParent() != null) {
            sdkVersion = model.getParent().getVersion();
        }
        DeploymentModel modelType = sdkVersion != null ? DeploymentModel.CLOUD : DeploymentModel.UNKNOWN;
        return new AemVersion(sdkVersion, sdkVersion, modelType);
    }

    private String detectArchetypeVersion(Path rootPom) {
        try {
            String pomContent = Files.readString(rootPom);
            Matcher matcher = ARCHETYPE_PATTERN.matcher(pomContent);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (Exception ignored) {
            // ignore
        }
        return null;
    }

    private DeploymentModel detectDeploymentModel(Path repoRoot, Model model) {
        if (Files.isDirectory(repoRoot.resolve(".cloudmanager"))) {
            return DeploymentModel.CLOUD;
        }
        Properties props = model.getProperties();
        if (props != null && props.getProperty("aem.sdk.api") != null) {
            return DeploymentModel.CLOUD;
        }
        return DeploymentModel.UNKNOWN;
    }

    private String detectMavenWrapperVersion(Path repoRoot) {
        Path wrapper = repoRoot.resolve(".mvn/wrapper/maven-wrapper.properties");
        if (!Files.exists(wrapper)) {
            return null;
        }
        try {
            Properties props = new Properties();
            try (Reader reader = Files.newBufferedReader(wrapper)) {
                props.load(reader);
            }
            return props.getProperty("distributionUrl");
        } catch (Exception e) {
            return null;
        }
    }

    private int parseMajorVersion(String version) {
        String digits = version.replaceAll("[^0-9].*", "");
        if (digits.isEmpty()) {
            return 11;
        }
        return Integer.parseInt(digits);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
