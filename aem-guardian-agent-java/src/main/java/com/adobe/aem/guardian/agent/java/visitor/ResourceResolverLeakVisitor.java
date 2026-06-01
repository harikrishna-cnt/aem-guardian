package com.adobe.aem.guardian.agent.java.visitor;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ResourceResolverLeakVisitor extends VoidVisitorAdapter<List<JavaFinding>> {

    @Override
    public void visit(MethodDeclaration method, List<JavaFinding> findings) {
        Set<String> resolverVars = new HashSet<>();
        boolean inTryWithResources = false;

        method.accept(new VoidVisitorAdapter<Void>() {
            @Override
            public void visit(VariableDeclarationExpr decl, Void arg) {
                decl.getVariables().forEach(v -> {
                    if (v.getTypeAsString().contains("ResourceResolver")) {
                        resolverVars.add(v.getNameAsString());
                    }
                });
                super.visit(decl, arg);
            }

            @Override
            public void visit(MethodCallExpr call, Void arg) {
                if (call.getNameAsString().contains("getResourceResolver")
                        || call.getNameAsString().contains("getServiceResourceResolver")) {
                    if (!method.toString().contains("try (")) {
                        findings.add(new JavaFinding("resolver-leak",
                                call.getBegin().map(p -> p.line).orElse(0)));
                    }
                }
                super.visit(call, arg);
            }
        }, null);

        super.visit(method, findings);
    }
}
