package com.adobe.aem.guardian.report;

import com.adobe.aem.guardian.api.Issue;
import com.adobe.aem.guardian.api.JsonMapperFactory;
import com.adobe.aem.guardian.api.Severity;
import com.adobe.aem.guardian.api.ValidationReport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.mustachejava.DefaultMustacheFactory;
import com.github.mustachejava.Mustache;
import com.github.mustachejava.MustacheFactory;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ReportGenerator {

    private final ObjectMapper mapper = JsonMapperFactory.create();

    public String toJson(ValidationReport report) throws IOException {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(report);
    }

    public void writeJson(ValidationReport report, Path outputPath) throws IOException {
        Files.writeString(outputPath, toJson(report));
    }

    public String toHtml(ValidationReport report) {
        MustacheFactory mf = new DefaultMustacheFactory();
        Mustache mustache = mf.compile(new StringReader(HTML_TEMPLATE), "report");
        Map<String, Object> context = new HashMap<>();
        context.put("summary", report.summary());
        context.put("success", report.success());
        context.put("repoRoot", report.metadata() != null ? report.metadata().repoRoot().toString() : "");
        context.put("projectType", report.metadata() != null ? report.metadata().projectType().name() : "");
        context.put("issues", report.issues().stream().map(this::issueToMap).collect(Collectors.toList()));
        context.put("counts", report.issueCountsBySeverity().entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(e -> Map.of("severity", e.getKey().name(), "count", e.getValue()))
                .collect(Collectors.toList()));
        StringWriter writer = new StringWriter();
        mustache.execute(writer, context);
        return writer.toString();
    }

    public void writeHtml(ValidationReport report, Path outputPath) throws IOException {
        Files.writeString(outputPath, toHtml(report));
    }

    private Map<String, Object> issueToMap(Issue issue) {
        Map<String, Object> map = new HashMap<>();
        map.put("ruleId", issue.ruleId());
        map.put("title", issue.title());
        map.put("severity", issue.severity().name());
        map.put("description", issue.description());
        map.put("recommendation", issue.recommendation());
        map.put("filePath", issue.filePath() != null ? issue.filePath() : "");
        map.put("lineNumber", issue.lineNumber() != null ? issue.lineNumber().toString() : "");
        map.put("autoFix", issue.autoFix());
        return map;
    }

    private static final String HTML_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8"/>
              <title>AEM Guardian Report</title>
              <style>
                body { font-family: system-ui, sans-serif; margin: 2rem; color: #333; }
                h1 { color: #eb1000; }
                .summary { background: #f5f5f5; padding: 1rem; border-radius: 4px; }
                .counts { display: flex; gap: 1rem; margin: 1rem 0; }
                .count { padding: 0.5rem 1rem; border-radius: 4px; font-weight: bold; }
                .CRITICAL { background: #ffebee; color: #c62828; }
                .HIGH { background: #fff3e0; color: #e65100; }
                .MEDIUM { background: #fff8e1; color: #f57f17; }
                .LOW { background: #e8f5e9; color: #2e7d32; }
                table { width: 100%; border-collapse: collapse; margin-top: 1rem; }
                th, td { border: 1px solid #ddd; padding: 0.5rem; text-align: left; }
                th { background: #333; color: white; }
                tr:nth-child(even) { background: #f9f9f9; }
              </style>
            </head>
            <body>
              <h1>AEM Guardian AI Report</h1>
              <div class="summary">
                <p><strong>Repository:</strong> {{repoRoot}}</p>
                <p><strong>Project Type:</strong> {{projectType}}</p>
                <p>{{summary}}</p>
              </div>
              <div class="counts">
                {{#counts}}
                <div class="count {{severity}}">{{severity}}: {{count}}</div>
                {{/counts}}
              </div>
              <table>
                <thead>
                  <tr>
                    <th>Rule ID</th>
                    <th>Severity</th>
                    <th>Title</th>
                    <th>File</th>
                    <th>Auto Fix</th>
                  </tr>
                </thead>
                <tbody>
                  {{#issues}}
                  <tr>
                    <td>{{ruleId}}</td>
                    <td class="{{severity}}">{{severity}}</td>
                    <td>{{title}}</td>
                    <td>{{filePath}}{{#lineNumber}}:{{lineNumber}}{{/lineNumber}}</td>
                    <td>{{autoFix}}</td>
                  </tr>
                  {{/issues}}
                </tbody>
              </table>
            </body>
            </html>
            """;
}
