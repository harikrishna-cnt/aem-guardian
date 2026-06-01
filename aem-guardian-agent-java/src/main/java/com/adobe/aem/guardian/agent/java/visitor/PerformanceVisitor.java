package com.adobe.aem.guardian.agent.java.visitor;

import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

import java.util.List;

public class PerformanceVisitor extends VoidVisitorAdapter<List<JavaFinding>> {

    @Override
    public void visit(ForStmt loop, List<JavaFinding> findings) {
        checkLoopBody(loop.getBody(), findings, loop.getBegin().map(p -> p.line).orElse(0));
        super.visit(loop, findings);
    }

    @Override
    public void visit(ForEachStmt loop, List<JavaFinding> findings) {
        checkLoopBody(loop.getBody(), findings, loop.getBegin().map(p -> p.line).orElse(0));
        super.visit(loop, findings);
    }

    @Override
    public void visit(WhileStmt loop, List<JavaFinding> findings) {
        checkLoopBody(loop.getBody(), findings, loop.getBegin().map(p -> p.line).orElse(0));
        super.visit(loop, findings);
    }

    @Override
    public void visit(DoStmt loop, List<JavaFinding> findings) {
        checkLoopBody(loop.getBody(), findings, loop.getBegin().map(p -> p.line).orElse(0));
        super.visit(loop, findings);
    }

    @Override
    public void visit(CatchClause catchClause, List<JavaFinding> findings) {
        if (catchClause.getBody().getStatements().isEmpty()) {
            findings.add(new JavaFinding("empty-catch-block", catchClause.getBegin().map(p -> p.line).orElse(0)));
        }
        super.visit(catchClause, findings);
    }

    private void checkLoopBody(com.github.javaparser.ast.stmt.Statement body, List<JavaFinding> findings, int line) {
        body.accept(new VoidVisitorAdapter<Void>() {
            @Override
            public void visit(MethodCallExpr call, Void arg) {
                if (call.getNameAsString().equals("save") && call.toString().contains("session")) {
                    findings.add(new JavaFinding("session-save-in-loop", line));
                }
                super.visit(call, arg);
            }
        }, null);
    }
}
