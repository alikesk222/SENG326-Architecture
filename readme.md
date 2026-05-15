# SENG 326 — Software Architecture
## Task 1 & Task 2: Checkstyle 13.2.0 Architecture Recovery & Refactoring

> University of Victoria · Spring 2026 · Group Project

---

## 📌 Overview

This repository contains the complete deliverables for the **SENG 326 Group Project**, covering both Task 1 (Architecture Recovery) and Task 2 (Architecture Refactoring) on **Checkstyle 13.2.0** — a widely-used Java static analysis tool with 469 source files.

| | Task 1 | Task 2 |
|---|---|---|
| **Goal** | Recover the existing architecture | Refactor to a target architectural style |
| **Recovered Style** | Pipe-and-Filter (primary) + Microkernel (secondary) | — |
| **Target Style** | — | **Strict Layered Architecture (4 layers)** |
| **Scope** | Full Checkstyle codebase | `checks.metrics` + `checks.sizes` packages |
| **Enforcement** | ArchUnit + jQAssistant + jdeps | **ArchUnit 1.4.1 — compile-time hard-fail rules** |

---

## 📁 Repository Structure

```
SENG326-Architecture/
│
├── checkstyle-13.2.0/               ← Full Checkstyle source (Task 2 refactoring applied)
│   └── src/
│       ├── main/java/.../
│       │   ├── api/AccessModifierOption.java     ← NEW (R6)
│       │   ├── api/FileStatefulCheck.java        ← NEW (R3)
│       │   ├── api/StatelessCheck.java           ← NEW (R4)
│       │   └── api/ApiUtil.java                  ← NEW (R5)
│       └── test/java/.../internal/
│           └── SENG326LayeredArchitectureTest.java  ← 14 ArchUnit tests
│
├── task2-documents/                 ← All Task 2 deliverables
│   ├── report/
│   │   ├── SENG326_Task2_FINAL_REPORT.docx  ← 📄 MAIN REPORT
│   │   ├── ADD_Attribute_Driven_Design.md
│   │   ├── ATAM_Architecture_Tradeoff_Analysis.md
│   │   ├── SAAM_Architecture_Analysis.md
│   │   └── ADR_Architectural_Decision_Records.md
│   ├── code-changes/        ← All new/modified Java files (R1–R6)
│   ├── evidence/            ← ArchUnit + jdeps output (before & after)
│   └── diagrams/            ← Structurizr DSL + rendered PNGs
│
├── diagrams/                ← Task 1 C4 diagrams (PNG, DSL, PlantUML)
├── intellij-images/         ← Task 1 IDE screenshots
├── partB/                   ← Task 1 Part B: performance analysis
│
├── SENG326_Task1_Report.docx
├── SENG326-Task1-inspectra.docx
└── README.md
```

---

## 🏗️ Task 2: Strict Layered Architecture

### Four Layers

| Layer | Name | Packages | Key Classes |
|-------|------|----------|-------------|
| **L1** | CLI / Entry | `c.p.t.checkstyle` (entry) | `Main`, `DefaultLogger`, `XMLLogger` |
| **L2** | Core Engine | `c.p.t.checkstyle` (engine) | `Checker`, `TreeWalker`, `JavaParser` |
| **L3** | API + Support | `.api` + `.utils` | `AbstractCheck`, `CommonUtil`, `AccessModifierOption` |
| **L4** | Check Implementations | `checks.metrics` + `checks.sizes` | `CyclomaticComplexityCheck`, `MethodLengthCheck` |

**Invariant:** L4 → L3 only. No L4 → L1/L2. No cross-check dependencies within L4.

### Refactoring Steps (R1–R6)

| Step | What Changed | Violations Fixed |
|------|-------------|-----------------|
| R1 | `@FileStatefulCheck` import: root → api (5 metrics files) | metrics→root: **5 → 0** |
| R2 | `@StatelessCheck` import: root → api (10 sizes files) | sizes→root: **10 → 0** |
| R3 | New: `api/FileStatefulCheck.java` | L3 contract established |
| R4 | New: `api/StatelessCheck.java` | L3 contract established |
| R5 | New: `api/ApiUtil.java` (package-private) | api→utils: **8 → 0** |
| R6 | `AccessModifierOption`: checks.naming → api | sizes→naming: **eliminated** |

### Final Violation State

| Violation Type | Before | After |
|----------------|--------|-------|
| metrics → root (L4→L1/L2) | 5 | **0** ✅ |
| sizes → root (L4→L1/L2) | 10 | **0** ✅ |
| api → utils | 8 | **0** ✅ |
| sizes → checks.naming | YES | **NO** ✅ |
| utils → checks | 24 | 13 (*) |
| SENG326-12 \[ENFORCE\] | — | **PASS** ✅ |
| SENG326-13 \[ENFORCE\] | — | **PASS** ✅ |
| SENG326-14 \[ENFORCE\] | — | **PASS** ✅ |

> (*) 13 remaining violations are in `JavadocUtil.java` (Javadoc subsystem — outside Task 2 scope).

---

## ▶️ Running the Tests

```bash
cd checkstyle-13.2.0

# 1. Compile
./mvnw -q -Djacoco.skip=true -DskipTests test-compile

# 2. Run all 14 SENG326 ArchUnit tests
./mvnw -Djacoco.skip=true \
  -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest \
  test

# Expected:
# Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
# BUILD SUCCESS

# 3. Verify with jdeps
jdeps -verbose:package target/classes | grep "checks.metrics\|checks.sizes"
# Expected: only api, utils, java.* — no root, no checks.naming
```

> **Note:** `-Djacoco.skip=true` is required to avoid a JaCoCo offline instrumentation error.

---

## 📊 Report

Full report with all methodology sections (ADD, ATAM, SAAM, ADRs):

```
task2-documents/report/SENG326_Task2_FINAL_REPORT.docx
```

---

## 🛠️ Tools Used

| Tool | Version | Purpose |
|------|---------|---------|
| ArchUnit | 1.4.1 | Compile-time architectural enforcement |
| JDK jdeps | JDK 21 (bundled) | Package-level dependency verification |
| Apache Maven | 3.9.x (wrapper) | Build system |
| Structurizr DSL | 2.2.x | C4 architecture diagrams |
| jQAssistant | 1.11.1 | Task 1 graph-based analysis |
