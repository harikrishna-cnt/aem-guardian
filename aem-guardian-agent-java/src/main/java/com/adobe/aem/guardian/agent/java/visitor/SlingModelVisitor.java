package com.adobe.aem.guardian.agent.java.visitor;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

import java.util.List;
import java.util.Optional;

public class SlingModelVisitor extends VoidVisitorAdapter<List<JavaFinding>> {

    @Override
    public void visit(ClassOrInterfaceDeclaration clazz, List<JavaFinding> findings) {
        super.visit(clazz, findings);
        boolean isModel = clazz.getAnnotations().stream()
                .anyMatch(a -> "Model".equals(a.getNameAsString()));
        if (!isModel) {
            return;
        }
        boolean hasDefaultStrategy = clazz.getAnnotations().stream()
                .anyMatch(a -> a.toString().contains("defaultInjectionStrategy"));
        if (!hasDefaultStrategy) {
            findings.add(new JavaFinding("missing-default-injection-strategy",
                    clazz.getBegin().map(p -> p.line).orElse(0)));
        }
        for (AnnotationExpr annotation : clazz.getAnnotations()) {
            if ("Model".equals(annotation.getNameAsString()) && annotation.isNormalAnnotationExpr()) {
                for (MemberValuePair pair : annotation.asNormalAnnotationExpr().getPairs()) {
                    if ("adaptables".equals(pair.getNameAsString())
                            && pair.getValue().toString().contains("Request.class")) {
                        findings.add(new JavaFinding("request-adaptable-overuse",
                                annotation.getBegin().map(p -> p.line).orElse(0)));
                    }
                }
            }
        }
    }
}
