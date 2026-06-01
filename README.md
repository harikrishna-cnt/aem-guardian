# AEM Guardian AI

AEM Health Auditor + Adobe Best Practice Validator + Auto Refactoring Engine.

## Quick Start

```bash
# Build
mvn package

# Scan a local AEM repository
java -jar aem-guardian-cli/target/aem-guardian.jar scan /path/to/aem-project --format html -o report.html

# List rules
java -jar aem-guardian-cli/target/aem-guardian.jar rules list --category project-structure

# Describe a rule
java -jar aem-guardian-cli/target/aem-guardian.jar rules --describe AEM-PS-001

# Preview fixes
java -jar aem-guardian-cli/target/aem-guardian.jar fix /path/to/aem-project --select AEM-PS-002 --dry-run

# Apply fixes
java -jar aem-guardian-cli/target/aem-guardian.jar fix /path/to/aem-project --select AEM-PS-002 --apply

# Create fix branch
java -jar aem-guardian-cli/target/aem-guardian.jar pr create --repo /path/to/aem-project --title "AEM Guardian fixes" --approve
```

## Architecture

Multi-agent Java platform with JSON rule catalog:

- **Project Structure Agent** — archetype, modules, filter.xml, repo-init
- **Java Standards Agent** — JavaParser visitors for AEM anti-patterns
- **UI Frontend Agent** — npm, CSS, jQuery validation
- **Content & Config Agent** — governance boundaries
- **Sonar Quality Agent** — PMD integration

## Rule Catalog

Rules live in `rules/` with categories: project-structure, cloud-readiness, java, sling, security, performance, and more.

## Environment

- JDK 21
- `OPENAI_API_KEY` (optional, for AI summaries)

## CI/CD

- GitHub Action: `.github/workflows/aem-guardian-scan.yml`
- Jenkins: `jenkins/Jenkinsfile`
- VSCode extension: `vscode-extension/`
