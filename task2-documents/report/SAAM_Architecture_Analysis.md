# SAAM — Software Architecture Analysis Method
## SENG 326 Task 2: Checkstyle metrics/sizes Strict Layered Architecture

---

## Overview

The Software Architecture Analysis Method (SAAM) evaluates a software architecture by
defining scenarios that represent system use cases and changes, then assessing how well the
architecture supports each scenario (Kazman et al., 1994). Scenarios that are directly
supported without architectural change are **direct**; those requiring modification are
**indirect**. Scenario interaction reveals coupling problems.

SAAM is applied here to the **target Strict Layered Architecture** for the `checks.metrics`
and `checks.sizes` subsystem of Checkstyle 13.2.0 after Task 2 refactoring.

---

## Step 1 — Describe the Architecture

### Architecture under evaluation

**Target:** Strict Layered (four layers, downward dependencies only).

| Layer | Name | Contents |
|-------|------|---------|
| L1 | CLI/Entry | `Main`, `DefaultLogger`, `XMLLogger`, `SarifLogger` |
| L2 | Engine | `Checker`, `TreeWalker`, `JavaParser`, `ConfigurationLoader` |
| L3 | API + Support | `AbstractCheck`, `AbstractFileSetCheck`, `ApiUtil`, `CommonUtil`, `AccessModifierOption`, `FileStatefulCheck`, `StatelessCheck` |
| L4 | Checks | `checks.metrics.*`, `checks.sizes.*` |

**Invariant (ArchUnit-enforced):** L4 depends only on L3 and `java.*`.
No L4 → L1/L2 dependencies. No L4 cross-category dependencies.

---

## Step 2 — Develop Scenarios

The following 10 scenarios cover both system functionality and anticipated changes to the
`checks.metrics` / `checks.sizes` subsystem.

| ID | Scenario | Type | Scenario Category |
|----|---------|------|------------------|
| S-01 | Add a new metric check: `HalsteadComplexityCheck` | Change | Extensibility |
| S-02 | Add a new size check: `RecordBodyLengthCheck` | Change | Extensibility |
| S-03 | Change the engine: TreeWalker now dispatches in parallel | Change | Engine Evolution |
| S-04 | Replace XML configuration with YAML configuration | Change | Configuration |
| S-05 | Increase the cyclomatic complexity threshold from 10 to 20 | Use | Parameterization |
| S-06 | Run only size checks, disable all metric checks | Use | Selective Execution |
| S-07 | An existing metric check (`NPathComplexityCheck`) is found to have a bug | Change | Maintenance |
| S-08 | A CI pipeline adds a new ArchUnit rule: `checks.sizes` must not exceed 10 classes | Change | Governance |
| S-09 | A new output format (Markdown) is added to the reporter | Change | I/O Extensibility |
| S-10 | A build plugin (Maven) upgrades to Checkstyle 13.3.0 which changes `AbstractCheck.log()` | Change | API Evolution |

---

## Step 3 — Classify Scenarios

### S-01: Add HalsteadComplexityCheck (DIRECT)

**Classification:** Direct — the architecture directly supports this without modification.

**Analysis:**
1. Create `HalsteadComplexityCheck.java` in `checks.metrics` (L4)
2. Extend `api.AbstractCheck` (L3 contract)
3. Implement `getDefaultTokens()`, `visitToken()`, `leaveToken()`
4. Annotate with `@api.FileStatefulCheck` (L3 annotation)
5. Register in XML config: `<module name="HalsteadComplexityCheck"/>`

**L4 impact:** 1 new class, 0 existing files changed.
**L1/L2/L3 impact:** None. Engine discovers the check via reflection.
**ArchUnit check:** SENG326-12 will still pass (new class has only L3 imports).

**Verdict:** ✅ Direct scenario — zero architectural change required.

---

### S-02: Add RecordBodyLengthCheck (DIRECT)

**Classification:** Direct.

**Analysis:** Same pattern as S-01 but for `checks.sizes`. New class extends
`api.AbstractCheck` or `api.AbstractFileSetCheck`. Placed in `checks.sizes` (L4). 
SENG326-13 will enforce the constraint automatically.

**Verdict:** ✅ Direct scenario.

---

### S-03: TreeWalker dispatches checks in parallel (INDIRECT)

**Classification:** Indirect — requires architectural assessment, but L4 changes are bounded.

