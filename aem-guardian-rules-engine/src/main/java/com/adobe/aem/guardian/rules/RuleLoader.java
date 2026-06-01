package com.adobe.aem.guardian.rules;

import com.adobe.aem.guardian.api.GovernanceRule;
import com.adobe.aem.guardian.api.JsonMapperFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RuleLoader {

    private final ObjectMapper mapper = JsonMapperFactory.create();

    public List<GovernanceRule> loadFromCatalog(Path rulesRoot) throws IOException {
        Path catalogPath = rulesRoot.resolve("catalog-index.json");
        JsonNode catalog = mapper.readTree(catalogPath.toFile());
        List<GovernanceRule> allRules = new ArrayList<>();
        for (JsonNode category : catalog.get("categories")) {
            String ruleFile = category.get("ruleFile").asText();
            allRules.addAll(loadRuleFile(rulesRoot.resolve(ruleFile)));
        }
        return allRules;
    }

    public List<GovernanceRule> loadRuleFile(Path ruleFile) throws IOException {
        if (!Files.exists(ruleFile)) {
            return List.of();
        }
        JsonNode root = mapper.readTree(ruleFile.toFile());
        JsonNode rulesNode = root.get("rules");
        List<GovernanceRule> rules = new ArrayList<>();
        for (JsonNode node : rulesNode) {
            rules.add(mapper.treeToValue(node, GovernanceRule.class));
        }
        return rules;
    }
}
