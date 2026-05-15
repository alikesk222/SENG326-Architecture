# ATAM — Architecture Tradeoff Analysis Method
## SENG 326 Task 2: Checkstyle metrics/sizes Strict Layered Architecture

---

## Overview

The Architecture Tradeoff Analysis Method (ATAM) evaluates an architecture against quality
attribute requirements, identifying **sensitivity points**, **tradeoff points**, **risks**, and
**non-risks** (Kazman et al., 2000). ATAM is applied here to the target Strict Layered
Architecture designed for the `checks.metrics` and `checks.sizes` subsystem of Checkstyle 13.2.0.

---

## Phase 1 — Present the Architecture

### 1.1 Architectural Approach

The target architecture places `checks.metrics` and `checks.sizes` in **Layer 4** (Check
Implementations), with dependencies permitted only to **Layer 3** (API + Shared Support). All
Layer 4 → Layer 1/2 dependencies have been eliminated through six refactoring steps (R1–R6).

Key design decisions:
- `@FileStatefulCheck` and `@StatelessCheck` moved from root (L1/L2) to `api` (L3)
- `api.ApiUtil` created as internal L3 helper to remove `api → utils` coupling
- `AccessModifierOption` moved from `checks.naming` (L4) to `api` (L3)
- ArchUnit rules SENG326-12/13/14 enforce layer boundaries at compile time

### 1.2 Business/Mission Goals

| ID | Goal |
|----|------|
| BG-01 | Enable Checkstyle's checks to be independently maintained and extended |
| BG-02 | Ensure that the metrics and sizes checks can be tested without the full engine |
| BG-03 | Allow CI pipelines to automatically detect architectural regressions |

---

## Phase 2 — Identify Architectural Approaches

| ID | Approach | Layers Involved |
|----|----------|----------------|
| AA-01 | Strict Layered with compile-time ArchUnit enforcement | All 4 |
| AA-02 | Type migration (annotations, AccessModifierOption) to L3 api | L3, L4 |
| AA-03 | Internal L3 helper (ApiUtil) instead of cross-package utils dependency | L3 |
| AA-04 | Deprecated stub retained in `checks.naming` for backward compatibility | L4 |

---

## Phase 3 — Generate Quality Attribute Utility Tree

The utility tree organises quality attributes into scenarios that drive architectural
decisions. **H** = High priority, **M** = Medium, **L** = Low (by importance to stakeholders
and architectural difficulty).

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

## Phase 4 — Analyze Architectural Approaches

### 4.1 Scenario Analysis

#### QAS-01: Add a new metric check

**Stimulus:** Developer implements `HalsteadComplexityCheck`.  
**Response:** New class extends `AbstractCheck` (L3), placed in `checks.metrics` (L4).  
**Architecture response:** The existing L1/L2 engine discovers it via `PackageObjectFactory`
reflection — no engine code changes. L3 contracts (`AbstractCheck`) are stable.  
**Result:** ✅ Satisfied directly by the four-layer decomposition.

---

#### QAS-03: Unit test CyclomaticComplexityCheck in isolation

**Stimulus:** Test engineer writes `CyclomaticComplexityCheckTest`.  
**Response:** Instantiate `CyclomaticComplexityCheck`, set up a mock `FileContents` and
`DetailAST`, call `visitToken()`, assert violation logs.  
**Architecture response:** `CyclomaticComplexityCheck` has **zero** L1/L2 imports after
refactoring. Its only external dependencies are:
- `api.AbstractCheck` → provides `log()` method
- `api.DetailAST`, `api.TokenTypes` → AST node types
- `api.FileStatefulCheck` → annotation (no runtime cost)
- `utils.CommonUtil` → utility functions  
None of these require a live `Checker` or `TreeWalker` instance.  
**Result:** ✅ Satisfied. Unit tests are now simpler.

---

#### QAS-05: CI detects architectural regression

**Stimulus:** Developer accidentally adds `import com.puppycrawl.tools.checkstyle.Checker;`
to `CyclomaticComplexityCheck.java`.  
**Response:** `mvn test` fails with a non-zero exit code.  
**Architecture response:** SENG326-12 uses `rule.check(checksMetrics)` (hard fail mode).
Any dependency outside `{METRICS_PKG, API_PKG, UTILS_PKG, java.., com.google.., org..}`
causes `AssertionError` and Maven build failure.  
**Result:** ✅ Satisfied. Architecture is enforced, not merely documented.

---

#### QAS-10: Layer boundary adds no runtime overhead

**Stimulus:** Checkstyle runs on a 100k-LOC Java codebase.  
**Response:** Processing time should not increase due to layering.  
**Architecture response:** The layering is purely structural (package organisation + compile-time
imports). No runtime proxies, no dynamic dispatch tables, no reflection beyond what already
existed in `PackageObjectFactory`. The ApiUtil methods are static inlines — identical
performance to CommonUtil.  
**Result:** ✅ Zero runtime overhead introduced.

---

### 4.2 Sensitivity Points

A sensitivity point is a design decision that directly and significantly affects one or more
quality attributes.

