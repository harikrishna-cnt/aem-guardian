package com.adobe.aem.guardian.agent.java.visitor;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

import java.util.List;

public class LegacyDsVisitor extends VoidVisitorAdapter<List<JavaFinding>> {

    @Override
    public void visit(ClassOrInterfaceDeclaration clazz, List<JavaFinding> findings) {
        super.visit(clazz, findings);
        for (AnnotationExpr annotation : clazz.getAnnotations()) {
            String name = annotation.getNameAsString();
            if ("Component".equals(name) || "Service".equals(name)) {
                String full = annotation.toString();
                if (full.contains("org.apache.felix.scr.annotations")) {
                    findings.add(new JavaFinding("legacy-ds-annotation", annotation.getBegin().map(p -> p.line).orElse(0)));
                }
            }
        }
    }

    @Override
    public void visit(FieldDeclaration field, List<JavaFinding> findings) {
        super.visit(field, findings);
        for (AnnotationExpr annotation : field.getAnnotations()) {
            if ("Reference".equals(annotation.getNameAsString())) {
                String full = annotation.toString();
                if (full.contains("org.apache.felix.scr.annotations")
                        || annotation.getNameAsString().equals("Reference")) {
                    findings.add(new JavaFinding("legacy-reference-injection", annotation.getBegin().map(p -> p.line).orElse(0)));
                }
            }
        }
    }
}
