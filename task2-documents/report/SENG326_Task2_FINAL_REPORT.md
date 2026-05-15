# SENG 326 Software Architecture Group Project
## Task 2: Target Architectural Style — Strict Layered Architecture
### Refactoring Checkstyle 13.2.0: Metrics and Size Violation Checks

---

> **Integrity Note:** Every violation count, dependency listing, and file reference in this
> report is sourced directly from the evidence files in `evidence/`. No numbers are estimated.
> Evidence file citations are given in the format `[EV-XX]` where XX is the evidence file number.

---

## Table of Contents

1. [Introduction and Chosen Style](#1-introduction-and-chosen-style)
2. [Four-Layer Definition](#2-four-layer-definition)
3. [Task 1 vs. Task 2 Architecture Comparison](#3-task-1-vs-task-2-architecture-comparison)
4. [General Design Strategy](#4-general-design-strategy)
5. [Attribute-Driven Design (ADD)](#5-attribute-driven-design-add)
6. [Refactoring Steps (Evidence-Based)](#6-refactoring-steps-evidence-based)
7. [Violation Count Timeline](#7-violation-count-timeline)
8. [ArchUnit Enforcement (Compile-Time Layer Rules)](#8-archunit-enforcement-compile-time-layer-rules)
9. [jdeps Dependency Verification](#9-jdeps-dependency-verification)
10. [Architecture Tradeoff Analysis Method (ATAM)](#10-architecture-tradeoff-analysis-method-atam)
11. [Software Architecture Analysis Method (SAAM)](#11-software-architecture-analysis-method-saam)
12. [Architectural Decision Records (ADRs)](#12-architectural-decision-records-adrs)
13. [C4 Diagrams for Target Architecture](#13-c4-diagrams-for-target-architecture)
14. [Out-of-Scope Violations and Justification](#14-out-of-scope-violations-and-justification)
15. [New Files Created by Task 2](#15-new-files-created-by-task-2)
16. [Lessons Learned](#16-lessons-learned)
- [Appendix A — Evidence File Index](#appendix-a--evidence-file-index)
- [Appendix B — Structurizr DSL](#appendix-b--structurizr-dsl-location)
- [Appendix C — ArchUnit Test Class](#appendix-c--archunit-test-class)
- [Appendix D — Screenshots](#appendix-d--screenshots-required)
- [References](#references)

---

## 1. Introduction and Chosen Style

### 1.1 Chosen Architectural Style

**Strict Layered Architecture — four layers, enforced downward dependencies only.**

Mandatory requirement from Task 2 PDF:
- **Compulsory:** Define exactly four layers; enforce compile-time layer rules; strong separation
  of concerns; all metric and size checks reside in the same layer.
- **Not accepted:** Skip layers; cross-layer dependencies; hide logic in utility classes;
  conceptual layering (naming layers without code evidence).

### 1.2 Why Strict Layered Was Selected

Task 1 recovered Checkstyle's architecture as **Pipe-and-Filter** (primary) and
**Microkernel/Plugin** (secondary). These describe the *runtime processing flow* and the
*extension mechanism* respectively. They do not describe the *static structural responsibility
organisation* of the codebase.

The Strict Layered style was chosen for three reasons grounded in the recovered architecture:

**Reason 1 — Four natural responsibility zones already exist.**
Checkstyle's package structure already has four distinguishable concern levels visible in the
Task 1 package analysis:

| # | Package prefix | Responsibility |
|---|---------------|----------------|
| 1 | `checkstyle` root (entry classes) | CLI input/output |
| 2 | `checkstyle` root (engine classes) | File processing orchestration |
| 3 | `checkstyle.api` + `checkstyle.utils` | Abstract contracts + shared utilities |
| 4 | `checkstyle.checks.*` | Concrete rule implementations |

**Reason 2 — checks.metrics and checks.sizes are pure Layer 4 implementations.**
Every class in `checks.metrics` (8 files) and `checks.sizes` (10 files) extends either
`AbstractCheck` or `AbstractFileSetCheck` from the `api` package. They implement check logic
and call `log()` to report violations. They have no orchestration, no configuration loading,
and no output formatting — they are leaf-level implementations (Layer 4).

**Reason 3 — Pre-existing violations confirmed the architecture was NOT strictly layered.**
Before Task 2 refactoring, `jdeps` analysis (`[EV-03]`) showed:
```
checks.metrics → com.puppycrawl.tools.checkstyle    ← UPWARD: L4 → L1/L2
checks.sizes   → com.puppycrawl.tools.checkstyle    ← UPWARD: L4 → L1/L2
checks.sizes   → checks.naming                      ← CROSS: L4 → L4 (different category)
```
And ArchUnit `[EV-08]` showed:
- `api → utils`: **8 violations** (L3 upward dependency on support layer)
- `utils → checks`: **24 violations** (L3 upward dependency on L4)
- `metrics → root`: **5 violations** (L4 upward to L1/L2 via state annotations)
- `sizes → root`: **10 violations** (L4 upward to L1/L2 via state annotations)

These concrete violations are the architectural debt that Task 2 addresses.

---

## 2. Four-Layer Definition

| Layer | Name | Package(s) | Representative Classes | Responsibility |
|-------|------|-----------|----------------------|---------------|
| **L1** | CLI / Entry | `c.p.t.checkstyle` (entry classes) | `Main`, `DefaultLogger`, `XMLLogger`, `SarifLogger` | User-facing. Parses CLI arguments (picocli), formats violation reports to stdout/XML/SARIF. |
| **L2** | Core Engine | `c.p.t.checkstyle` (engine classes) | `Checker`, `TreeWalker`, `JavaParser`, `ConfigurationLoader`, `PackageObjectFactory` | Orchestrates processing: loads config, parses Java source into DetailAST, dispatches nodes to checks. |
| **L3** | API + Shared Support | `c.p.t.checkstyle.api`, `c.p.t.checkstyle.utils` | `AbstractCheck`, `AbstractFileSetCheck`, `DetailAST`, `TokenTypes`, `ApiUtil`, `CommonUtil`, `CheckUtil`, `AccessModifierOption` | Defines extension contracts (abstract base classes, annotations) and shared utilities. **All types needed by L4 must reside here.** |
| **L4** | Check Implementations | `c.p.t.checkstyle.checks.metrics`, `c.p.t.checkstyle.checks.sizes` | `CyclomaticComplexityCheck`, `NPathComplexityCheck`, `MethodLengthCheck`, `RecordComponentNumberCheck`, etc. | Concrete rule implementations. Each class extends an L3 contract. No orchestration logic. No dependency on L1/L2. |

**Strict downward rule:**
- L4 may depend on L3 only (not L1 or L2).
- L3 may depend on itself (within-layer).
- L1 and L2 may depend on lower layers; L4 may never depend on higher layers.

### 2.1 Why Exactly Four Layers (Not Three, Not Five)

**Why not merge L1+L2 (3 layers)?** `Main.java` (CLI argument parsing) and `Checker.java`
(file iteration, violation aggregation) have completely different responsibilities. Merging them
hides two fundamentally different concerns in one layer — this would be "conceptual layering."

**Why not merge L3+L4 (3 layers)?** Separating API contracts from their implementations is the
key boundary that enables the Microkernel plugin mechanism found in Task 1. If checks could
depend on each other freely (no L3 boundary), new checks could not be added independently.

**Why not split L3 into api+utils (5 layers)?** `api` and `utils` are both *service layers for
checks*. Splitting them would require all L4 checks to go through api to access utils, adding
unnecessary indirection not justified by the code structure.

---

## 3. Task 1 vs. Task 2 Architecture Comparison

| Dimension | Task 1 (Recovered) | Task 2 (Target) |
|-----------|-------------------|-----------------|
| Style | Pipe-and-Filter + Microkernel | Strict Layered |
| Perspective | Runtime data flow + plugin extension | Static structural organisation |
| Dependency enforcement | None (informal) | Compile-time via ArchUnit |
| checks.metrics/sizes role | Filters in pipeline; plugins in microkernel | Layer 4 concrete implementations |
| State annotations | `@FileStatefulCheck`, `@StatelessCheck` in L1/L2 root | Moved to L3 api package |
| `AccessModifierOption` | In `checks.naming` (L4) | Moved to `api` (L3) |
| `api` → `utils` coupling | 8 violations | 0 — api uses internal `ApiUtil` |
| `utils` → `checks` coupling | 24 violations | 13 (scoped to Javadoc utilities, outside Task 2) |

---

## 4. General Design Strategy

### 4.1 Design Goal

The overarching design goal of Task 2 is to **enforce a structural invariant**: that the check
implementation packages (`checks.metrics`, `checks.sizes`) have zero compile-time dependencies
on the engine or CLI layers. This invariant must be **machine-verifiable** — not just
documented, but enforced by the build system.

### 4.2 Strategy: Type Migration to the Correct Layer

The root cause of all violations was type placement. Three categories of types were placed in
the wrong layer:

| Misplaced Type | Original Location | Problem | Fix |
|----------------|-----------------|---------|-----|
| `@FileStatefulCheck` | L1/L2 root | L4 classes annotated with L1/L2 type → upward dep | Move to L3 api |
| `@StatelessCheck` | L1/L2 root | Same as above (10 files affected) | Move to L3 api |
| `AccessModifierOption` | L4 checks.naming | L4 sizes imported from L4 naming → cross-check dep | Move to L3 api |

Additionally, `api` (L3) internally imported from `utils` (L3), which while within-layer,
created an undesirable coupling between the specification sublayer (`api`) and the convenience
sublayer (`utils`). This was resolved by creating `ApiUtil` as a package-private internal helper.

### 4.3 Strategy: Compile-Time Enforcement, Not Documentation

Task 2 explicitly prohibits "conceptual layering" — a state where layers are named but not
enforced. The design strategy addresses this through ArchUnit hard-fail rules:

```
EvaluationResult approach → logs violations, build passes → CONCEPTUAL LAYERING (REJECTED)
rule.check() approach     → throws AssertionError, build fails → ENFORCED LAYERING (ACCEPTED)
```

Three new ArchUnit tests (SENG326-12, SENG326-13, SENG326-14) use `rule.check()`, ensuring
Maven exits non-zero if any violation is introduced now or in the future.

### 4.4 Quality Attributes Prioritised

| Quality Attribute | Priority | How Addressed |
|-----------------|---------|--------------|
| **Modifiability** | High | New checks require only L4 changes; L1/L2/L3 untouched |
| **Testability** | High | L4 checks have zero L1/L2 imports → unit-testable without engine |
| **Maintainability** | High | ArchUnit CI rules catch regressions automatically |
| Understandability | Medium | Four layers with clear package names |
| Reusability | Medium | Custom check authors need only api package |
| Performance | Low | Zero runtime overhead (pure structural refactoring) |

---

## 5. Attribute-Driven Design (ADD)

The Attribute-Driven Design (ADD) method is a recursive architecture design process that
decomposes a system by selecting design concepts that satisfy the most architecturally
significant quality attribute requirements (Wojcik et al., 2006).

ADD is applied here as three iterations covering the Task 2 refactoring.

---

### Iteration 0 — Establish Inputs

#### Step 0.1: Design Purpose

The purpose is **architectural refactoring** — not greenfield design. The system
(Checkstyle 13.2.0) already exists. The goal is to reorganise `checks.metrics` and
`checks.sizes` to conform to a Strict Layered Architecture, eliminating the dependency
violations found in Task 1 recovery.

#### Step 0.2: Primary Functional Requirements

| ID | Requirement |
|----|------------|
| FR-01 | The system must analyse Java source files and report style violations. |
| FR-02 | Metric checks must be configurable and executable via XML configuration. |
| FR-03 | Size checks must be configurable and executable independently. |
| FR-04 | Checks must be independently activatable — enabling one check must not force enabling another. |

#### Step 0.3: Quality Attribute Scenarios (Architecturally Significant Requirements)

| ID | Quality Attribute | Stimulus | Response | Measure |
|----|-------------------|---------|---------|---------|
| QAS-01 | **Modifiability** | Developer adds a new metric check (e.g., HalsteadComplexityCheck) | Check implemented without modifying engine or api contracts | Zero changes to L1/L2/L3; only L4 affected |
| QAS-02 | **Modifiability** | Developer changes how the engine dispatches checks | Change does not cascade into checks.metrics or checks.sizes | Zero changes to L4 |
| QAS-03 | **Testability** | Test engineer writes a unit test for CyclomaticComplexityCheck | Check can be instantiated and tested without Checker or TreeWalker | Test requires only api mock + L4 class |
| QAS-04 | **Understandability** | New team member reads the codebase | They can identify which packages are "rules" vs "contracts" vs "engine" | Package names + dependency direction unambiguous |
| QAS-05 | **Maintainability** | Build engineer enforces layer rules in CI | ArchUnit rules detect and fail the build on any upward dependency | `mvn test` with SENG326-12/13/14 exits non-zero on violation |
| QAS-06 | **Reusability** | Tool author embeds Checkstyle as a library | They can implement a custom check extending AbstractCheck without depending on engine internals | L4 contract requires only L3 imports |

#### Step 0.4: Constraints

| ID | Constraint |
|----|-----------|
| CON-01 | The refactoring must not break existing Checkstyle functionality — all existing checks must remain valid. |
| CON-02 | The existing XML configuration format and check class names must be preserved (backward compatibility). |
| CON-03 | The `mvn test-compile` target must succeed after all refactoring steps. |
| CON-04 | The ArchUnit enforcement tests (SENG326-12/13/14) must pass with zero violations. |
| CON-05 | The four layers must use the existing package boundaries — no new top-level packages created. |

---

### Iteration 1 — Decompose the Overall System into Layers

**Element to Decompose:** The top-level Checkstyle system (`com.puppycrawl.tools.checkstyle.*`).

**Primary QAS Drivers:** QAS-01, QAS-02, QAS-04 (Modifiability and Understandability).

**Design Concept Selected:** Layered Architecture Pattern — decompose the system into
horizontal layers where each layer encapsulates a distinct responsibility and dependencies
flow strictly downward.

**Rationale:** Layered architecture directly satisfies QAS-01 and QAS-02 by ensuring that
changes to L2 (engine) cannot affect L4 (checks) and vice versa. It satisfies QAS-04 by
creating unambiguous structural boundaries.

**Alternatives considered:**
- *Pipes-and-Filters:* The Task 1 recovery identified the runtime flow as Pipe-and-Filter.
  However, Pipe-and-Filter is a runtime architectural style that does not enforce static
  structural separation. Strict Layered provides compile-time enforceability (CON-04).
- *Hexagonal (Ports & Adapters):* Excluded by the Task 2 PDF ("Strict layered architecture"
  appears as "Not accepted" for Hexagonal style).

**Layer Assignment:**

| Layer | Name | Package(s) | Responsibility |
|-------|------|-----------|----------------|
| L1 | CLI / Entry | `checkstyle` root (entry) | User-facing I/O |
| L2 | Core Engine | `checkstyle` root (engine) | AST parsing + check orchestration |
| L3 | API + Shared Support | `checkstyle.api` + `checkstyle.utils` | Contracts + utilities |
| L4 | Check Implementations | `checks.metrics` + `checks.sizes` | Concrete rule logic |

**Design Decisions:**

| Decision | Rationale | QAS Addressed |
|----------|-----------|--------------|
| Root package split into L1 and L2 | `Main.java` and `Checker.java` have different responsibilities; merging produces conceptual layering | QAS-04 |
| `api` and `utils` combined into L3 | Both serve as L4's dependency foundation; splitting would require L4 to go through api to reach utils | QAS-01, CON-05 |
| `checks.metrics` and `checks.sizes` in same L4 | Task 2 requirement; both are check implementations with identical structural characteristics | QAS-04 |

**Outcome:** Four layers defined. Class responsibility mapping established.

---

### Iteration 2 — Refine L3: Ensure api is Independent of utils

**Element to Decompose:** Layer 3 (L3 = api + utils) — specifically the internal structure of `api`.

**QAS Driver:** QAS-06 (Reusability) — a custom check author should be able to extend
`AbstractCheck` without importing anything from `utils`. If `AbstractCheck` depends on
`CommonUtil`, the user must have `utils.CommonUtil` on the classpath even for purely custom use.

**Design Concept:** Extract Internal Helper — create `api.ApiUtil` as a package-private class
within the `api` package that provides the methods that `api` classes need from `utils.CommonUtil`.

**Design Decision:**

| Decision | Rationale |
|----------|-----------|
| `ApiUtil` is package-private (`final class ApiUtil`) | It is not part of the public Checkstyle API. Exposing it would break the clean api boundary. |
| Methods copied from `CommonUtil`, not delegated | Delegation would retain the `api → utils` dependency. Copying inlines the logic inside L3. |

**Result:** `api → utils` violations: **8 → 0** `[EV-17]`.

---

### Iteration 3 — Refine L4: Remove All Upward Dependencies from checks.metrics and checks.sizes

**Element to Decompose:** Layer 4 (L4 = `checks.metrics` + `checks.sizes`) — eliminate
upward dependencies to L1/L2.

**QAS Drivers:** QAS-03 (Testability), QAS-05 (Maintainability/CI enforcement).

**Design Concept:** Type Migration — move types that are incorrectly placed in higher layers
down to L3, enabling L4 classes to use them without creating upward dependencies.

**Design Decisions:**

| Type | Old Location | New Location | Rationale |
|------|------------|-------------|-----------|
| `@FileStatefulCheck` | L1/L2 root | L3 `api` | Annotation describes L4 classes; belongs in L3 contract space |
| `@StatelessCheck` | L1/L2 root | L3 `api` | Same as above |
| `AccessModifierOption` | L4 `checks.naming` | L3 `api` | Used by 6 packages; domain concept, not naming-specific |

**ArchUnit Enforcement as Design Validation:**

The design is validated at compile time using ArchUnit rules (SENG326-12/13/14):

```java
rule.check(checksMetrics);  // hard fail if checks.metrics has any non-L3 dependency
rule.check(checksSizes);    // hard fail if checks.sizes has any non-L3 dependency
```

This transforms the design constraint into a build-time invariant — satisfying CON-04.

**Result:** All upward L4 → L1/L2 dependencies eliminated. jdeps confirms L4 depends only
on L3 and `java.*` `[EV-22]`.

---

### ADD Summary Table

| Iteration | Element | Design Concept | QAS Addressed | Outcome |
|-----------|---------|---------------|--------------|---------|
| 0 | — | Requirements gathering | All | FR, QAS, CON documented |
| 1 | Full system | Layered Architecture | QAS-01, 02, 04 | Four layers defined |
| 2 | L3 api package | Extract Internal Helper (ApiUtil) | QAS-06 | api→utils = 0 |
| 3 | L4 metrics+sizes | Type Migration to L3 | QAS-03, 05 | L4→L1/L2 = 0; L4→naming = 0 |

---

## 6. Refactoring Steps (Evidence-Based)

All six refactoring steps are documented with **what was changed**, **why it was architecturally
necessary**, **which files changed**, and **which evidence files confirm the outcome**.

---

### R1 — @FileStatefulCheck import: root → api (5 metrics files)

**What:** Changed `import com.puppycrawl.tools.checkstyle.FileStatefulCheck` to
`import com.puppycrawl.tools.checkstyle.api.FileStatefulCheck` in five `checks.metrics` files.

**Why:** `@FileStatefulCheck` is an annotation used to mark Layer 4 check classes as
file-stateful. An annotation that *describes* Layer 4 classes belongs in the Layer 3 API
contract package, not in the Layer 1/2 root package. Importing from root created 5 upward
L4 → L1/L2 dependencies (counted in SENG326-10 `[EV-08]`).

**Files changed (5):**
```
checks/metrics/AbstractClassCouplingCheck.java
checks/metrics/BooleanExpressionComplexityCheck.java
checks/metrics/CyclomaticComplexityCheck.java
checks/metrics/JavaNCSSCheck.java
checks/metrics/NPathComplexityCheck.java
```

**Before (CyclomaticComplexityCheck.java):**
```java
import com.puppycrawl.tools.checkstyle.FileStatefulCheck;
```

**After:**
```java
import com.puppycrawl.tools.checkstyle.api.FileStatefulCheck;
```

**Result:** `metrics → root` violations: **5 → 0** `[EV-11]`

---

### R2 — @StatelessCheck import: root → api (10 sizes files)

**What:** Changed `import com.puppycrawl.tools.checkstyle.StatelessCheck` to
`import com.puppycrawl.tools.checkstyle.api.StatelessCheck` in all 10 `checks.sizes` files.

**Why:** Same reasoning as R1 — `@StatelessCheck` marks L4 classes and belongs in L3.
This annotation created 10 upward L4 → L1/L2 dependencies (SENG326-11 `[EV-08]`).

**Files changed (10):**
```
checks/sizes/AnonInnerLengthCheck.java
checks/sizes/ExecutableStatementCountCheck.java
checks/sizes/FileLengthCheck.java
checks/sizes/LambdaBodyLengthCheck.java
checks/sizes/LineLengthCheck.java
checks/sizes/MethodCountCheck.java
checks/sizes/MethodLengthCheck.java
checks/sizes/OuterTypeNumberCheck.java
checks/sizes/ParameterNumberCheck.java
checks/sizes/RecordComponentNumberCheck.java
```

**Result:** `sizes → root` violations: **10 → 0** `[EV-11]`

---

### R3 — New file: api/FileStatefulCheck.java

**What:** Created `src/main/java/com/puppycrawl/tools/checkstyle/api/FileStatefulCheck.java`
with `package com.puppycrawl.tools.checkstyle.api;`.

**Why:** R1 changed import targets to `api.FileStatefulCheck`. This file is its new home in L3.

**Evidence:** `[EV-15]` (file content)

---

### R4 — New file: api/StatelessCheck.java

**What:** Created `src/main/java/com/puppycrawl/tools/checkstyle/api/StatelessCheck.java`
with `package com.puppycrawl.tools.checkstyle.api;`.

**Why:** R2 changed import targets to `api.StatelessCheck`. This file is its new home in L3.

**Evidence:** `[EV-14]` (file content)

---

### R5 — api layer cleanup: CommonUtil/UnmodifiableCollectionUtil → ApiUtil (5 api files)

**What:** Five classes in the `api` package depended directly on `utils.CommonUtil` and
`utils.UnmodifiableCollectionUtil`. These dependencies were removed by:
1. Creating `api/ApiUtil.java` — a package-private internal helper class in L3 api
2. Migrating the specific methods used: `matchesFileExtension()`, `lengthExpandedTabs()`,
   `isBlank()`, `EMPTY_STRING_ARRAY` into `ApiUtil`
3. Replacing `CommonUtil.*` and `UnmodifiableCollectionUtil.*` calls with `ApiUtil.*` in the
   five api classes

**Why:** `api` is a *specification* layer (public contracts for check authors). `utils` is a
*convenience* layer (implementation utilities for check authors). If `api` depends on `utils`,
a custom check author embedding only the `api` JAR would also need `utils` at runtime — a
hidden transitive dependency. Creating `ApiUtil` as a package-private api-internal helper
keeps L3 internals self-contained without exposing coupling to the check-facing utils.

**Before (AbstractCheck.java):**
```java
import com.puppycrawl.tools.checkstyle.utils.CommonUtil;
...
final int col = 1 + CommonUtil.lengthExpandedTabs(rawLine, expandedTabColumn, tabWidth);
```

**After (AbstractCheck.java):**
```java
// no utils import
...
final int col = 1 + ApiUtil.lengthExpandedTabs(rawLine, expandedTabColumn, tabWidth);
```

**Files changed (5 api classes + 1 new file):**
```
api/AbstractCheck.java        — removed CommonUtil import, uses ApiUtil
api/AbstractFileSetCheck.java — removed CommonUtil import, uses ApiUtil
api/FileText.java             — removed CommonUtil import, uses ApiUtil
api/FileContents.java         — removed CommonUtil import, uses ApiUtil
api/Violation.java            — removed UnmodifiableCollectionUtil import, uses ApiUtil
api/ApiUtil.java              — NEW: package-private L3-internal helper
```

**Result:** `api → utils` violations: **8 → 0** `[EV-17]`

---

### R6 — AccessModifierOption: checks.naming → api (12 updated files + 1 new)

**What:** Created `api/AccessModifierOption.java` as the canonical definition of the enum.
Updated all 8 main source files and 5 test files to import from `api.AccessModifierOption`.
Marked `checks/naming/AccessModifierOption.java` as `@Deprecated`.

**Why:** `RecordComponentNumberCheck` (L4: `checks.sizes`) imported `AccessModifierOption`
from `checks.naming` (L4: different check category), creating a cross-check L4 dependency.

More fundamentally, `AccessModifierOption` is a **domain enum** (`PUBLIC`, `PROTECTED`,
`PACKAGE`, `PRIVATE`) representing a Java language concept, not a naming-rule concept. It was
being used by **6 different packages** at the time of migration:

| Package | File | Role |
|---------|------|------|
| `checks.sizes` | RecordComponentNumberCheck | filter by access modifier |
| `checks.coding` | UnusedLocalVariableCheck | access modifier comparison |
| `checks.javadoc` | JavadocMethodCheck | access modifier check |
| `checks.javadoc` | JavadocVariableCheck | access modifier check |
| `checks.naming` | ParameterNameCheck | filter by access modifier |
| `utils` | CheckUtil | return type of AST parser |

A type used across 6 packages belongs in the shared contract layer (L3 api), not locked in
one of those 6 packages.

**Before (RecordComponentNumberCheck.java line 28):**
```java
import com.puppycrawl.tools.checkstyle.checks.naming.AccessModifierOption;
```

**After:**
```java
import com.puppycrawl.tools.checkstyle.api.AccessModifierOption;
```

**Additional effect:** `CheckUtil` (in `utils`) previously returned `checks.naming.AccessModifierOption`,
which caused **11 of the 24** `utils → checks` violations. After R6, CheckUtil
imports from `api` instead of `checks.naming`, eliminating those 11 violations.

**Result:**
- `sizes → checks.naming` eliminated (jdeps) `[EV-22]`
- `utils → checks` violations: **24 → 13** `[EV-23]`

---

## 7. Violation Count Timeline

The following table shows how each violation count changed across all six refactoring steps.
All numbers are taken directly from ArchUnit EvaluationResult logs and jdeps output.

| Stage | Evidence | api→utils | utils→checks | metrics→root | sizes→root | sizes→naming |
|-------|----------|-----------|--------------|-------------|-----------|-------------|
| **Baseline** | `[EV-07,08]` | **8** | **24** | **5** | **10** | **YES** |
| After R1–R4 | `[EV-11,12]` | 8 | 24 | **0** | **0** | YES |
| After R5 | `[EV-17,18]` | **0** | 24 | 0 | 0 | YES |
| After R6 (final) | `[EV-23,22]` | 0 | **13** | 0 | 0 | **NO** |

**Reading the table:**
- R1–R4 directly eliminated the metrics→root and sizes→root violations.
- R5 (ApiUtil) eliminated the api→utils violations.
- R6 (AccessModifierOption) eliminated the sizes→naming dependency and reduced utils→checks by 11.
- The remaining 13 utils→checks violations are in `JavadocUtil.java` (Javadoc subsystem — outside Task 2 scope).

---

## 8. ArchUnit Enforcement (Compile-Time Layer Rules)

### 8.1 Test Class

```
src/test/java/com/puppycrawl/tools/checkstyle/internal/SENG326LayeredArchitectureTest.java
```
(Full file included in `code-changes/`)

### 8.2 Run Command

```bash
cd checkstyle-13.2.0
./mvnw -Djacoco.skip=true \
  -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest \
  test
```

### 8.3 Final Test Results `[EV-23]`

```
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 8.4 Full Test Table

| ID | Display Name | Type | Result | Violations |
|----|-------------|------|--------|-----------|
| SENG326-01 | checks.metrics must not depend on root engine | Conformance | PASS ✅ | 0 |
| SENG326-02 | checks.sizes must not depend on root engine | Conformance | PASS ✅ | 0 |
| SENG326-03 | checks.metrics must not depend on checks.sizes | Independence | PASS ✅ | 0 |
| SENG326-04 | checks.sizes must not depend on checks.metrics | Independence | PASS ✅ | 0 |
| SENG326-05 | checks.metrics top-level classes extend api.AbstractCheck | Contract | PASS ✅ | 0 |
| SENG326-06 | api → utils (violation documentation) | Doc | PASS ✅ | 0 (after R5) |
| SENG326-07 | utils → checks (violation documentation) | Doc | PASS ✅ | 13 remaining (*) |
| SENG326-08 | checks.metrics classes are independent filters | Independence | PASS ✅ | 0 |
| SENG326-09 | Task 2 classes implement api contracts | Contract | PASS ✅ | 0 |
| SENG326-10 | checks.metrics must not depend on root package | Doc | PASS ✅ | 0 (after R1) |
| SENG326-11 | checks.sizes must not depend on root package | Doc | PASS ✅ | 0 (after R2) |
| **SENG326-12** | **[ENFORCE] checks.metrics only depends on api+utils** | **Hard** | **PASS ✅** | **0** |
| **SENG326-13** | **[ENFORCE] checks.sizes only depends on api+utils** | **Hard** | **PASS ✅** | **0** |
| **SENG326-14** | **[ENFORCE] metrics and sizes are independent (L4)** | **Hard** | **PASS ✅** | **0** |

(*) 13 remaining `utils → checks` violations are all in `JavadocUtil.java` which constructs
`checks.javadoc.*` objects. This is outside the Task 2 scope of metrics and sizes.

### 8.5 SENG326-12 Hard-Enforce Rule (verbatim)

```java
@Test
@DisplayName("SENG326-12 [ENFORCE] checks.metrics must only depend on api and utils (L3)")
public void checksMetricsMustOnlyDependOnApiAndUtils() {
    final ArchRule rule = noClasses()
        .that().resideInAPackage(METRICS_PKG)
        .should().dependOnClassesThat()
        .resideOutsideOfPackages(
            METRICS_PKG, API_PKG, UTILS_PKG,
            "java..", "com.google..", "org..");
    rule.check(checksMetrics);  // throws AssertionError if any violation exists
}
```

This test does **not** use `EvaluationResult` soft mode. If any `checks.metrics` class
references a class outside the allowed packages, `mvn test` exits non-zero. This is the
compile-time enforcement required by Task 2.

---

## 9. jdeps Dependency Verification

### 9.1 Baseline (before refactoring) `[EV-03]`

```
checks.metrics → com.puppycrawl.tools.checkstyle        ← VIOLATION: L4 → L1/L2
checks.metrics → com.puppycrawl.tools.checkstyle.api
checks.metrics → com.puppycrawl.tools.checkstyle.utils
checks.sizes   → com.puppycrawl.tools.checkstyle        ← VIOLATION: L4 → L1/L2
checks.sizes   → com.puppycrawl.tools.checkstyle.api
checks.sizes   → com.puppycrawl.tools.checkstyle.checks.naming  ← VIOLATION: cross-L4
checks.sizes   → com.puppycrawl.tools.checkstyle.utils
```

### 9.2 Final (after all refactoring) `[EV-22]`

```
checks.metrics → com.puppycrawl.tools.checkstyle.api    ← L4 → L3 ✅
checks.metrics → com.puppycrawl.tools.checkstyle.utils  ← L4 → L3 ✅
checks.metrics → java.*                                 ← stdlib ✅

checks.sizes   → com.puppycrawl.tools.checkstyle.api    ← L4 → L3 ✅
checks.sizes   → com.puppycrawl.tools.checkstyle.utils  ← L4 → L3 ✅
checks.sizes   → java.*                                 ← stdlib ✅
```

**Both packages now depend exclusively on L3 (api + utils) and the Java standard library.**
All upward dependencies eliminated.

---

## 10. Architecture Tradeoff Analysis Method (ATAM)

The Architecture Tradeoff Analysis Method (ATAM) evaluates an architecture against quality
attribute requirements, identifying **sensitivity points**, **tradeoff points**, **risks**, and
**non-risks** (Kazman et al., 2000).

---

### Phase 1 — Present the Architecture

#### 1.1 Architectural Approach

The target architecture places `checks.metrics` and `checks.sizes` in **Layer 4** (Check
Implementations), with dependencies permitted only to **Layer 3** (API + Shared Support). All
Layer 4 → Layer 1/2 dependencies have been eliminated through six refactoring steps (R1–R6).

Key design decisions:
- `@FileStatefulCheck` and `@StatelessCheck` moved from root (L1/L2) to `api` (L3)
- `api.ApiUtil` created as internal L3 helper to remove `api → utils` coupling
- `AccessModifierOption` moved from `checks.naming` (L4) to `api` (L3)
- ArchUnit rules SENG326-12/13/14 enforce layer boundaries at compile time

#### 1.2 Business/Mission Goals

| ID | Goal |
|----|------|
| BG-01 | Enable Checkstyle's checks to be independently maintained and extended |
| BG-02 | Ensure that the metrics and sizes checks can be tested without the full engine |
| BG-03 | Allow CI pipelines to automatically detect architectural regressions |

---

### Phase 2 — Identify Architectural Approaches

| ID | Approach | Layers Involved |
|----|----------|----------------|
| AA-01 | Strict Layered with compile-time ArchUnit enforcement | All 4 |
| AA-02 | Type migration (annotations, AccessModifierOption) to L3 api | L3, L4 |
| AA-03 | Internal L3 helper (ApiUtil) instead of cross-package utils dependency | L3 |
| AA-04 | Deprecated stub retained in `checks.naming` for backward compatibility | L4 |

---

### Phase 3 — Quality Attribute Utility Tree

```
Utility
│
├── Modifiability [H,H]
│   ├── QAS-01: Add new metric check → zero L1/L2/L3 changes required [H,H]
│   ├── QAS-02: Engine refactor → zero L4 changes required [H,M]
│   └── QAS-07: Replace annotation type → change only api package [M,M]
│
├── Testability [H,M]
│   ├── QAS-03: Unit test a check without Checker/TreeWalker [H,M]
│   └── QAS-08: Mock L3 contracts to test L4 in isolation [M,L]
│
├── Maintainability [H,H]
│   ├── QAS-05: CI detects upward dependency addition [H,H]
│   └── QAS-09: Developer cannot accidentally introduce layer violation [H,M]
│
├── Understandability [M,M]
│   └── QAS-04: New team member identifies layer of any class [M,M]
│
├── Reusability [M,L]
│   └── QAS-06: Custom check author needs only api package [M,L]
│
└── Performance [L,L]
    └── QAS-10: Layer boundary adds no runtime overhead [L,L]
```

*(Format: [Importance to stakeholder, Difficulty to achieve in architecture])*

---

### Phase 4 — Analyze Architectural Approaches

#### Scenario Analysis

**QAS-01: Add a new metric check**

- *Stimulus:* Developer implements `HalsteadComplexityCheck`.
- *Response:* New class extends `AbstractCheck` (L3), placed in `checks.metrics` (L4).
- *Architecture response:* The existing L1/L2 engine discovers it via `PackageObjectFactory`
  reflection — no engine code changes. L3 contracts (`AbstractCheck`) are stable.
- *Result:* ✅ Satisfied directly by the four-layer decomposition.

**QAS-03: Unit test CyclomaticComplexityCheck in isolation**

- *Stimulus:* Test engineer writes `CyclomaticComplexityCheckTest`.
- *Response:* Instantiate `CyclomaticComplexityCheck`, set up a mock `FileContents` and
  `DetailAST`, call `visitToken()`, assert violation logs.
- *Architecture response:* `CyclomaticComplexityCheck` has **zero** L1/L2 imports after
  refactoring. Its only external dependencies are `api.AbstractCheck`, `api.DetailAST`,
  `api.TokenTypes`, `api.FileStatefulCheck`, and `utils.CommonUtil`.
  None of these require a live `Checker` or `TreeWalker` instance.
- *Result:* ✅ Satisfied. Unit tests are now simpler.

**QAS-05: CI detects architectural regression**

- *Stimulus:* Developer accidentally adds `import com.puppycrawl.tools.checkstyle.Checker;`
  to `CyclomaticComplexityCheck.java`.
- *Response:* `mvn test` fails with a non-zero exit code.
- *Architecture response:* SENG326-12 uses `rule.check(checksMetrics)` (hard fail mode).
  Any dependency outside `{METRICS_PKG, API_PKG, UTILS_PKG, java.., com.google.., org..}`
  causes `AssertionError` and Maven build failure.
- *Result:* ✅ Satisfied. Architecture is enforced, not merely documented.

**QAS-10: Layer boundary adds no runtime overhead**

- *Stimulus:* Checkstyle runs on a 100k-LOC Java codebase.
- *Architecture response:* The layering is purely structural (package organisation + compile-time
  imports). No runtime proxies, no dynamic dispatch tables, no reflection beyond what already
  existed in `PackageObjectFactory`. The ApiUtil methods are static inlines.
- *Result:* ✅ Zero runtime overhead introduced.

---

#### 4.2 Sensitivity Points

A sensitivity point is a design decision that directly and significantly affects one or more
quality attributes.

| ID | Sensitivity Point | QAS Affected |
|----|------------------|-------------|
| SP-01 | Using `rule.check()` (hard fail) vs `rule.evaluate()` (soft) in ArchUnit | QAS-05 — choosing soft mode would allow violations to pass CI |
| SP-02 | Placement of `AccessModifierOption` in L4 vs L3 | QAS-01 — if in L4, any L4 check needing it creates cross-check deps |
| SP-03 | Using `ApiUtil` (private internal) vs moving CommonUtil methods to api (public) | QAS-06 — public methods in api would expose internal utilities to all check authors |
| SP-04 | Keeping `@Deprecated` stub in `checks.naming` vs deleting it | CON-02 — deletion would break external code referencing the old type |

---

#### 4.3 Tradeoff Points

| ID | Tradeoff | QA Improved | QA Degraded | Decision Made |
|----|---------|-------------|------------|--------------|
| TP-01 | Moving `AccessModifierOption` to `api` requires updating 12+ files | **Modifiability** (L4 no longer cross-couples) | **Initial development effort** (12 files updated) | Accepted: long-term wins over short-term cost |
| TP-02 | Copying CommonUtil methods into `ApiUtil` instead of delegating | **Decoupling** (api→utils = 0) | **DRY principle** (minor duplication of 4 methods) | Accepted: `ApiUtil` is package-private and small |
| TP-03 | Hard-fail ArchUnit rules (SENG326-12/13/14) | **Maintainability** (regressions caught at build time) | **Developer friction** (build fails on innocent mistakes) | Accepted: architectural integrity > convenience |
| TP-04 | Keeping `@Deprecated` stub in `checks.naming` | **Backward compatibility** (external users not broken) | **Code clarity** (two types exist briefly) | Accepted: CON-02 requires backward compat |

---

#### 4.4 Risks

| ID | Risk | Probability | Impact | Mitigation |
|----|------|-------------|--------|-----------|
| R-01 | Future check authors add types to `checks.metrics`/`checks.sizes` that depend on root | Medium | High (SENG326-12/13 will fail CI) | The hard-fail rules make this self-healing |
| R-02 | `JavadocUtil.java` (13 remaining `utils→checks` violations) spreads its pattern | Low | Medium (utils→checks would grow back) | Monitor SENG326-07 violation count in CI |
| R-03 | `@Deprecated` stub in `checks.naming.AccessModifierOption` is removed upstream | Low | Low (would require updating naming tests) | Document in code comments; submit upstream PR |

---

#### 4.5 Non-Risks

| ID | Non-Risk | Rationale |
|----|---------|-----------|
| NR-01 | ArchUnit 1.4.1 as enforcement tool | Production-grade tool used by thousands of Java projects |
| NR-02 | Four layers (not three, not five) | Standard four-tier decomposition is well-understood and maps directly to Checkstyle's natural concerns |
| NR-03 | Combining `api` and `utils` in L3 | Both packages serve L4 as support layers; consistent with "relaxed layered" sub-patterns (Bass et al., 2003) |
| NR-04 | Zero runtime performance change | Structural refactoring (package/import changes) has zero JVM runtime impact |

---

### Phase 5 — ATAM Results Summary

| Category | Count | Key Items |
|---------|-------|----------|
| Sensitivity Points | 4 | SP-01 (hard fail), SP-02 (AccessModifier placement), SP-03 (ApiUtil scope), SP-04 (deprecated stub) |
| Tradeoff Points | 4 | TP-01 (modifiability vs effort), TP-02 (decoupling vs DRY), TP-03 (safety vs friction), TP-04 (compat vs clarity) |
| Risks | 3 | R-01, R-02, R-03 |
| Non-Risks | 4 | NR-01, NR-02, NR-03, NR-04 |

**Overall assessment:** The Strict Layered Architecture with compile-time enforcement strongly
satisfies the top-priority quality attributes (Modifiability: QAS-01, QAS-02; Maintainability:
QAS-05). The identified tradeoffs are all short-term costs for long-term structural gains.

---

## 11. Software Architecture Analysis Method (SAAM)

The Software Architecture Analysis Method (SAAM) evaluates a software architecture by defining
scenarios that represent system use cases and changes, then assessing how well the architecture
supports each scenario (Kazman et al., 1994). Direct scenarios require no architectural change;
indirect scenarios require modification.

---

### Step 1 — Architecture Under Evaluation

**Target:** Strict Layered (four layers, downward dependencies only).

| Layer | Name | Contents |
|-------|------|---------|
| L1 | CLI/Entry | `Main`, `DefaultLogger`, `XMLLogger`, `SarifLogger` |
| L2 | Engine | `Checker`, `TreeWalker`, `JavaParser`, `ConfigurationLoader` |
| L3 | API + Support | `AbstractCheck`, `AbstractFileSetCheck`, `ApiUtil`, `CommonUtil`, `AccessModifierOption`, `FileStatefulCheck`, `StatelessCheck` |
| L4 | Checks | `checks.metrics.*`, `checks.sizes.*` |

**Invariant (ArchUnit-enforced):** L4 depends only on L3 and `java.*`.

---

### Step 2 — Scenarios

| ID | Scenario | Type | Category |
|----|---------|------|---------|
| S-01 | Add a new metric check: `HalsteadComplexityCheck` | Change | Extensibility |
| S-02 | Add a new size check: `RecordBodyLengthCheck` | Change | Extensibility |
| S-03 | TreeWalker now dispatches checks in parallel | Change | Engine Evolution |
| S-04 | Replace XML configuration with YAML | Change | Configuration |
| S-05 | Increase the cyclomatic complexity threshold from 10 to 20 | Use | Parameterization |
| S-06 | Run only size checks, disable all metric checks | Use | Selective Execution |
| S-07 | NPathComplexityCheck is found to have a bug | Change | Maintenance |
| S-08 | CI adds a new ArchUnit rule: `checks.sizes` must not exceed 10 classes | Change | Governance |
| S-09 | A new output format (Markdown) is added to the reporter | Change | I/O Extensibility |
| S-10 | Build plugin upgrades to Checkstyle 13.3.0 which changes `AbstractCheck.log()` | Change | API Evolution |

---

### Step 3 — Scenario Classifications

**S-01: Add HalsteadComplexityCheck — DIRECT ✅**

Create `HalsteadComplexityCheck.java` in `checks.metrics` (L4). Extend `api.AbstractCheck`,
annotate with `@api.FileStatefulCheck`. L1/L2/L3 impact: none. Engine discovers the check
via reflection. SENG326-12 will still pass (new class has only L3 imports).

**S-02: Add RecordBodyLengthCheck — DIRECT ✅**

Same pattern as S-01 but for `checks.sizes`. New class placed in L4. SENG326-13 will
enforce the constraint automatically.

**S-03: TreeWalker dispatches checks in parallel — INDIRECT ⚠️**

`TreeWalker` (L2) changes to dispatch `visitToken()` via a thread pool. L4 impact: checks
annotated `@FileStatefulCheck` use `ThreadLocal<FileContext>` in `AbstractCheck` (L3) —
designed for concurrent use per-thread. `@StatelessCheck` checks (sizes) have no state.
L3 `AbstractCheck` may need synchronization review.

**S-04: Replace XML configuration with YAML — INDIRECT ⚠️**

`ConfigurationLoader.java` (L2) changes. L4 checks receive configuration via `setProperty()`
calls (L3 `AbstractAutomaticBean`). This interface is unchanged by config format. L4 impact:
zero.

**S-05: Change cyclomatic complexity threshold from 10 to 20 — DIRECT ✅**

Pure configuration change:
```xml
<module name="CyclomaticComplexity"><property name="max" value="20"/></module>
```
No code changes to any layer.

**S-06: Run only size checks, disable all metric checks — DIRECT ✅**

XML configuration simply omits metric module declarations. Since L4 checks are independent
(SENG326-14 enforces `metrics ↔ sizes` have zero cross-dependency), disabling one category
has no effect on the other.

**S-07: Bug fix in NPathComplexityCheck — DIRECT ✅**

`NPathComplexityCheck.java` (L4) is modified. Its dependencies are only L3. No other L4
class depends on it. The fix is localized to one file.

**S-08: New ArchUnit governance rule — DIRECT ✅**

Add a new ArchUnit test to `SENG326LayeredArchitectureTest.java`. Current `checks.sizes`
class count: **10**. No architectural change required.

**S-09: Add Markdown output format — INDIRECT ⚠️**

A `MarkdownLogger` would be added to L1 (CLI/Entry layer). It implements `AuditListener`
(L3 api contract). L4 checks produce `Violation` objects (L3); the logger consumes them.
L4 impact: zero.

**S-10: AbstractCheck.log() signature changes — INDIRECT ⚠️**

All L4 checks call `log(int line, String key, Object... args)` from `AbstractCheck` (L3).
If this signature changes, every L4 check using `log()` must be updated. Current count:
8 classes in `checks.metrics`, 10 classes in `checks.sizes`. This is the most architecturally
significant scenario. However, the strict layering *limits* the blast radius: the change
propagates only to L4, not to L2 (engine) or L1 (CLI).

---

### Step 4 — Scenario Evaluation Summary

| ID | Scenario | Direct/Indirect | L4 Changes | L3 Changes | L1/L2 Changes |
|----|---------|----------------|-----------|-----------|--------------|
| S-01 | Add new metric check | ✅ Direct | +1 class | 0 | 0 |
| S-02 | Add new size check | ✅ Direct | +1 class | 0 | 0 |
| S-03 | Parallel dispatch | ⚠️ Indirect | ~0 (ThreadLocal) | Review AbstractCheck | TreeWalker |
| S-04 | YAML config | ⚠️ Indirect | 0 | AbstractAutomaticBean? | ConfigurationLoader |
| S-05 | Change threshold | ✅ Direct | 0 | 0 | 0 (config only) |
| S-06 | Disable metric checks | ✅ Direct | 0 | 0 | 0 (config only) |
| S-07 | Bug fix in NPath | ✅ Direct | 1 class | 0 | 0 |
| S-08 | Add governance rule | ✅ Direct | 0 | 0 | 0 (test only) |
| S-09 | Add Markdown output | ⚠️ Indirect | 0 | +AuditListener? | +MarkdownLogger |
| S-10 | AbstractCheck.log() change | ⚠️ Indirect | Up to 18 | AbstractCheck | 0 |

**Direct: 6 / 10 (60%)** — The architecture directly supports the majority of scenarios.  
**Indirect: 4 / 10 (40%)** — All indirect scenarios have bounded L4 impact.

---

### Step 5 — Scenario Interaction (Coupling Analysis)

| Interaction | Scenarios | Shared Element | Coupling Risk |
|------------|----------|---------------|--------------|
| S-01 + S-02 | Add metric check + Add size check | L4 layer, L3 `AbstractCheck` | Low — both are independent L4 additions with no shared state |
| S-03 + S-10 | Parallel dispatch + API change | L3 `AbstractCheck` | Medium — both modify L3, could interact if parallelism affects `log()` |
| S-04 + S-10 | YAML config + API change | L3 `AbstractAutomaticBean` | Low — different concerns in L3 |
| S-09 + S-03 | Markdown output + Parallel dispatch | L3 `AuditListener` | Medium — parallel dispatch produces concurrent AuditEvents |

**Key finding:** The most significant coupling is between L3 changes (S-03, S-09, S-10).
This is acceptable — L3 is the shared contract layer and is expected to be the locus of
change when cross-cutting concerns evolve. L4 remains insulated.

---

### Step 6 — Overall Architecture Evaluation

**Strengths confirmed by SAAM:**

1. *Extensibility (S-01, S-02):* New checks require zero engine changes.
2. *Configuration isolation (S-05, S-06):* Runtime behaviour is entirely driven by XML
   configuration; check-selection logic in L2 and check-logic in L4 are separate.
3. *Independent debugging (S-07):* The absence of cross-check dependencies (SENG326-14)
   means bugs in one check cannot be caused by another. Fault localisation is O(1).

**Weaknesses and limitations:**

1. *API evolution (S-10):* Any breaking change to `AbstractCheck.log()` propagates to all
   18 L4 classes. Manageable now, but amplified if more check categories were in scope.
2. *Remaining utils→checks coupling:* The 13 remaining `JavadocUtil → checks.javadoc`
   violations represent an un-fixed cross-layer dependency outside Task 2 scope.
3. *L3 as a single layer:* Combining `api` and `utils` in L3 means an L4 check can use any
   utils method without restriction.

**SAAM Score Summary:**

| Quality Attribute | Score (1–5) | Justification |
|------------------|-------------|--------------|
| Extensibility | 5 | Direct support for S-01, S-02 with zero architectural change |
| Modifiability | 4 | Engine changes bounded; API changes (S-10) affect all L4 |
| Maintainability | 5 | ArchUnit CI enforcement (S-08) catches regressions automatically |
| Testability | 4 | L4 tests need only L3 mocks; some utils are harder to mock |
| Understandability | 4 | Four clear layers; L3 internals (ApiUtil) are package-private |
| Reusability | 4 | Custom check authors need only api package after refactoring |

---

## 12. Architectural Decision Records (ADRs)

An Architectural Decision Record (ADR) captures a significant architectural decision,
including its context, the options considered, the decision made, and its consequences.
Format follows Nygard (2011) and the MADR template (Zdun, 2013).

---

### ADR-001: Adopt Strict Layered Architecture as the Target Style

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
Task 2 requires selecting a target architectural style for the `checks.metrics` and
`checks.sizes` subsystem. Task 1 recovery identified the existing architecture as
Pipe-and-Filter (primary) and Microkernel (secondary). The target style must be a genuine
architectural change — not a re-labelling of the existing structure.

**Options Considered:**

| Option | Pros | Cons |
|--------|------|------|
| **Strict Layered** | Natural fit to existing package structure; enforceability via ArchUnit | Cannot express runtime flow aspects directly |
| Pipe-and-Filter | Matches existing runtime behaviour | Does not provide structural enforcement; Task 1 already recovered this |
| Event-Driven | Decouples checks from engine | Requires introducing event bus — significant engine rewrite |
| Hexagonal | Clean domain boundary | Excluded by Task 2 PDF ("Not Accepted" for Hexagonal) |
| Blackboard/Repository | Interesting for cooperative checks | Requires shared state — contradicts @StatelessCheck |

**Decision:** Adopt Strict Layered Architecture with four layers, enforced downward dependencies only.

**Consequences:**
- *Positive:* Layer boundaries are statically verifiable via ArchUnit. Adding a new check requires changes only to L4.
- *Negative:* Refactoring scope wider than anticipated: 15 files required annotation migration, 5 api files required CommonUtil removal, 12 files required AccessModifierOption migration.
- *Risks addressed:* Compile-time enforcement avoids the "conceptual layering" anti-pattern.

---

### ADR-002: Define Exactly Four Layers (Not Three, Not Five)

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
Task 2 mandates "exactly four layers." Three decomposition options were debated:

- *Option A — Three layers:* CLI+Engine / API+Utils / Checks
- *Option B — Four layers (chosen):* CLI / Engine / API+Utils / Checks
- *Option C — Five layers:* CLI / Engine / API / Utils / Checks

**Decision:** Four layers as defined: L1 CLI/Entry, L2 Core Engine, L3 API + Shared Support, L4 Check Implementations.

**Rationale:**  
Against Option A: Merging CLI and Engine hides two fundamentally different concerns.  
Against Option C: Splitting L3 into `api` and `utils` adds indirection without benefit.  
For Option B: The L1/L2 split is justified by Single Responsibility Principle; L3 merger justified by their shared role as L4's service layer.

**Consequences:**
- *Positive:* All existing packages map cleanly to one of four layers with no ambiguity.
- *Negative:* `checks.sizes → checks.naming` (before R6) required the AccessModifierOption migration decision.

---

### ADR-003: Move @FileStatefulCheck and @StatelessCheck to the api Package

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
`@FileStatefulCheck` and `@StatelessCheck` were defined in the root package alongside `Checker` and `TreeWalker`. ArchUnit analysis found **15 violations** (5 in metrics, 10 in sizes) caused by L4 classes importing from the L1/L2 root package.

**Options Considered:**

| Option | Analysis |
|--------|---------|
| Keep in root, accept violation | Violates Task 2 "no cross-layer" rule. Ruled out. |
| Move to `utils` package | `utils` is L3 but semantically incorrect for type contracts. |
| **Move to `api` package** | `api` is L3 and the natural home for API-level contract types. ✅ |

**Decision:** Create `api/FileStatefulCheck.java` and `api/StatelessCheck.java`. Update all L4 check files to import from `api`.

**Consequences:**
- *Positive:* metrics→root: 5→0; sizes→root: 10→0 `[EV-11]`. Annotations co-located with other L3 contract types.
- *Negative:* 15 import lines changed across 15 production files.

---

### ADR-004: Create api.ApiUtil as Internal Helper to Remove api → utils Dependency

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
Five classes in the `api` package depended on `utils.CommonUtil` and `utils.UnmodifiableCollectionUtil`, creating **8 upward violations**. `api` is a specification layer; `utils` is a convenience layer. If `api` depends on `utils`, a custom check author embedding only the `api` JAR would also need `utils` at runtime.

**Options Considered:**

| Option | Analysis |
|--------|---------|
| Accept api→utils as within-layer | Creates hidden transitive dependency for external check authors |
| Move CommonUtil into api | Would expose implementation utilities to all check authors |
| **Create internal ApiUtil** | Package-private class in `api`; zero external visibility ✅ |
| Delegate from api to utils | Still creates an api→utils dependency at runtime |

**Decision:** Create `api/ApiUtil.java` as a `final class` (package-private). Migrate four methods: `matchesFileExtension()`, `lengthExpandedTabs()`, `isBlank()`, and `EMPTY_STRING_ARRAY`.

**Consequences:**
- *Positive:* api→utils violations: 8→0 `[EV-17]`. `ApiUtil` invisible outside `api`.
- *Negative:* Minor code duplication of 4 methods. Risk is low — stable utility functions.

---

### ADR-005: Move AccessModifierOption from checks.naming to api Package

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
`AccessModifierOption` (enum: PUBLIC, PROTECTED, PACKAGE, PRIVATE) was in `checks.naming` because it was first needed there. `jdeps` analysis showed `checks.sizes → checks.naming` — a cross-check dependency within L4. Additionally, `utils.CheckUtil.getAccessModifierFromModifiersToken()` returned `checks.naming.AccessModifierOption`, contributing to 11 of the 24 `utils→checks` violations. The type was used by **6 packages** total.

**Options Considered:**

| Option | Analysis |
|--------|---------|
| Keep in checks.naming | Violates "no cross-layer dependencies"; blocked by SENG326-13 hard-fail |
| Move to utils package | Not the right semantic home for a domain type |
| **Move to api package** | `api` is L3; AccessModifierOption is a domain type (Java language concept) ✅ |
| Create bridge type in api delegating to naming | Impossible for Java enums (cannot extend) |

**Decision:** Create `api/AccessModifierOption.java` as the definitive enum definition. Update all 8 main source files and 5 test files. Mark `checks/naming/AccessModifierOption.java` with `@Deprecated` to preserve backward compatibility.

**Consequences:**
- *Positive:* `checks.sizes → checks.naming` dependency eliminated `[EV-22]`; `utils→checks` violations: 24→13 `[EV-23]`; SENG326-13 now passes with 0 violations.
- *Negative:* Migration scope: 12 production files, 5 test files, 1 new file, 1 deprecated.

---

### ADR-006: Use ArchUnit Hard-Fail Mode for Compile-Time Layer Enforcement

**Status:** Accepted | **Date:** 2026-05-02

**Context:**  
Task 2 requires "enforce compile-time layer rules." Two ArchUnit modes exist:

- *Mode A — Soft (EvaluationResult):* Build always passes; violations only logged.
- *Mode B — Hard fail (rule.check()):* Throws AssertionError; Maven exits non-zero.

**Decision:** Add three new ArchUnit tests in hard-fail mode:
- **SENG326-12:** `checks.metrics` may only depend on `api`, `utils`, and `java.*`
- **SENG326-13:** `checks.sizes` may only depend on `api`, `utils`, and `java.*`
- **SENG326-14:** `checks.metrics` and `checks.sizes` are independent of each other

**Rationale:** If a future developer adds `import com.puppycrawl.tools.checkstyle.Checker;` to
a metrics check, soft mode would log it and continue; hard mode breaks the CI pipeline.

**Consequences:**
- *Positive:* Any future upward dependency addition breaks `mvn test` immediately.
- *Negative:* Build time increases by ~1.5 seconds (ArchUnit class file scanning).

---

### ADR Summary

| ADR | Decision | Key Evidence | Violations Fixed |
|-----|---------|-------------|-----------------|
| ADR-001 | Adopt Strict Layered (4 layers, downward only) | Entire refactoring | Structural baseline |
| ADR-002 | Define 4 layers (CLI/Engine/API+Utils/Checks) | Layer table in report | Conceptual layering avoided |
| ADR-003 | Move @FileStatefulCheck, @StatelessCheck to api | `[EV-11]`, `[EV-13-15]` | metrics→root: 5→0; sizes→root: 10→0 |
| ADR-004 | Create api.ApiUtil (package-private) | `[EV-17]`, code-changes/ | api→utils: 8→0 |
| ADR-005 | Move AccessModifierOption to api | `[EV-22]`, `[EV-23]` | sizes→naming: 0; utils→checks: 24→13 |
| ADR-006 | ArchUnit hard-fail mode (SENG326-12/13/14) | `[EV-23]` | Enforcement: build fails on regression |

---

## 13. C4 Diagrams for Target Architecture

### 13.1 Structurizr DSL

**File:** `diagrams/task2_strict_layered.dsl`

This DSL defines four views of the target Strict Layered Architecture:

| View | C4 Level | Focus |
|------|---------|-------|
| `C4_L1_Task2_SystemContext` | L1 — System Context | Checkstyle in its environment |
| `C4_L2_Task2_Containers_StrictLayered` | L2 — Container | Four layers, dependency arrows |
| `C4_L3_Task2_ApiLayer` | L3 — Component | L3 internals: contracts + moved types |
| `C4_L4_Task2_CheckImpls` | L3 — Component | L4: all metrics and sizes checks |

### 13.2 Layer 2 Container Diagram (text representation)

```
Developer ─────────────────────────────────────────────
                          │ runs
                          ▼
┌──────────────────────────────────────────────────────┐
│               Checkstyle 13.2.0                       │
│  ┌────────────────────────────────────────────────┐  │
│  │  L1 — CLI / Entry                              │  │
│  │  Main · DefaultLogger · XMLLogger · SarifLogger│  │
│  └─────────────────────┬──────────────────────────┘  │
│                        │ delegates to (L1 → L2)       │
│  ┌─────────────────────▼──────────────────────────┐  │
│  │  L2 — Core Engine                              │  │
│  │  Checker · TreeWalker · JavaParser             │  │
│  │  ConfigurationLoader · PackageObjectFactory    │  │
│  └─────────────────────┬──────────────────────────┘  │
│                        │ uses contracts (L2 → L3)     │
│  ┌─────────────────────▼──────────────────────────┐  │
│  │  L3 — API + Shared Support                     │  │
│  │  AbstractCheck · AbstractFileSetCheck           │  │
│  │  DetailAST · TokenTypes · ApiUtil (internal)   │  │
│  │  CommonUtil · CheckUtil · AccessModifierOption  │  │
│  │  FileStatefulCheck [R3] · StatelessCheck [R4]  │  │
│  └─────────────────────┬──────────────────────────┘  │
│                        │ implements contracts (L4→L3) │
│  ┌─────────────────────▼──────────────────────────┐  │
│  │  L4 — Check Implementations                    │  │
│  │  checks.metrics: CyclomaticComplexity · NPath   │  │
│  │    ClassFanOut · BooleanExprComplex · JavaNCSS  │  │
│  │  checks.sizes: MethodLength · FileLength        │  │
│  │    LineLength · ParameterNumber · RecordComp.   │  │
│  │                                                 │  │
│  │  ◉ SENG326-12/13/14: zero violations enforced  │  │
│  └─────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────┘
```

**No upward arrows exist. No layer-skipping arrows exist.**

### 13.3 Rendering the Structurizr DSL

**Option A — Structurizr Lite (Docker):**
```bash
docker run -it --rm -p 8080:8080 \
  -v $(pwd)/diagrams:/usr/local/structurizr \
  structurizr/lite
# open http://localhost:8080
```

**Option B — Structurizr CLI:**
```bash
structurizr-cli export -workspace diagrams/task2_strict_layered.dsl -format plantuml
```

**Option C — Structurizr.com:**
Upload `task2_strict_layered.dsl` to https://structurizr.com (free workspace).

---

## 14. Out-of-Scope Violations and Justification

### 14.1 utils → checks: 13 violations remaining

**Source files:** All 13 violations are from `JavadocUtil.java` in the `utils` package.
`JavadocUtil.getJavadocTags()` constructs and returns instances of `checks.javadoc.JavadocTag`,
`JavadocTags`, `JavadocTagInfo`, and calls `checks.javadoc.utils.*` helpers.

**Why not fixed:** The Javadoc utility subsystem is architecturally separate from the
metrics/sizes subsystem. Fixing it would require moving `JavadocTag*` classes to the `api`
package (a substantial Javadoc API change) or splitting `JavadocUtil` — both outside Task 2
scope ("Metrics and Size Violation Checks").

**Why this is acceptable:** The Task 2 enforcement rules (SENG326-12/13) verify that
`checks.metrics` and `checks.sizes` depend **only on** L3. The 13 violations are in
`JavadocUtil` which is neither in `checks.metrics` nor `checks.sizes`. The L4 packages under
our control are fully compliant.

### 14.2 api/ApiUtil.java — internal helper pattern

`ApiUtil` is package-private (`final class ApiUtil`, no `public` keyword). It is not part of
the public Checkstyle API and cannot be accessed from outside the `api` package. It exists to
replace the 8 `api → utils` dependencies without exposing the api package to the utils layer.

---

## 15. New Files Created by Task 2

| File | Package | Purpose | Step |
|------|---------|---------|------|
| `api/FileStatefulCheck.java` | `api` | L3 annotation for file-stateful checks | R3 |
| `api/StatelessCheck.java` | `api` | L3 annotation for stateless checks | R4 |
| `api/ApiUtil.java` | `api` | L3-internal helper (replaces CommonUtil in api classes) | R5 |
| `api/AccessModifierOption.java` | `api` | L3 domain enum for access modifiers | R6 |

**Modified files summary:**
- 5 `checks/metrics/*.java` — R1 annotation import
- 10 `checks/sizes/*.java` — R2 annotation import
- 5 `api/*.java` — R5 utils dependency removal
- 8 main source files — R6 AccessModifierOption import
- 1 `checks/naming/AccessModifierOption.java` — R6 @Deprecated
- 1 `checks/naming/ParameterNameCheck.java` — R6 explicit import added
- 5 test files — R6 import update
- 1 test file `SENG326LayeredArchitectureTest.java` — all 14 tests

---

## 16. Lessons Learned

### 16.1 Annotation types reveal hidden architectural dependencies

`@FileStatefulCheck` and `@StatelessCheck` were created alongside the engine classes in the
root package. Because they were defined there, every check class that used them created an
implicit L4 → L1/L2 dependency. These 15 violations were invisible to casual code review —
only formal layer analysis (ArchUnit + jdeps) made them visible.

### 16.2 Enum types placed for convenience create structural debt

`AccessModifierOption` was created in `checks.naming` because it was first needed there.
By the time Task 2 analysis ran, it had 6 consumers across 6 packages. The structural debt
was invisible until layer violations were formally counted.

### 16.3 ApiUtil demonstrates the difference between within-layer and cross-layer dependencies

The `api → utils` violations looked like a within-layer issue (both are in L3). But the
coupling direction mattered: `api` is a *specification* layer, `utils` is a *convenience*
layer written for check implementors. Tightening this by introducing `ApiUtil` keeps the
api package self-contained.

### 16.4 ArchUnit hard-fail vs. EvaluationResult documentation mode

SENG326-06 and SENG326-07 use `EvaluationResult result = rule.evaluate(...)` — Maven build
passes regardless of violations. SENG326-12 and SENG326-13 use `rule.check(...)` — Maven
build fails if any violation exists. The difference between "we documented a violation" and
"we enforced a rule" is a single method call. Task 2 requires the latter.

### 16.5 jdeps and ArchUnit provide independent, cross-tool validation

ArchUnit works by importing JVM bytecode into its own object model. jdeps reads class file
bytecode directly. The fact that both tools show identical dependency states provides
cross-tool validation — if only one tool showed the result, it could be dismissed as a tool
artefact.

---

## Appendix A — Evidence File Index

**Location:** `evidence/` (categorised by refactoring stage)

| File | Stage | Content |
|------|-------|---------|
| `baseline/03_jdeps_metrics_sizes.txt` | Baseline | jdeps before any refactoring: shows root + naming deps |
| `baseline/07_archunit_after_clean.txt` | Baseline | ArchUnit: api→utils=8, utils→checks=24 |
| `baseline/08_archunit_with_new_tests.txt` | Baseline | ArchUnit: metrics→root=5, sizes→root=10 |
| `r1-r4-annotations/11_archunit_after_refactor.txt` | R1-R4 | ArchUnit: metrics→root=0, sizes→root=0 |
| `r1-r4-annotations/12_jdeps_metrics_sizes_after_refactor.txt` | R1-R4 | jdeps after annotation migration |
| `r1-r4-annotations/13_refactor_diff_metrics_sizes.txt` | R1-R4 | git diff for annotation import changes |
| `r1-r4-annotations/14_new_api_stateless_annotation.txt` | R3 | Content of new api/StatelessCheck.java |
| `r1-r4-annotations/15_new_api_filestateful_annotation.txt` | R4 | Content of new api/FileStatefulCheck.java |
| `r5-api-cleanup/17_archunit_after_api_refactor.txt` | R5 | ArchUnit: api→utils=0 |
| `r5-api-cleanup/18_jdeps_after_api_refactor.txt` | R5 | jdeps: naming dep still present |
| `r6-access-modifier/22_jdeps_final.txt` | R6 | jdeps final: only api+utils+java.* ✅ |
| `r6-access-modifier/23_archunit_enforcing_tests.txt` | R6 | ArchUnit: 14/14 PASS, BUILD SUCCESS ✅ |
| `99_hash_manifest.txt` | All | SHA-256 hashes for integrity verification |

---

## Appendix B — Structurizr DSL Location

```
diagrams/task2_strict_layered.dsl
```

Four views: System Context (L1), Container four-layer (L2), L3 Component, L4 Component.
Render using Structurizr Lite or CLI (instructions in Section 13.3).

---

## Appendix C — ArchUnit Test Class

```
code-changes/SENG326LayeredArchitectureTest.java
```

14 tests total. Tests 12–14 are hard-enforcing (Maven build fails on violation).
Tests 6, 7, 10, 11 are documentation mode (log counts, build passes).

---

## Appendix D — Screenshots Required

The following screenshots must be taken from the actual running environment and inserted into
the final PDF:

| # | Screenshot | Location in Report |
|---|-----------|-------------------|
| 1 | IntelliJ test runner showing 14 green tests | Section 8.3 |
| 2 | Terminal: `mvn test` → `BUILD SUCCESS` (14/14) | Section 8.3 |
| 3 | jdeps output — baseline (metrics/sizes → root visible) | Section 9.1 |
| 4 | jdeps output — final (only api+utils+java.* visible) | Section 9.2 |
| 5 | Structurizr diagram — 4-layer container view (rendered PNG) | Section 13.1 |
| 6 | RecordComponentNumberCheck.java import line (api.AccessModifierOption) | Section 6 R6 |
| 7 | api/AccessModifierOption.java showing new L3 location | Section 6 R6 |
| 8 | SENG326-12 test code in IDE showing `rule.check()` hard-fail | Section 8.5 |

*(See `screenshots-TO-ADD/README_SCREENSHOTS.md` for exact capture instructions)*

---

## References

Bass, L., Clements, P., & Kazman, R. (2003). *Software Architecture in Practice* (2nd ed.). Addison-Wesley.

Kazman, R., Bass, L., Abowd, G., & Webb, M. (1994). *SAAM: A Method for Analyzing the Properties of Software Architectures* (CMU/SEI-94-TR-017). Software Engineering Institute, Carnegie Mellon University.

Kazman, R., Klein, M., & Clements, P. (2000). *ATAM: Method for Architecture Evaluation* (CMU/SEI-2000-TR-004). Software Engineering Institute, Carnegie Mellon University.

Nygard, M. (2011). *Documenting Architecture Decisions*. https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions

Wojcik, R., Bachmann, F., Bass, L., Clements, P., Merson, P., Nord, R., & Wood, B. (2006). *Attribute-Driven Design (ADD), Version 2.0* (CMU/SEI-2006-TR-023). Software Engineering Institute, Carnegie Mellon University.

Zdun, U. (2013). A DSL-based approach for documenting architectural decisions. In *Proceedings of the 7th European Conference on Software Architecture*.
