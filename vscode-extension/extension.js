const vscode = require('vscode');
const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');

function activate(context) {
    const scanCmd = vscode.commands.registerCommand('aem-guardian.scan', () => {
        const workspace = vscode.workspace.workspaceFolders?.[0]?.uri.fsPath;
        if (!workspace) {
            vscode.window.showErrorMessage('No workspace open');
            return;
        }
        try {
            const reportPath = path.join(workspace, 'guardian-report.json');
            execSync(`java -jar aem-guardian-cli/target/aem-guardian.jar scan "${workspace}" --format json -o "${reportPath}"`, {
                cwd: workspace,
                stdio: 'pipe'
            });
            const report = JSON.parse(fs.readFileSync(reportPath, 'utf8'));
            const diagnosticCollection = vscode.languages.createDiagnosticCollection('aem-guardian');
            const issuesByFile = {};
            for (const issue of report.issues || []) {
                if (!issue.filePath) continue;
                if (!issuesByFile[issue.filePath]) issuesByFile[issue.filePath] = [];
                issuesByFile[issue.filePath].push(issue);
            }
            for (const [filePath, issues] of Object.entries(issuesByFile)) {
                const uri = vscode.Uri.file(filePath);
                const diagnostics = issues.map(issue => {
                    const line = issue.lineNumber ? issue.lineNumber - 1 : 0;
                    const range = new vscode.Range(line, 0, line, 200);
                    const severity = issue.severity === 'CRITICAL' || issue.severity === 'HIGH'
                        ? vscode.DiagnosticSeverity.Error
                        : vscode.DiagnosticSeverity.Warning;
                    return new vscode.Diagnostic(range, `[${issue.ruleId}] ${issue.title}: ${issue.recommendation}`, severity);
                });
                diagnosticCollection.set(uri, diagnostics);
            }
            vscode.window.showInformationMessage(`AEM Guardian: ${report.issues?.length || 0} issues found`);
        } catch (err) {
            vscode.window.showErrorMessage(`AEM Guardian scan failed: ${err.message}`);
        }
    });
    context.subscriptions.push(scanCmd);
}

function deactivate() {}

module.exports = { activate, deactivate };