**Analysis:**
- `TreeWalker` (L2) changes to dispatch `visitToken()` via a thread pool.
- Impact on L4: checks annotated `@FileStatefulCheck` (L3) must be examined for thread safety.
  `CyclomaticComplexityCheck`, `NPathComplexityCheck`, `BooleanExpressionComplexityCheck`,
  `JavaNCSSCheck`, `AbstractClassCouplingCheck` — all use `ThreadLocal<FileContext>` in
  `AbstractCheck` (L3). ThreadLocal is already designed for concurrent use per-thread.
- `@StatelessCheck` checks (sizes) have no state — fully thread-safe by design.

**L4 impact:** Potentially 0 changes (ThreadLocal already handles this).
**L3 impact:** `AbstractCheck` (L3) may need synchronization review.
**L1/L2 impact:** `TreeWalker.java` changes.

**Verdict:** ⚠️ Indirect — requires review of L3 `AbstractCheck`. L4 impact is bounded because
the `@FileStatefulCheck` / `@StatelessCheck` distinction (placed in L3) already signals
thread-safety intent. The strict layer boundary prevents this change from accidentally
propagating into L4.

---

### S-04: Replace XML configuration with YAML (INDIRECT)

**Classification:** Indirect.

**Analysis:**
- `ConfigurationLoader.java` (L2) currently reads XML via JAXB-style parsing.
- A YAML loader would change L2 only.
- L4 checks receive their configuration via `setProperty()` calls (defined in L3
  `AbstractAutomaticBean`). This interface is unchanged by the config format.

**L4 impact:** Zero — checks receive key-value property pairs regardless of config format.
**L2 impact:** `ConfigurationLoader` replacement or extension.
**L3 impact:** Possibly `AbstractAutomaticBean` signature extension.

**Verdict:** ⚠️ Indirect — L2 modification required. L4 is fully insulated by the layer boundary.

---

### S-05: Change cyclomatic complexity threshold from 10 to 20 (DIRECT)

**Classification:** Direct.

**Analysis:** This is a configuration change via XML:
```xml
<module name="CyclomaticComplexity">
  <property name="max" value="20"/>
</module>
```
No code changes to any layer.

**Verdict:** ✅ Direct scenario — handled entirely by configuration.

---

### S-06: Run only size checks, disable all metric checks (DIRECT)

**Classification:** Direct.

**Analysis:** XML configuration simply omits `<module name="CyclomaticComplexity"/>` etc.
`Checker` (L2) only instantiates what is declared in config. Since L4 checks are independent
(SENG326-14 enforces `metrics ↔ sizes` have zero cross-dependency), disabling one category
has no effect on the other.

**Verdict:** ✅ Direct scenario — supported by architecture's independence invariant.

---

### S-07: Bug fix in NPathComplexityCheck (DIRECT)

**Classification:** Direct.

**Analysis:**
- `NPathComplexityCheck.java` (L4) is modified.
- Its dependencies are only L3 (`api.AbstractCheck`, `api.FileStatefulCheck`,
  `api.DetailAST`, `api.TokenTypes`, `utils.CommonUtil`).
- No other L4 class depends on `NPathComplexityCheck` (SENG326-03 confirms
  `metrics ↔ sizes` independence; metrics are also independent of each other within L4).
- The fix is localized to one file.

**Verdict:** ✅ Direct scenario — strong layering enables isolated bug fixing.

---

### S-08: New ArchUnit rule: checks.sizes must not exceed 10 classes (DIRECT)

**Classification:** Direct.

**Analysis:** Add a new ArchUnit test to `SENG326LayeredArchitectureTest.java`:
```java
@Test
void checksSizesMustNotExceed10Classes() {
    assertThat(checksSizes.size()).isLessThanOrEqualTo(10);
}
```
Current `checks.sizes` class count: **10** (AnonInnerLength, ExecutableStatementCount,
FileLength, LambdaBodyLength, LineLength, MethodCount, MethodLength, OuterTypeNumber,
ParameterNumber, RecordComponentNumber).

This governance rule requires no architectural change — it monitors L4 without modifying it.

**Verdict:** ✅ Direct scenario.

---

### S-09: Add Markdown output format (INDIRECT)

**Classification:** Indirect.

**Analysis:**
- A `MarkdownLogger` would be added to L1 (CLI/Entry layer).
- It implements `AuditListener` (L3 api contract).
- L4 checks produce `Violation` objects (L3); the logger consumes them.
- No changes to L4.

**L4 impact:** Zero.
**L1 impact:** New `MarkdownLogger.java` class.
**L3 impact:** Possibly extend `AuditListener` if new event types needed.

**Verdict:** ⚠️ Indirect — L1 change, L3 potential extension. L4 fully insulated.

---

### S-10: AbstractCheck.log() signature changes in Checkstyle 13.3.0 (INDIRECT)