| ID | Sensitivity Point | QAS Affected |
|----|------------------|-------------|
| SP-01 | Using `rule.check()` (hard fail) vs `rule.evaluate()` (soft) in ArchUnit | QAS-05 (Maintainability) — choosing soft mode would allow violations to pass CI |
| SP-02 | Placement of `AccessModifierOption` in L4 vs L3 | QAS-01 (Modifiability) — if in L4, any L4 check needing it creates cross-check deps |
| SP-03 | Using `ApiUtil` (private internal) vs moving CommonUtil methods to api (public) | QAS-06 (Reusability) — public methods in api would expose internal utilities to all check authors |
| SP-04 | Keeping `@Deprecated` stub in `checks.naming` vs deleting it | CON-02 (Backward compatibility) — deletion would break external code referencing the old type |

---

### 4.3 Tradeoff Points

A tradeoff point is a design decision that positively affects one quality attribute and
negatively affects another.

| ID | Tradeoff | QA Improved | QA Degraded | Decision Made |
|----|---------|-------------|------------|--------------|
| TP-01 | Moving `AccessModifierOption` to `api` requires updating 12+ files | **Modifiability** (L4 no longer cross-couples) | **Initial development effort** (12 files updated) | Accepted: long-term wins over short-term cost |
| TP-02 | Copying CommonUtil methods into `ApiUtil` instead of delegating | **Decoupling** (api→utils = 0) | **DRY principle** (minor duplication of 4 methods) | Accepted: `ApiUtil` is package-private and small |
| TP-03 | Hard-fail ArchUnit rules (SENG326-12/13/14) | **Maintainability** (regressions caught at build time) | **Developer friction** (build fails on innocent mistakes) | Accepted: architectural integrity > convenience |
| TP-04 | Keeping `@Deprecated` stub in `checks.naming` | **Backward compatibility** (external users not broken) | **Code clarity** (two types exist briefly) | Accepted: CON-02 requires backward compat |

---

### 4.4 Risks

A risk is an architectural decision that may be problematic in future evolution.

| ID | Risk | Probability | Impact | Mitigation |
|----|------|-------------|--------|-----------|
| R-01 | Future check authors add types to `checks.metrics`/`checks.sizes` that depend on root | Medium | High (SENG326-12/13 will fail CI) | The hard-fail rules make this self-healing — the developer will see the failure and fix it |
| R-02 | `JavadocUtil.java` (13 remaining `utils→checks` violations) spreads its pattern to `utils.CheckUtil` | Low | Medium (utils→checks would grow back) | Monitor SENG326-07 violation count in CI |
| R-03 | `@Deprecated` stub in `checks.naming.AccessModifierOption` is removed by Checkstyle core team | Low | Low (would require our refactoring to also update naming tests) | Document in code comments; submit upstream PR |

---

### 4.5 Non-Risks

A non-risk is a design decision that is sound based on past experience with similar architectures.

| ID | Non-Risk | Rationale |
|----|---------|-----------|
| NR-01 | ArchUnit 1.4.1 as enforcement tool | ArchUnit is production-grade, used by thousands of Java projects for architectural enforcement. Its class-file-level analysis is tool-agnostic. |
| NR-02 | Four layers (not three, not five) | Standard four-tier decomposition (presentation, business, service, data) is well-understood and maps directly to Checkstyle's natural concerns. |
| NR-03 | Combining `api` and `utils` in L3 | Both packages serve L4 as support layers; their internal coupling is within-layer and acceptable. This is consistent with "relaxed layered" sub-patterns (Bass et al., 2003). |
| NR-04 | Zero runtime performance change | Structural refactoring (package/import changes) has zero JVM runtime impact — confirmed by prior benchmarking in Task 1 Part B. |

---

## Phase 5 — Results Summary

| Category | Count | Key Items |
|---------|-------|----------|
| Sensitivity Points | 4 | SP-01 (hard fail), SP-02 (AccessModifier placement), SP-03 (ApiUtil scope), SP-04 (deprecated stub) |
| Tradeoff Points | 4 | TP-01 (modifiability vs effort), TP-02 (decoupling vs DRY), TP-03 (safety vs friction), TP-04 (compat vs clarity) |
| Risks | 3 | R-01, R-02, R-03 |
| Non-Risks | 4 | NR-01, NR-02, NR-03, NR-04 |

**Overall assessment:** The Strict Layered Architecture with compile-time enforcement strongly
satisfies the top-priority quality attributes (Modifiability: QAS-01, QAS-02; Maintainability:
QAS-05). The identified tradeoffs are all short-term costs for long-term structural gains.
The remaining 13 `utils→checks` violations are contained to the Javadoc subsystem and
represent an isolated, pre-existing structural issue outside the Task 2 scope.

---

## References

Kazman, R., Klein, M., & Clements, P. (2000). *ATAM: Method for Architecture Evaluation*
(CMU/SEI-2000-TR-004). Software Engineering Institute, Carnegie Mellon University.

Bass, L., Clements, P., & Kazman, R. (2003). *Software Architecture in Practice* (2nd ed.).
Addison-Wesley.
