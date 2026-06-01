package com.adobe.aem.guardian.agent.java.visitor;

import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;

import java.util.List;

public class DeprecatedApiVisitor extends VoidVisitorAdapter<List<JavaFinding>> {

    private static final List<String> DEPRECATED_PATTERNS = List.of(
            "WCMMode", "com.day.cq.wcm.api.WCMMode"
    );

    @Override
    public void visit(MethodCallExpr call, List<JavaFinding> findings) {
        super.visit(call, findings);
        String callStr = call.toString();
        for (String pattern : DEPRECATED_PATTERNS) {
            if (callStr.contains(pattern)) {
                findings.add(new JavaFinding(pattern, call.getBegin().map(p -> p.line).orElse(0)));
            }
        }
        if (callStr.contains("adaptTo") && callStr.contains("Node.class")) {
            findings.add(new JavaFinding("adaptTo(Node.class)", call.getBegin().map(p -> p.line).orElse(0)));
        }
        if (callStr.contains("getAdministrativeResourceResolver")) {
            findings.add(new JavaFinding("getAdministrativeResourceResolver", call.getBegin().map(p -> p.line).orElse(0)));
        }
    }

    @Override
    public void visit(NameExpr name, List<JavaFinding> findings) {
        super.visit(name, findings);
        if ("WCMMode".equals(name.getNameAsString())) {
            findings.add(new JavaFinding("WCMMode", name.getBegin().map(p -> p.line).orElse(0)));
        }
    }
}
