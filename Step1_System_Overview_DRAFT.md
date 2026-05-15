# Step 1: System Overview — Checkstyle 13.2.0
**SENG 326 — Software Architecture Group Project**
**[DRAFT — Gözden geçir ve kendi sözcüklerinle yeniden yaz]**

---

## 1. Purpose and Scope

Checkstyle is an open-source **static analysis tool** for Java source code. Its primary goal is to
automate the enforcement of coding conventions and style rules, helping development teams maintain
consistent, readable, and maintainable codebases. It was originally created in 2001 and remains
actively maintained; version 13.2.0 was released in 2025.

Checkstyle is designed as a **dual-mode tool**: it can be invoked as a **command-line interface
(CLI) application** or embedded as a **library** within build pipelines (Maven, Gradle) or IDEs
(IntelliJ IDEA, Eclipse). This dual nature is a key architectural characteristic.

The scope of the system is deliberately narrow: Checkstyle takes Java source files and an XML
configuration file as input and produces a report of style violations as output. It does **not**
perform semantic analysis, type inference, or program transformation — it operates purely on the
syntactic and lexical structure of source code.

---

## 2. Execution Model

| Mode | Entry Point | Description |
|------|------------|-------------|
| CLI tool | `Main.java` (via picocli) | `java -jar checkstyle-all.jar -c checks.xml *.java` |
| Library | `Checker.java` | Programmatic API, used by Maven/Gradle plugins |
| Ant Task | `ant/` package | Embeds into Apache Ant build scripts |
| GUI | `gui/` package | Lightweight Swing-based tree visualiser |

---

## 3. System Boundaries and External Dependencies

**Inputs:**
- Java source files (`.java`)
- XML configuration file (defines which checks to apply and with what parameters)
- Suppression files (optional, to exclude certain violations)

**Outputs:**
- Violation report to stdout (plain text or XML)
- SARIF format output (for GitHub Actions integration)
- Exit code: 0 (no violations), 1 (violations found), 2 (processing error)

**Key External Dependencies (Runtime):**

| Library | Version | Role |
|---------|---------|------|
| picocli | 4.7.7 | CLI argument parsing in `Main.java` |
| ANTLR4 runtime | 4.x | Lexer/parser for Java grammar (`JavaParser.java`) |
| Apache Commons BeanUtils | 1.11.0 | Reflective configuration of check modules |
| Apache Commons Logging | 1.x | Internal logging abstraction |
| Google Guava | 33.5.0-jre | Utility data structures |
| Apache Ant | 1.10.15 | Optional Ant task integration |

---

## 4. Source Code Structure

The source code resides under `src/main/java/com/puppycrawl/tools/checkstyle/` and contains
**469 Java source files**. The top-level packages and their responsibilities are:

| Package | # Files | Responsibility |
|---------|---------|---------------|
| `checkstyle` (root) | ~40 | Core engine: `Checker`, `TreeWalker`, `JavaParser`, `Main`, `ConfigurationLoader` |
| `api` | 33 | Public interfaces and abstract base classes: `AbstractCheck`, `AuditListener`, `Configuration`, `FileSetCheck` |
| `checks` | 292 | 200+ individual check implementations, organized into 14 sub-categories |
| `filters` | ~10 | Suppression logic: filter out violations based on rules |
| `filefilters` | ~5 | Pre-processing filters: exclude entire files from analysis |
| `grammar` | ~5 | ANTLR4 grammar files for Java language parsing |
| `utils` | ~15 | Shared utility classes |
| `xpath` | ~10 | XPath-based query support for AST querying |
| `gui` | ~5 | Swing GUI for interactive AST visualization |
| `ant` | ~3 | Apache Ant task integration |

**Check categories within `checks/`:**
`annotation`, `blocks`, `coding`, `design`, `header`, `imports`, `indentation`, `javadoc`,
`metrics`, `modifier`, `naming`, `regexp`, `sizes`, `whitespace`

---

## 5. Core Processing Pipeline

The processing of a Java file follows a clear sequential pipeline:

```
CLI Input (Main.java)
        │
        ▼
ConfigurationLoader  ─── reads XML config
        │
        ▼
    Checker.java       ─── RootModule; iterates over files;
        │                  dispatches AuditEvents to listeners
        │
        ├──► FileSetChecks (file-level checks: NewlineAtEndOfFile, etc.)
        │
        ├──► TreeWalker.java  ─── parses file via JavaParser (ANTLR4)
        │         │               builds AST (DetailAST)
        │         │
        │         └──► AbstractCheck implementations
        │                   (visit AST nodes → fire Violations)
        │
        └──► AuditListeners
                 ├── DefaultLogger (stdout/stderr)
                 ├── XMLLogger (XML output)
                 └── SarifLogger (SARIF output)
```

---

## 6. Candidate Architecture Styles

### Primary Candidate: Pipe-and-Filter

**Justification:** The processing pipeline strongly exhibits Pipe-and-Filter characteristics:
- **Filters (components):** `ConfigurationLoader` → `Checker` → `TreeWalker` → individual `AbstractCheck` implementations → `AuditListener`
- **Pipes (connectors):** Each stage transforms and passes data to the next: raw files → parsed AST → violation events → formatted output
- Each check is independent and stateless (annotated `@StatelessCheck`), operating only on the data it receives
- The `TreeWalker` acts as a dispatcher that "pipes" each AST node to all registered checks in sequence

**Evidence from code:**
- `TreeWalker.java:55`: `public final class TreeWalker extends AbstractFileSetCheck`
- `api/AbstractCheck.java:40`: `public abstract class AbstractCheck extends AbstractViolationReporter`
- `Checker.java:63`: `public class Checker extends AbstractAutomaticBean implements MessageDispatcher, RootModule`
- `@StatelessCheck` annotation marks filters that hold no state between files

### Secondary Candidate: Microkernel (Plugin Architecture)

**Justification:** The check framework follows a Microkernel pattern:
- **Kernel:** `Checker` + `TreeWalker` form the core runtime that knows nothing about specific rules
- **Plugins:** Each `AbstractCheck` subclass is a pluggable module registered via XML configuration
- `PackageObjectFactory` uses reflection to instantiate check classes by name at runtime
- New checks can be added without modifying the core engine — pure extension via the `AbstractCheck` API

**Evidence from code:**
- `PackageObjectFactory.java`: reflective instantiation of check modules
- `ConfigurationLoader.java`: reads XML and maps element names to check class names
- `api/AbstractCheck.java`: defines the contract all plugins must implement

---

## 7. References

1. Checkstyle Official Documentation: https://checkstyle.sourceforge.io/
2. Checkstyle GitHub Repository (v13.2.0): https://github.com/checkstyle/checkstyle/tree/checkstyle-13.2.0
3. picocli Library: https://picocli.info/ (v4.7.7)
4. ANTLR4: https://www.antlr.org/ (v4.x)
5. Apache Commons BeanUtils: https://commons.apache.org/proper/commons-beanutils/ (v1.11.0)
6. Google Guava: https://github.com/google/guava (v33.5.0-jre)
