# SENG 326 Software Architecture Group Project
## Task 2: Target Architectural Style — Strict Layered Architecture
### Refactoring Checkstyle 13.2.0: Metrics and Size Violation Checks

---

> **Integrity Note:** Every violation count, dependency listing, and file reference in this
> report is sourced directly from the evidence files in `evidence/`. No numbers are estimated.
> Evidence file citations are given in the format `[EV-XX]` where XX is the evidence file number.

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
*extension mechanism* respectively. They do not describe the *structural responsibility
organisation* of the codebase.

The Strict Layered style was chosen for three reasons grounded in the recovered architecture:

**Reason 1 — Four natural responsibility zones already exist.**
Checkstyle's package structure already has four distinguishable concern levels visible in the
Task 1 package analysis (see Task 1 Step 2.1 evidence, repeated here):

| # | Package prefix | Responsibility |
|---|---------------|----------------|
| 1 | `checkstyle` root (entry classes) | CLI input/output |
| 2 | `checkstyle` root (engine classes) | File processing orchestration |
| 3 | `checkstyle.api` + `checkstyle.utils` | Abstract contracts + shared utilities |
| 4 | `checkstyle.checks.*` | Concrete rule implementations |

**Reason 2 — checks.metrics and checks.sizes are pure Layer 4 implementations.**
Every class in `checks.metrics` (8 files) and `checks.sizes` (10 files) extends either
`AbstractCheck` or `AbstractFileSetCheck` from the `api` package. They implement check logic and
call `log()` to report violations. They have no orchestration, no configuration loading, and no
output formatting — they are leaf-level implementations (Layer 4).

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
- L3 may depend on itself (within-layer) and L4 only if that represents a generic service needed by L4 classes; however, direct `utils → checks` upward arrows are violations.
- L1 and L2 may depend on lower layers; L4 may not depend on higher layers.

### 2.1 Why Exactly Four Layers (Not Three, Not Five)

**Why not merge L1+L2 (3 layers)?** `Main.java` (CLI argument parsing) and `Checker.java` (file
iteration, violation aggregation) have completely different responsibilities. Merging them hides
two fundamentally different concerns in one layer — this would be "conceptual layering."

**Why not merge L3+L4 (3 layers)?** Separating API contracts from their implementations is the
key boundary that enables the Microkernel plugin mechanism found in Task 1. If checks could
depend on each other freely (no L3 boundary), new checks could not be added independently.

**Why not split L3 into api+utils (5 layers)?** `api` and `utils` are both *service layers for
checks*. Splitting them would require all L4 checks to go through api to access utils, adding
unnecessary indirection not justified by the code structure.

---

## 3. Task 1 Recovered Architecture vs. Task 2 Target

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

## 4. Refactoring Steps (Evidence-Based)

All six refactoring steps are documented with **what was changed**, **why it was architecturally necessary**, **which files changed**, and **which evidence files confirm the outcome**.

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

**Why:** In a strict layered architecture, `api` and `utils` are both Layer 3, so `api → utils`
is within-layer and technically acceptable. However, `utils` was designed as a *check-facing*
utility layer, not an api-internal utility. The 8 specific dependencies were also pulling
`api` classes into a coupling with `utils.CommonUtil.EMPTY_STRING_ARRAY` and similar
implementation-detail constants. Creating `ApiUtil` as a package-private api-internal helper
is cleaner: L3 internals stay within L3 without exposing coupling to the check-facing utils.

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

**Before (CheckUtil.java — return type):**
```java
import com.puppycrawl.tools.checkstyle.checks.naming.AccessModifierOption;
...
public static AccessModifierOption getAccessModifierFromModifiersToken(DetailAST ast) {
```

**After (CheckUtil.java):**
```java
import com.puppycrawl.tools.checkstyle.api.AccessModifierOption;
...
public static AccessModifierOption getAccessModifierFromModifiersToken(DetailAST ast) {
```

**Additional effect:** `CheckUtil` (in `utils`) previously returned `checks.naming.AccessModifierOption`,
which caused **11 of the 24** `utils → checks` violations (SENG326-07). After R6, CheckUtil
imports from `api` instead of `checks.naming`, eliminating those 11 violations.

**Result:**
- `sizes → checks.naming` eliminated (jdeps) `[EV-22]`
- `utils → checks` violations: **24 → 13** `[EV-23]`

---

## 5. Violation Count Timeline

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

## 6. ArchUnit Enforcement (Compile-Time Layer Rules)

### 6.1 Test Class

```
src/test/java/com/puppycrawl/tools/checkstyle/internal/SENG326LayeredArchitectureTest.java
```
(Full file included in `code-changes/`)

### 6.2 Run Command

```bash
cd checkstyle-13.2.0
./mvnw -Djacoco.skip=true \
  -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest \
  test
```

### 6.3 Final Test Results `[EV-23]`

