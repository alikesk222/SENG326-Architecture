# ADD — Attribute-Driven Design Method
## SENG 326 Task 2: Checkstyle metrics/sizes Strict Layered Refactoring

---

## Overview

The Attribute-Driven Design (ADD) method is a recursive architecture design process that
decomposes a system by selecting design concepts that satisfy the most architecturally
significant quality attribute requirements (Wojcik et al., 2006). ADD is applied here to the
Task 2 scope: refactoring `checks.metrics` and `checks.sizes` into a **Strict Layered
Architecture**.

ADD proceeds in iterations. Each iteration selects an element to decompose, identifies
quality attribute requirements, chooses a design concept, and assigns responsibilities.

---

## Iteration 0 — Establish Inputs

### Step 0.1: Design Purpose

The purpose of this design activity is **architectural refactoring** — not greenfield design.
The system (Checkstyle 13.2.0) already exists. The goal is to reorganise the
`checks.metrics` and `checks.sizes` subsystem to conform to a Strict Layered Architecture
target style, eliminating measured dependency violations found in Task 1 recovery.

### Step 0.2: Primary Functional Requirements

| ID | Requirement |
|----|------------|
| FR-01 | The system must analyse Java source files and report style violations. |
| FR-02 | Metric checks (cyclomatic complexity, NPath, fan-out, NCSS, Boolean expression complexity, class coupling) must be configurable and executable via XML configuration. |
| FR-03 | Size checks (method length, file length, line length, parameter count, record component count) must be configurable and executable. |
| FR-04 | Checks must be independently activatable — enabling one check must not force enabling another. |

### Step 0.3: Quality Attribute Scenarios (Architecturally Significant Requirements)

The following quality attribute scenarios (QAS) were identified as the primary drivers for the
strict layered target architecture.

| ID | Quality Attribute | Stimulus | Response | Measure |
|----|-------------------|---------|---------|---------|
| QAS-01 | **Modifiability** | A developer adds a new metric check (e.g., HalsteadComplexityCheck) | The check is implemented without modifying the engine (Checker, TreeWalker) or api contracts | Zero changes to L1/L2/L3; only L4 affected |
| QAS-02 | **Modifiability** | A developer changes how the engine dispatches checks | The change does not cascade into checks.metrics or checks.sizes | Zero changes to L4 |
| QAS-03 | **Testability** | A test engineer writes a unit test for CyclomaticComplexityCheck | The check can be instantiated and tested without the Checker or TreeWalker | Test requires only api mock + L4 class |
| QAS-04 | **Understandability** | A new team member reads the codebase | They can identify which packages are "rules" vs "contracts" vs "engine" | Package names + dependency direction unambiguous |
| QAS-05 | **Maintainability** | A build engineer enforces layer rules in CI | ArchUnit rules detect and fail the build on any upward dependency | `mvn test` with SENG326-12/13/14 exits non-zero on violation |
| QAS-06 | **Reusability** | A tool author embeds Checkstyle as a library | They can implement a custom check by extending AbstractCheck only, without depending on engine internals | L4 contract requires only L3 imports |

### Step 0.4: Constraints

| ID | Constraint |
|----|-----------|
| CON-01 | The refactoring must not break existing Checkstyle functionality — all existing checks must remain valid. |
| CON-02 | The existing XML configuration format and check class names must be preserved (backward compatibility). |
| CON-03 | The `mvn test-compile` target must succeed after all refactoring steps. |
| CON-04 | The ArchUnit enforcement tests (SENG326-12/13/14) must pass with zero violations. |
| CON-05 | The four layers must use the existing package boundaries — no new top-level packages created. |

---

## Iteration 1 — Decompose the Overall System into Layers

### Step 1.1: Element to Decompose

The top-level Checkstyle system (`com.puppycrawl.tools.checkstyle.*`).

### Step 1.2: Identify the Most Architecturally Significant QAS

Primary drivers for this iteration: **QAS-01, QAS-02, QAS-04** (Modifiability and
Understandability).

### Step 1.3: Design Concept Selected

**Layered Architecture Pattern** — decompose the system into horizontal layers where each
layer encapsulates a distinct responsibility and dependencies flow strictly downward.

**Rationale:** Layered architecture directly satisfies QAS-01 and QAS-02 by ensuring
that changes to L2 (engine) cannot affect L4 (checks) and vice versa. It satisfies
QAS-04 by creating unambiguous structural boundaries.

**Alternative considered: Pipes-and-Filters**
The Task 1 recovery identified the runtime flow as Pipe-and-Filter. However, Pipe-and-Filter
is a runtime architectural style that does not enforce static structural separation. Two checks
in the same "filter" stage could still have internal dependencies on engine classes.
Strict Layered provides compile-time enforceability (CON-04) which Pipe-and-Filter does not.

**Alternative considered: Hexagonal (Ports & Adapters)**
Hexagonal would place `checks.metrics` and `checks.sizes` as "adapters", with `api` as the
port boundary. However, this was excluded by the Task 2 PDF ("Strict layered architecture"
appears as "Not accepted" for Hexagonal style).

### Step 1.4: Layer Assignment

