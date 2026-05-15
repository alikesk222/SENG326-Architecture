# SENG 326 Task 2 — Folder Structure & Status

## Overview

This folder contains all Task 2 (Strict Layered Architecture) outputs.
All numbers are sourced from real evidence files — no fabricated data.

**Deadline:** Saturday, May 16 at midnight  
**Submission:** ONE student submits a ZIP file containing:
1. Final report as a **non-protected PDF**
2. Java source code file(s) showing the refactoring

---

## What Claude Has Completed (Nothing Left for Claude to Do)

| # | Item | Status |
|---|------|--------|
| R1-R4 | Annotation migration (@FileStatefulCheck, @StatelessCheck) | ✅ Done |
| R5 | ApiUtil created, api→utils = 0 | ✅ Done |
| R6 | AccessModifierOption moved to api | ✅ Done |
| ArchUnit | SENG326-12/13/14 hard-fail enforcing tests | ✅ Done |
| Verification | 14/14 tests pass, BUILD SUCCESS `[EV-23]` | ✅ Done |
| jdeps | Final verification — metrics/sizes → only api+utils+java.* `[EV-22]` | ✅ Done |
| ADD | Attribute-Driven Design (3 iterations) | ✅ Done |
| ATAM | Sensitivity points, tradeoffs, risks, non-risks | ✅ Done |
| SAAM | 10 scenarios, 6/10 direct, coupling analysis, SAAM scores | ✅ Done |
| ADRs | 6 formal decision records (ADR-001 through ADR-006) | ✅ Done |
| Structurizr DSL | task2_strict_layered.dsl — 4 C4 views | ✅ Done |
| **FINAL REPORT** | SENG326_Task2_FINAL_REPORT.md — all sections unified | ✅ Done |

---

## What YOU Must Do (Manual Tasks)

### PRIORITY 1 — Must Do Before Submission

#### Task A: Take 8 Screenshots
See `screenshots-TO-ADD/README_SCREENSHOTS.md` for exact instructions.

| # | Screenshot | How |
|---|-----------|-----|
| 1 | IntelliJ test runner — 14 green SENG326 tests | Run test class in IntelliJ, screenshot test results panel |
| 2 | Terminal — `mvn test` → BUILD SUCCESS (14/14 tests) | Run the Maven command below, screenshot terminal |
| 3 | jdeps baseline output (metrics/sizes → root visible) | See evidence/baseline/03_jdeps_metrics_sizes.txt — screenshot the file OR re-run jdeps on original code |
| 4 | jdeps final output (only api+utils+java.* visible) | See evidence/r6-access-modifier/22_jdeps_final.txt — screenshot the file |
| 5 | Structurizr rendered diagram — 4-layer container view | See Task B below — render the DSL first |
| 6 | RecordComponentNumberCheck.java showing `api.AccessModifierOption` import | Open in IDE, screenshot import section |
| 7 | api/AccessModifierOption.java showing new L3 location and package declaration | Open in IDE, screenshot top of file |
| 8 | SENG326-12 test code showing `rule.check()` hard-fail | Open SENG326LayeredArchitectureTest.java in IDE, screenshot the test method |

**Maven command for screenshot #2:**
```bash
cd /Users/aldn/Desktop/architecture/checkstyle-13.2.0
./mvnw -Djacoco.skip=true \
  -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest \
  test
```

#### Task B: Render Structurizr DSL to PNG
The DSL is at: `diagrams/task2_strict_layered.dsl`

**Easiest option — Structurizr.com (free):**
1. Go to https://structurizr.com and create a free account
2. Create a new workspace
3. Paste the contents of `diagrams/task2_strict_layered.dsl` into the workspace
4. Export each view as PNG
5. Save to `diagrams/` folder

**Alternative — Docker:**
```bash
docker run -it --rm -p 8080:8080 \
  -v /Users/aldn/Desktop/architecture/task2-documents/diagrams:/usr/local/structurizr \
  structurizr/lite
# Then open http://localhost:8080 in browser
```

#### Task C: Insert Screenshots into the Report
Open `report/SENG326_Task2_FINAL_REPORT.md` and insert the screenshots at the locations
indicated in Appendix D of the report.

#### Task D: Convert Report to PDF
The final report must be a **non-protected PDF**.

Options:
1. Open `SENG326_Task2_FINAL_REPORT.md` in VS Code → Install "Markdown PDF" extension → Export to PDF
2. Open in Typora → File → Export → PDF
3. Open in a browser (via a Markdown viewer) → Print → Save as PDF
4. Use Pandoc: `pandoc SENG326_Task2_FINAL_REPORT.md -o SENG326_Task2_FINAL_REPORT.pdf`