**Classification:** Indirect — the most architecturally significant scenario.

**Analysis:**
- All L4 checks call `log(int line, String key, Object... args)` from `AbstractCheck` (L3).
- If this signature changes (e.g., adds a severity parameter), every L4 check using `log()`
  must be updated.
- **Current count:** 8 classes in `checks.metrics`, 10 classes in `checks.sizes` — all
  inherit `log()` from `AbstractCheck`.

**L4 impact:** Up to 18 files if the signature is breaking.
**L3 impact:** `AbstractCheck.log()` changes.

**Verdict:** ⚠️ Indirect — this is the most impactful scenario. However, the strict layering
*limits* the blast radius: the change propagates only to L4, not to L2 (engine) or L1 (CLI).
In the original (pre-refactoring) architecture, a similar change could have cascaded
bidirectionally. The layer boundary caps the change at L4.

---

## Step 4 — Evaluate Individual Scenarios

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

## Step 5 — Reveal Scenario Interaction (Coupling Analysis)

Scenario interaction occurs when two scenarios affect the same architectural element — which
reveals coupling risk.

| Interaction | Scenarios | Shared Element | Coupling Risk |
|------------|----------|---------------|--------------|
| S-01 + S-02 | Add metric check + Add size check | L4 layer, L3 `AbstractCheck` | Low — both are independent L4 additions with no shared state |
| S-03 + S-10 | Parallel dispatch + API change | L3 `AbstractCheck` | Medium — both modify L3, could interact if parallelism affects `log()` |
| S-04 + S-10 | YAML config + API change | L3 `AbstractAutomaticBean` | Low — different concerns in L3 |
| S-09 + S-03 | Markdown output + Parallel dispatch | L3 `AuditListener` | Medium — parallel dispatch produces concurrent AuditEvents; listener must be thread-safe |

**Key finding:** The most significant coupling is between L3 changes (S-03, S-09, S-10).
This is acceptable in the strict layered model — L3 is the shared contract layer and is
expected to be the locus of change when cross-cutting concerns (threading, APIs) evolve.
L4 remains insulated.

---

## Step 6 — Overall Architecture Evaluation

### Strengths confirmed by SAAM

1. **Extensibility (S-01, S-02):** New checks require zero engine changes. The architecture
   supports organic growth of the check library without touching the processing core.

2. **Configuration isolation (S-05, S-06):** Runtime behaviour is entirely driven by XML
   configuration. The four-layer structure keeps check-selection logic in L2 and check-logic
   in L4, preventing accidental coupling.

3. **Independent debugging (S-07):** The absence of cross-check dependencies (SENG326-14)
   means bugs in one check cannot be caused by another check. Fault localisation is O(1).

### Weaknesses and limitations

1. **API evolution (S-10):** Any breaking change to `AbstractCheck.log()` or other L3
   interfaces propagates to all L4 classes. With 18 classes in `checks.metrics` + `checks.sizes`,
   this is manageable, but would be amplified if more check categories were in scope.

2. **Remaining utils→checks coupling (SAAM-W02):** The 13 remaining `JavadocUtil →
   checks.javadoc` violations represent an un-fixed cross-layer dependency outside the Task 2
   scope. If this pattern spreads, it would weaken the L3/L4 boundary globally.

3. **L3 as a single layer:** Combining `api` and `utils` in L3 means an L4 check can
   use any utils method without restriction. A future concern: check authors might use
   `CheckUtil.getAccessModifierFromModifiersToken()` in a way that is not intended. An
   inner-L3 visibility rule (e.g., "L4 may use CommonUtil but not CheckUtil") would
   require a more refined enforcement approach.

### SAAM Score Summary

| Quality Attribute | Score (1-5) | Justification |
|------------------|-------------|--------------|
| Extensibility | 5 | Direct support for S-01, S-02 with zero architectural change |
| Modifiability | 4 | Engine changes (S-03, S-04) bounded; API changes (S-10) affect all L4 |
| Maintainability | 5 | ArchUnit CI enforcement (S-08) catches regressions automatically |
| Testability | 4 | L4 tests need only L3 mocks; some utils are harder to mock |
| Understandability | 4 | Four clear layers; L3 internals (ApiUtil) are package-private |
| Reusability | 4 | Custom check authors need only api package after refactoring |

---

## References

Kazman, R., Bass, L., Abowd, G., & Webb, M. (1994). *SAAM: A Method for Analyzing the
Properties of Software Architectures* (CMU/SEI-94-TR-017). Software Engineering Institute,
Carnegie Mellon University.