| Layer | Name | Package(s) | Responsibility |
|-------|------|-----------|----------------|
| L1 | CLI / Entry | `checkstyle` root (entry) | User-facing I/O |
| L2 | Core Engine | `checkstyle` root (engine) | AST parsing + check orchestration |
| L3 | API + Shared Support | `checkstyle.api` + `checkstyle.utils` | Contracts + utilities |
| L4 | Check Implementations | `checks.metrics` + `checks.sizes` | Concrete rule logic |

### Step 1.5: Design Decisions and Rationale

| Decision | Rationale | QAS Addressed |
|----------|-----------|--------------|
| Root package split into L1 (entry) and L2 (engine) | `Main.java` and `Checker.java` have different responsibilities; merging them produces conceptual layering | QAS-04 |
| `api` and `utils` combined into L3 | Both serve as L4's dependency foundation; splitting them would require L4 to go through api to reach utils, adding unnecessary indirection | QAS-01, CON-05 |
| `checks.metrics` and `checks.sizes` in same L4 | Task 2 compulsory requirement; both are check implementations with identical structural characteristics | QAS-04 |

### Step 1.6: Responsibilities per Instantiated Element

| Element | Responsibility |
|---------|---------------|
| `Main.java` (L1) | Parse CLI arguments (picocli), invoke Checker, format output |
| `Checker.java` (L2) | Iterate files, dispatch FileSetChecks, aggregate AuditEvents |
| `TreeWalker.java` (L2) | Parse Java → DetailAST, dispatch visitToken/leaveToken to checks |
| `AbstractCheck.java` (L3) | Define the check plugin contract: getDefaultTokens(), visitToken(), log() |
| `CommonUtil.java` / `ApiUtil.java` (L3) | Shared utilities; no check-specific logic |
| `CyclomaticComplexityCheck.java` (L4) | Count decision points; log violation when threshold exceeded |
| `MethodLengthCheck.java` (L4) | Count method lines; log violation when threshold exceeded |

---

## Iteration 2 — Refine L3: Ensure api is Independent of utils

### Step 2.1: Element to Decompose

Layer 3 (L3 = api + utils) — specifically the internal structure of `api`.

### Step 2.2: QAS Driver

**QAS-06** (Reusability) — a custom check author should be able to extend `AbstractCheck`
without importing anything from `utils`. If `AbstractCheck` depends on `CommonUtil`, the
user must have `utils.CommonUtil` on the classpath, even for purely custom use.

### Step 2.3: Design Concept

**Extract Internal Helper** — create `api.ApiUtil` as a package-private class within the
`api` package that provides the methods that `api` classes need from `utils.CommonUtil`.

### Step 2.4: Design Decision

| Decision | Rationale |
|----------|-----------|
| `ApiUtil` is package-private (`final class ApiUtil`) | It is not part of the public Checkstyle API. Exposing it would break the clean api boundary. |
| Methods copied from `CommonUtil`, not delegated | Delegation would retain the `api → utils` dependency. Copying inlines the logic inside L3. |

**Result:** `api → utils` violations: 8 → 0 (evidence `[EV-17]`).

---

## Iteration 3 — Refine L4: Remove All Upward Dependencies from checks.metrics and checks.sizes

### Step 3.1: Element to Decompose

Layer 4 (L4 = `checks.metrics` + `checks.sizes`) — eliminate upward dependencies to L1/L2.

### Step 3.2: QAS Drivers

**QAS-03** (Testability), **QAS-05** (Maintainability/CI enforcement).

### Step 3.3: Design Concept

**Type Migration** — move types that are incorrectly placed in higher layers down to L3,
enabling L4 classes to use them without creating upward dependencies.

### Step 3.4: Design Decisions

| Type | Old Location | New Location | Rationale |
|------|------------|-------------|-----------|
| `@FileStatefulCheck` | L1/L2 root | L3 `api` | This annotation describes L4 classes; it belongs in the L3 contract space |
| `@StatelessCheck` | L1/L2 root | L3 `api` | Same as above |
| `AccessModifierOption` | L4 `checks.naming` | L3 `api` | Used by 6 packages; domain concept, not naming-specific |

**Result:** All upward L4 → L1/L2 dependencies eliminated. jdeps confirms L4 depends only
on L3 and `java.*` (evidence `[EV-22]`).

### Step 3.5: ArchUnit Enforcement as Design Validation

The design is validated at compile time using ArchUnit rules (SENG326-12/13/14):

```java
rule.check(checksMetrics);  // hard fail if checks.metrics has any non-L3 dependency
rule.check(checksSizes);    // hard fail if checks.sizes has any non-L3 dependency
```

This transforms the design constraint into a build-time invariant — satisfying CON-04.

---

## ADD Summary Table

| Iteration | Element | Design Concept | QAS Addressed | Outcome |
|-----------|---------|---------------|--------------|---------|
| 1 | Full system | Layered Architecture | QAS-01, 02, 04 | Four layers defined |
| 2 | L3 api package | Extract Internal Helper (ApiUtil) | QAS-06 | api→utils = 0 |
| 3 | L4 metrics+sizes | Type Migration to L3 | QAS-03, 05 | L4→L1/L2 = 0; L4→naming = 0 |

---

## References

Wojcik, R., Bachmann, F., Bass, L., Clements, P., Merson, P., Nord, R., & Wood, B. (2006).
*Attribute-Driven Design (ADD), Version 2.0* (CMU/SEI-2006-TR-023). Software Engineering
Institute, Carnegie Mellon University.