**Important:** Do NOT password-protect the PDF.

#### Task E: Create ZIP File
Name: your group name (e.g., `GroupName.zip`)

Contents:
1. `SENG326_Task2_FINAL_REPORT.pdf` — the non-protected PDF
2. `SENG326LayeredArchitectureTest.java` — the ArchUnit test file (main code change)
3. (Optionally) the other Java source code changes from `code-changes/`

**Or include the full `task2-documents/` folder if the ZIP size allows.**

#### Task F: Submit
Only ONE student per group should submit.

---

## Violation Count Summary (Verified)

| Violation | Baseline | R1-R4 | R5 | R6 (Final) |
|-----------|----------|-------|-----|-----------|
| metrics → root | 5 | **0** | 0 | 0 |
| sizes → root | 10 | **0** | 0 | 0 |
| api → utils | 8 | 8 | **0** | 0 |
| utils → checks | 24 | 24 | 24 | **13** |
| sizes → naming | YES | YES | YES | **NO** |
| **SENG326-12 [ENFORCE]** | — | — | — | **PASS (0)** |
| **SENG326-13 [ENFORCE]** | — | — | — | **PASS (0)** |
| **SENG326-14 [ENFORCE]** | — | — | — | **PASS (0)** |

---

## Folder Structure

```
task2-documents/
├── README.md                                    ← This file (start here)
│
├── report/
│   ├── SENG326_Task2_FINAL_REPORT.md            ← MAIN REPORT — submit this as PDF
│   ├── ADD_Attribute_Driven_Design.md           ← Standalone ADD (also in final report)
│   ├── ATAM_Architecture_Tradeoff_Analysis.md   ← Standalone ATAM (also in final report)
│   ├── SAAM_Architecture_Analysis.md            ← Standalone SAAM (also in final report)
│   └── ADR_Architectural_Decision_Records.md    ← Standalone ADRs (also in final report)
│
├── code-changes/
│   ├── SENG326LayeredArchitectureTest.java      ← 14 ArchUnit tests (SENG326-01..14)
│   ├── api/AccessModifierOption.java            ← New L3 domain enum (R6)
│   ├── api/FileStatefulCheck.java               ← New L3 annotation (R3)
│   ├── api/StatelessCheck.java                  ← New L3 annotation (R4)
│   ├── api/ApiUtil.java                         ← New L3-internal helper (R5)
│   ├── AccessModifierOption_DEPRECATED_checks_naming.java
│   └── RecordComponentNumberCheck.java          ← Updated checks.sizes file
│
├── evidence/
│   ├── baseline/                                ← Before any refactoring
│   │   ├── 03_jdeps_metrics_sizes.txt
│   │   ├── 07_archunit_after_clean.txt
│   │   └── 08_archunit_with_new_tests.txt
│   │
│   ├── r1-r4-annotations/                       ← Annotation migration
│   │   ├── 11_archunit_after_refactor.txt
│   │   ├── 12_jdeps_metrics_sizes_after_refactor.txt
│   │   ├── 13_refactor_diff_metrics_sizes.txt
│   │   ├── 14_new_api_stateless_annotation.txt
│   │   └── 15_new_api_filestateful_annotation.txt
│   │
│   ├── r5-api-cleanup/                          ← ApiUtil, api independence
│   │   ├── 17_archunit_after_api_refactor.txt
│   │   └── 18_jdeps_after_api_refactor.txt
│   │
│   ├── r6-access-modifier/                      ← AccessModifierOption → api
│   │   ├── 22_jdeps_final.txt                   ← ONLY api+utils+java.* ✅
│   │   └── 23_archunit_enforcing_tests.txt      ← 14/14 PASS, BUILD SUCCESS ✅
│   │
│   └── 99_hash_manifest.txt
│
├── diagrams/
│   ├── task2_strict_layered.dsl                 ← Structurizr DSL (4 views)
│   └── strict_layered_diagram.png               ← Layer diagram (add rendered PNG here)
│
└── screenshots-TO-ADD/
    └── README_SCREENSHOTS.md                    ← 8 screenshots to capture manually
```

---

## Verification Command (to confirm everything still works)

```bash
cd /Users/aldn/Desktop/architecture/checkstyle-13.2.0

# Compile
./mvnw -q -Djacoco.skip=true -DskipTests test-compile

# ArchUnit tests (expect: 14/14 PASS, BUILD SUCCESS)
./mvnw -Djacoco.skip=true \
  -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest \
  test

# jdeps final state
jdeps -verbose:package target/classes | grep "checks.metrics\|checks.sizes"
```
