# Running AEM Guardian on External Projects

This guide explains how to build AEM Guardian once and run it against any local AEM repository (Sites, EDS, Guides, or mixed).

## Prerequisites

- **JDK 21**
- Maven 3.9+ (to build)
- Optional: `OPENAI_API_KEY` for AI-generated report summaries

---

## 1. Build the CLI

From the AEM Guardian repository root:

```bash
cd /path/to/Code-Review-and-Fix
mvn package
```

This produces the fat JAR at:

```
aem-guardian-cli/target/aem-guardian.jar
```

---

## 2. Scan a local AEM repository

Pass the **absolute path** to the external project root (the directory containing the root `pom.xml`):

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan /path/to/external-aem-project \
  --format html \
  -o /tmp/aem-guardian-report.html
```

JSON output to stdout:

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan /path/to/external-aem-project \
  --format json
```

Override project type when auto-detection is wrong:

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan /path/to/project \
  --project-type SITES
```

Allowed values: `SITES`, `EDS`, `GUIDES`, `MIXED`.

---

## 3. Run from the Guardian repo (rules requirement)

The CLI loads governance rules from `rules/catalog-index.json`. It searches for rules in:

1. `./rules/` (current working directory)
2. `../rules/` (parent directory)

**Always run the JAR from the Guardian repo root** when scanning external projects:

```bash
cd /path/to/Code-Review-and-Fix

java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan ../AdobeAssets-Ext \
  --format json \
  -o report.json
```

If you run the JAR from another directory without `rules/` nearby, rule loading will fail.

---

## 4. Other commands on external projects

### List and describe rules

No target repository required:

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar rules

java -jar aem-guardian-cli/target/aem-guardian.jar rules --category project-structure

java -jar aem-guardian-cli/target/aem-guardian.jar rules --describe AEM-PS-001
```

### Preview fixes (dry run)

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  fix /path/to/external-aem-project \
  --select AEM-PS-002 \
  --dry-run
```

### Apply fixes

Writes changes directly to the target repository:

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  fix /path/to/external-aem-project \
  --select AEM-PS-002 \
  --apply
```

### Create a fix branch

The target must be a Git checkout:

```bash
java -jar aem-guardian-cli/target/aem-guardian.jar \
  pr create \
  --repo /path/to/external-aem-project \
  --title "AEM Guardian fixes" \
  --approve
```

Without `--approve`, the command prints a PR comment summary but does not create a branch.

### Optional AI summary

```bash
export OPENAI_API_KEY=your-key-here
```

---

## 5. CI integration on external repos

### GitHub Actions

Checkout Guardian and the target repo, then scan:

```yaml
- name: Set up JDK 21
  uses: actions/setup-java@v4
  with:
    java-version: '21'
    distribution: 'temurin'

- name: Build AEM Guardian
  run: mvn -B package -DskipTests
  working-directory: aem-guardian

- name: Scan AEM project
  run: |
    cd aem-guardian
    java -jar aem-guardian-cli/target/aem-guardian.jar \
      scan ../my-aem-app \
      --format json \
      -o guardian-report.json
```

See also: `.github/workflows/aem-guardian-scan.yml`

### Jenkins

Use `jenkins/Jenkinsfile` and set the `REPO_PATH` parameter to the external project path.

### VSCode extension

The extension in `vscode-extension/` runs a scan on the open workspace. Requires AEM Guardian to be built locally first.

---

## 6. Supported inputs

| Input            | Supported now | Notes                                      |
|------------------|---------------|--------------------------------------------|
| Local directory  | Yes           | `scan /path/to/repo`                       |
| Git URL + branch | No            | Clone first, then scan the local checkout  |
| Zip archive      | No            | Zip ingestion exists internally; not in CLI yet |

### Workflow for a remote repository

```bash
git clone https://github.com/org/aem-project.git /tmp/aem-project

cd /path/to/Code-Review-and-Fix

java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan /tmp/aem-project \
  --format html \
  -o report.html
```

---

## 7. Example: scan AdobeAssets-Ext

```bash
cd /Users/harikrishnagurram/Desktop/CodeAndTheory/Adobe/Code-Review-and-Fix

java -jar aem-guardian-cli/target/aem-guardian.jar \
  scan ../AdobeAssets-Ext \
  --format html \
  -o ../AdobeAssets-Ext/guardian-report.html
```

- Summary counts are printed to **stderr**
- The full report is written to the file specified by `-o`, or to **stdout** if `-o` is omitted

---

## Command reference

| Command | Description |
|---------|-------------|
| `scan <path>` | Run all validator agents and produce a report |
| `rules` | List governance rules from the catalog |
| `rules --describe <ruleId>` | Show details for one rule |
| `fix <path> --dry-run` | Preview remediation without writing files |
| `fix <path> --apply` | Apply selected safe auto-fixes |
| `pr create --repo <path> --approve` | Create a Git branch with fixes |

### Scan options

| Option | Default | Description |
|--------|---------|-------------|
| `--format` | `json` | Output format: `json` or `html` |
| `-o`, `--output` | stdout | Write report to a file |
| `--project-type` | `auto` | Override: `SITES`, `EDS`, `GUIDES`, `MIXED` |