```
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 6.4 Full Test Table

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

### 6.5 SENG326-12 Hard-Enforce Rule (verbatim)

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

## 7. jdeps Dependency Verification

### 7.1 Baseline (before refactoring) `[EV-03]`

```
checks.metrics → com.puppycrawl.tools.checkstyle        ← VIOLATION: L4 → L1/L2
checks.metrics → com.puppycrawl.tools.checkstyle.api
checks.metrics → com.puppycrawl.tools.checkstyle.utils
checks.sizes   → com.puppycrawl.tools.checkstyle        ← VIOLATION: L4 → L1/L2
checks.sizes   → com.puppycrawl.tools.checkstyle.api
checks.sizes   → com.puppycrawl.tools.checkstyle.checks.naming  ← VIOLATION: cross-L4
checks.sizes   → com.puppycrawl.tools.checkstyle.utils
```

### 7.2 Final (after all refactoring) `[EV-22]`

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

## 8. C4 Diagrams for Target Architecture

### 8.1 Structurizr DSL

**File:** `diagrams/task2_strict_layered.dsl`

This DSL defines four views of the target Strict Layered Architecture:

| View | C4 Level | Focus |
|------|---------|-------|
| `C4_L1_Task2_SystemContext` | L1 — System Context | Checkstyle in its environment |
| `C4_L2_Task2_Containers_StrictLayered` | L2 — Container | Four layers, dependency arrows |
| `C4_L3_Task2_ApiLayer` | L3 — Component | L3 internals: contracts + moved types |
| `C4_L4_Task2_CheckImpls` | L3 — Component | L4: all metrics and sizes checks |

### 8.2 Layer 2 Container Diagram (text representation)

```
Developer ──────────────────────────────────────────────────────────
                              │ runs
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│                        Checkstyle 13.2.0                             │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │  L1 — CLI / Entry                                            │   │
│  │  Main.java · DefaultLogger · XMLLogger · SarifLogger         │   │
│  └──────────────────────┬───────────────────────────────────────┘   │
│                         │ delegates to (L1 → L2)                     │
│  ┌──────────────────────▼───────────────────────────────────────┐   │
│  │  L2 — Core Engine                                            │   │
│  │  Checker · TreeWalker · JavaParser · ConfigurationLoader     │   │
│  └──────────────────────┬───────────────────────────────────────┘   │
│                         │ uses contracts (L2 → L3)                   │
│  ┌──────────────────────▼───────────────────────────────────────┐   │
│  │  L3 — API + Shared Support                                   │   │
│  │  AbstractCheck · AbstractFileSetCheck · DetailAST            │   │
│  │  ApiUtil (internal) · CommonUtil · CheckUtil                 │   │
│  │  AccessModifierOption [R6] · FileStatefulCheck [R3]         │   │
│  │  StatelessCheck [R4]                                         │   │
│  └──────────────────────┬───────────────────────────────────────┘   │
│                         │ implements contracts (L4 → L3) ✅          │
│  ┌──────────────────────▼───────────────────────────────────────┐   │
│  │  L4 — Check Implementations                                  │   │
│  │  checks.metrics: CyclomaticComplexity · NPath · ClassFanOut  │   │
│  │                  BooleanExpressionComplexity · JavaNCSS      │   │
│  │  checks.sizes:   MethodLength · FileLength · LineLength      │   │
│  │                  ParameterNumber · RecordComponentNumber      │   │
│  │                                                              │   │
│  │  ◉ SENG326-12/13/14: zero violations enforced               │   │
│  └──────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

**No upward arrows exist. No layer-skipping arrows exist.**

### 8.3 Rendering the Structurizr DSL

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
# renders all four views as PlantUML, then convert to PNG
```

**Option C — Structurizr.com:**
Upload `task2_strict_layered.dsl` to https://structurizr.com (free workspace).

---

## 9. Out-of-Scope Violations and Justification

### 9.1 utils → checks: 13 violations remaining

**Source files:** All 13 violations are from `JavadocUtil.java` in the `utils` package.
Specifically, `JavadocUtil.getJavadocTags()` constructs and returns instances of
`checks.javadoc.JavadocTag`, `JavadocTags`, `JavadocTagInfo`, and calls
`checks.javadoc.utils.*` helpers.

**Why not fixed:** The Javadoc utility subsystem is architecturally separate from the
metrics/sizes subsystem. Fixing it would require either:
- Moving `JavadocTag*` classes to the `api` package (a substantial Javadoc API change), or
- Splitting `JavadocUtil` into a check-facing and an api-facing part

Both changes are outside the Task 2 scope ("Metrics and Size Violation Checks").

**Justification in terms of the strict layer rule:**
The Task 2 enforcement rules (SENG326-12/13) verify that `checks.metrics` and `checks.sizes`
depend **only on** L3. These 13 violations are in `JavadocUtil` which is neither in
`checks.metrics` nor `checks.sizes`. The L4 packages under our control are fully compliant.

### 9.2 api/ApiUtil.java — internal helper pattern

`ApiUtil` is package-private (`final class ApiUtil`, no `public` keyword). It is not part of
the public Checkstyle API and cannot be accessed from outside the `api` package. This is
intentional: it is an internal implementation detail of L3, not a shared utility offered to L4.
It exists to replace the 8 `api → utils` dependencies without exposing the api package to the
utils layer.

---

## 10. New Files Created by Task 2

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

## 11. Lessons Learned

### 11.1 Annotation types reveal hidden architectural dependencies

`@FileStatefulCheck` and `@StatelessCheck` were created alongside the engine classes in the
root package. Because they were defined there, every check class that used them created an
implicit L4 → L1/L2 dependency. These 15 violations (5+10) were invisible to casual code
review — only formal layer analysis (ArchUnit + jdeps) made them visible. Moving annotations
to the `api` package is not cosmetic: it cuts a real dependency chain.

### 11.2 Enum types placed for convenience create structural debt

`AccessModifierOption` was created in `checks.naming` because it was first needed there. By
the time Task 2 analysis ran, it had 6 consumers across 6 packages. The structural debt was
invisible until layer violations were formally counted. Moving it to `api` is a correction of
the original placement decision.

### 11.3 ApiUtil demonstrates the difference between within-layer and cross-layer dependencies

The `api → utils` violations looked like a within-layer issue (both are in L3). But the
coupling direction mattered: `api` is a *specification* layer, `utils` is a *convenience*
layer written for check implementors. Tightening this by introducing `ApiUtil` keeps the
api package self-contained — it can evolve without depending on what the `utils` package
provides.

### 11.4 ArchUnit hard-fail vs. EvaluationResult documentation mode

SENG326-06 and SENG326-07 use `EvaluationResult result = rule.evaluate(...)` — Maven build
passes regardless of violations. SENG326-12 and SENG326-13 use `rule.check(...)` — Maven
build fails if any violation exists. The difference between "we documented a violation" and
"we enforced a rule" is a single method call. Task 2 requires the latter.

### 11.5 jdeps and ArchUnit provide independent, tool-agnostic confirmation

ArchUnit works by importing JVM bytecode into its own object model and evaluating rules.
jdeps is a standard JDK tool that reads class file bytecode directly and outputs package-level
dependency edges. The fact that both tools show identical dependency states (same packages
appearing or disappearing) provides cross-tool validation. If only one tool showed the result,
it could be dismissed as a tool artefact.

---

## Appendix A — Evidence File Index

**Location:** `evidence/` (categorised by refactoring stage)

| File | Stage | Content |
|------|-------|---------|
| `baseline/03_jdeps_metrics_sizes.txt` | Baseline | jdeps before any refactoring: shows root + naming deps |
| `baseline/07_archunit_after_clean.txt` | Baseline | ArchUnit: api→utils=8, utils→checks=24 |
| `baseline/08_archunit_with_new_tests.txt` | Baseline | ArchUnit with SENG326-10/11: metrics→root=5, sizes→root=10 |
| `r1-r4-annotations/10_test_compile_after_refactor.txt` | R1-R4 | Compile: BUILD SUCCESS after annotation migration |
| `r1-r4-annotations/11_archunit_after_refactor.txt` | R1-R4 | ArchUnit: metrics→root=0, sizes→root=0 |
| `r1-r4-annotations/12_jdeps_metrics_sizes_after_refactor.txt` | R1-R4 | jdeps: root dep still present (R5 needed) |
| `r1-r4-annotations/13_refactor_diff_metrics_sizes.txt` | R1-R4 | git diff for annotation import changes |
| `r1-r4-annotations/14_new_api_stateless_annotation.txt` | R3 | Content of new api/StatelessCheck.java |
| `r1-r4-annotations/15_new_api_filestateful_annotation.txt` | R4 | Content of new api/FileStatefulCheck.java |
| `r5-api-cleanup/16_test_compile_after_api_refactor.txt` | R5 | Compile: BUILD SUCCESS after ApiUtil |
| `r5-api-cleanup/17_archunit_after_api_refactor.txt` | R5 | ArchUnit: api→utils=0 |
| `r5-api-cleanup/18_jdeps_after_api_refactor.txt` | R5 | jdeps: naming dep still present (R6 needed) |
| `r6-access-modifier/19_access_modifier_migration_diff.txt` | R6 | git diff --stat for AccessModifierOption migration |
| `r6-access-modifier/22_jdeps_final.txt` | R6 | jdeps final: only api+utils+java.* |
| `r6-access-modifier/23_archunit_enforcing_tests.txt` | R6 | ArchUnit: 14/14 PASS, SENG326-12/13/14 enforced |
| `99_hash_manifest.txt` | All | SHA-256 hashes for integrity verification |

---

## Appendix B — Structurizr DSL Location

```
diagrams/task2_strict_layered.dsl
```

Four views: System Context (L1), Container four-layer (L2), L3 Component, L4 Component.
Render using Structurizr Lite or CLI (instructions in Section 8.3).

---

## Appendix C — ArchUnit Test Class

```
code-changes/SENG326LayeredArchitectureTest.java
```

14 tests total. Tests 12–14 are hard-enforcing (Maven build fails on violation).
Tests 6, 7, 10, 11 are documentation mode (log counts, build passes).

---

## Appendix D — Screenshots Required (add manually)

See `screenshots-TO-ADD/` folder for a list of screenshots to capture and insert into the
final report. These must be taken from the actual running environment.

*(See README in screenshots-TO-ADD/ for exact instructions)*
