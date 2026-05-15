# ADR — Architectural Decision Records
## SENG 326 Task 2: Checkstyle metrics/sizes Strict Layered Architecture

---

An Architectural Decision Record (ADR) captures a significant architectural decision,
including its context, the options considered, the decision made, and its consequences.
Format follows Nygard (2011) and the MADR template (Zdun, 2013).

---

## ADR-001: Adopt Strict Layered Architecture as the Target Style

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

Task 2 requires selecting one of six possible target architectural styles for the
`checks.metrics` and `checks.sizes` subsystem of Checkstyle 13.2.0. The available styles are:
Strict Layered, SOA (Orchestration), SOA (Message Bus), Event-Driven, Blackboard/Repository,
Pipe-and-Filter, and Hexagonal.

Task 1 recovery identified the existing architecture as Pipe-and-Filter (primary) and
Microkernel (secondary). The target style must be a genuine architectural change — not a
re-labelling of the existing structure.

Quality attributes prioritised by the team: **Modifiability**, **Testability**,
**Maintainability** (enforceability in CI).

### Options Considered

| Option | Pros | Cons |
|--------|------|------|
| **Strict Layered** | Natural fit to existing package structure; enforceability via ArchUnit; direct support for independent check extensibility | Cannot express runtime flow aspects directly |
| Pipe-and-Filter | Matches existing runtime behaviour | Does not provide structural enforcement; Task 1 already recovered this |
| Event-Driven | Decouples checks from engine | Requires introducing event bus — significant engine rewrite; overkill for metrics/sizes |
| Hexagonal | Clean domain boundary | Strictly excluded by Task 2 PDF ("Strict layered architecture" is in Hexagonal's Not Accepted list) |
| Blackboard/Repository | Interesting for cooperative checks | Requires shared state — contradicts @StatelessCheck; not natural for metrics/sizes |

### Decision

Adopt **Strict Layered Architecture** with four layers, enforced downward dependencies only.

### Consequences

**Positive:**
- Layer boundaries are statically verifiable via ArchUnit (compile-time enforcement).
- Adding a new check requires changes only to L4 — no engine or API modification.
- The architecture is understandable from package names alone.

**Negative:**
- The refactoring scope is wider than anticipated: 15 files required annotation migration
  (R1, R2), 5 api files required CommonUtil removal (R5), 12 files required
  AccessModifierOption migration (R6).
- The ArchUnit enforcement may slow individual developer builds by ~1.5 seconds.

**Risks addressed:** By choosing compile-time enforcement over documentation-only layering,
the decision avoids the "conceptual layering" anti-pattern explicitly prohibited by Task 2.

---

## ADR-002: Define Exactly Four Layers (Not Three, Not Five)

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

The Task 2 requirement mandates "exactly four layers." The team must determine what those four
layers are and how to map existing Checkstyle packages to them.

Three decomposition options were debated:

**Option A — Three layers:** CLI+Engine / API+Utils / Checks  
**Option B — Four layers (chosen):** CLI / Engine / API+Utils / Checks  
**Option C — Five layers:** CLI / Engine / API / Utils / Checks

### Decision

**Four layers** as defined:
- L1: CLI/Entry (`Main`, loggers)
- L2: Core Engine (`Checker`, `TreeWalker`, `JavaParser`, `ConfigurationLoader`)
- L3: API + Shared Support (`api.*`, `utils.*`)
- L4: Check Implementations (`checks.metrics.*`, `checks.sizes.*`)

### Rationale

**Against Option A (three layers):**  
Merging CLI and Engine into one layer hides two fundamentally different concerns: user I/O
(formatting, output) versus processing orchestration (AST traversal, check dispatch). This
produces "conceptual layering" — a violation of the Task 2 compulsory requirement.

**Against Option C (five layers):**  
Splitting L3 into `api` and `utils` would require L4 checks to access `utils` only through
`api` indirections. There is no justification in the Checkstyle design for this: both `api`
and `utils` are L4's service layer. Splitting them adds indirection without benefit and would
require additional adapter code.

**For Option B (four layers):**  
The L1/L2 split is justified by the Single Responsibility Principle: L1 handles external
I/O concerns; L2 handles internal processing concerns. The L3 merger of `api` and `utils`
is justified by their shared role as "what L4 depends on."

### Consequences

**Positive:**
- All existing packages map cleanly to one of four layers with no ambiguity.
- The four-layer decomposition satisfies Task 2's compulsory requirement.

**Negative:**
- `checks.sizes → checks.naming` (before R6) is within L4 but still a cross-check coupling.
  This required the `AccessModifierOption` migration decision (see ADR-005).

---

## ADR-003: Move @FileStatefulCheck and @StatelessCheck to the api Package

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

`@FileStatefulCheck` and `@StatelessCheck` are annotation types defined in the root package
(`com.puppycrawl.tools.checkstyle`) — the same package as `Checker`, `TreeWalker`, and
`Main`. These annotations are used exclusively on L4 check classes (`checks.metrics`,
`checks.sizes`, and other check packages).

ArchUnit analysis (SENG326-10, SENG326-11) found **15 violations** (5 in metrics, 10 in
sizes) caused by L4 classes importing these annotations from the L1/L2 root package.

### Options Considered

| Option | Analysis |
|--------|---------|
| Keep in root, accept violation | Violates Task 2 "no cross-layer" rule. Ruled out. |
| Move to `utils` package | `utils` is L3; moving there would fix the upward dep but `utils` is for utilities, not type contracts. Semantically incorrect. |
| **Move to `api` package** | `api` is L3 and is the natural home for API-level contract types. Semantically correct. |

### Decision

Create `api/FileStatefulCheck.java` and `api/StatelessCheck.java`. Update all L4 check files
to import from `api` instead of root.

### Consequences

**Positive:**
- metrics → root violations: 5 → **0** `[EV-11]`
- sizes → root violations: 10 → **0** `[EV-11]`
- Annotations are now co-located with `AbstractCheck`, `AbstractFileSetCheck`, and other L3
  contract types — semantically coherent.

**Negative:**
- 15 import lines changed across 15 production files (R1, R2).
- 2 new annotation source files created (R3, R4).
- Existing code outside the Task 2 scope (other check packages) still imports from root — not
  fixed by this ADR, as scope is limited to metrics/sizes.

**Evidence:** `[EV-13]` (git diff), `[EV-14]`, `[EV-15]` (new file content)

---

## ADR-004: Create api.ApiUtil as Internal Helper to Remove api → utils Dependency

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

Five classes in the `api` package (`AbstractCheck`, `AbstractFileSetCheck`, `FileText`,
`FileContents`, `Violation`) depended on `utils.CommonUtil` and
`utils.UnmodifiableCollectionUtil`. This created **8 upward violations**
`api (L3) → utils (L3)`.

Although both `api` and `utils` are in L3 (same layer), the coupling was problematic:
1. `api` is a *specification* layer (public contracts for check authors).
2. `utils` is a *convenience* layer (implementation utilities for check authors).
3. If `api` depends on `utils`, a custom check author embedding only the `api` JAR would
   also need `utils` at runtime — a hidden transitive dependency.

### Options Considered

| Option | Analysis |
|--------|---------|
| Accept api→utils as within-layer | Technically within-layer; but creates hidden transitive dependency for external check authors |
| Move CommonUtil into api | Would make CommonUtil a public api type — exposes implementation utilities to all check authors; breaks encapsulation |
| **Create internal ApiUtil** | Package-private class in `api` with only the methods needed; zero external visibility |
| Delegate from api to utils | Still creates an api→utils dependency at runtime |

### Decision

Create `api/ApiUtil.java` as a `final class` (package-private, no `public` modifier).
Migrate the four methods used by api classes: `matchesFileExtension()`,
`lengthExpandedTabs()`, `isBlank()`, and the `EMPTY_STRING_ARRAY` constant.

```java
final class ApiUtil {  // package-private
    static boolean matchesFileExtension(File file, String... fileExtensions) { ... }
    static int lengthExpandedTabs(String inputString, int toIdx, int tabWidth) { ... }
    static boolean isBlank(String value) { ... }
    static final String[] EMPTY_STRING_ARRAY = new String[0];
}
```

### Consequences

**Positive:**
- api → utils violations: 8 → **0** `[EV-17]`
- `ApiUtil` is invisible outside the `api` package — does not pollute the public API.
- The `api` package is now self-contained: a custom check author can depend only on `api.jar`.

**Negative:**
- Minor code duplication: 4 methods duplicated from `CommonUtil`. Total size of `ApiUtil`:
  ~100 lines. Risk is low — these methods are stable utility functions with no side effects.
- If `CommonUtil` changes the duplicated methods, `ApiUtil` must be manually updated.
  (Mitigated by: the methods are simple string/file operations unlikely to change.)

**Evidence:** Code in `code-changes/ApiUtil.java`; `[EV-17]` (ArchUnit after)

---

## ADR-005: Move AccessModifierOption from checks.naming to api Package

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

`AccessModifierOption` is an enum (`PUBLIC`, `PROTECTED`, `PACKAGE`, `PRIVATE`) representing
Java access modifier levels. It was originally defined in `checks.naming` because it was first
needed by naming checks (e.g., `ParameterNameCheck`).

By Task 2, `jdeps` analysis `[EV-18]` showed that `checks.sizes` depended on `checks.naming`:
```
checks.sizes → com.puppycrawl.tools.checkstyle.checks.naming
```
This is because `RecordComponentNumberCheck` (L4: sizes) imported `AccessModifierOption`
from `checks.naming` (L4: different check category) — a cross-check dependency within L4.

Additionally, `utils.CheckUtil.getAccessModifierFromModifiersToken()` returned
`checks.naming.AccessModifierOption`, contributing to 11 of the 24 `utils→checks` violations.

At the time of migration, `AccessModifierOption` was used by **6 packages**:
`checks.sizes`, `checks.coding`, `checks.javadoc`, `checks.naming`, `utils`, and root.

### Options Considered

| Option | Analysis |
|--------|---------|
| Keep in checks.naming; accept violation | Violates "no cross-layer dependencies"; blocked by SENG326-13 hard-fail rule |
| Move to utils package | `utils` is L3 but is not the right semantic home for a domain type |
| **Move to api package** | `api` is L3; AccessModifierOption is a *domain type* (Java language concept), not a check-specific type |
| Create bridge type in api delegating to naming | Impossible for Java enums (cannot extend or delegate without type incompatibility) |

### Decision

Create `api/AccessModifierOption.java` as the definitive enum definition.
Update all 8 main source files and 5 test files to import from `api.AccessModifierOption`.
Mark `checks/naming/AccessModifierOption.java` with `@Deprecated` to preserve backward
compatibility for any external consumers.

### Consequences

**Positive:**
- `checks.sizes → checks.naming` dependency eliminated `[EV-22]`
- `utils → checks` violations: 24 → **13** (11 `utils.CheckUtil → checks.naming` violations
  removed because `CheckUtil` now imports from `api`) `[EV-23]`
- SENG326-13 (hard-fail: sizes must only depend on api+utils) now passes with 0 violations
- `AccessModifierOption` is semantically correctly placed as an L3 domain type

**Negative:**
- Migration scope: 12 production files updated, 5 test files updated, 1 new file, 1 deprecated.
- `@Deprecated` stub in `checks.naming` means two enum types with the same name exist in
  different packages. This is a transient compatibility state. The stub has no users after R6.
- If Checkstyle's test suite includes style checks on unused deprecated types, this may
  generate a test warning (mitigated by: the @Deprecated annotation documents the intention).

**Evidence:** `[EV-19]` (migration diff), `[EV-22]` (jdeps final), `[EV-23]` (ArchUnit final)

---

## ADR-006: Use ArchUnit Hard-Fail Mode for Compile-Time Layer Enforcement

**Status:** Accepted  
**Date:** 2026-05-02  
**Deciders:** SENG 326 Group

### Context

Task 2 requires "enforce compile-time layer rules" and explicitly prohibits "conceptual
layering." The team must decide how to enforce that `checks.metrics` and `checks.sizes`
never depend on L1/L2 packages.

Two ArchUnit usage modes exist:

**Mode A — Soft (EvaluationResult):**
```java
EvaluationResult result = rule.evaluate(classes);
// build always passes; violations only logged
```

**Mode B — Hard fail (rule.check()):**
```java
rule.check(classes);
// throws AssertionError; Maven exits non-zero
```

Tests SENG326-06, 07, 10, 11 were initially written in soft mode (documentation of known
violations). For Task 2's enforcing requirement, new tests (SENG326-12, 13, 14) must use
hard-fail mode.

### Decision

Add three new ArchUnit tests in hard-fail mode:
- **SENG326-12:** `checks.metrics` may only depend on `api`, `utils`, and `java.*`
- **SENG326-13:** `checks.sizes` may only depend on `api`, `utils`, and `java.*`
- **SENG326-14:** `checks.metrics` and `checks.sizes` are independent of each other

These tests use `rule.check(...)` — Maven build fails if any violation is introduced.

### Rationale

Documentation-only tests (soft mode) satisfy the letter of "we checked the architecture"
but not the spirit of "we enforce the architecture." If a future developer adds
`import com.puppycrawl.tools.checkstyle.Checker;` to a metrics check, soft mode would
log it and continue; hard mode would break the CI pipeline and force remediation.

The Task 2 PDF states "Enforce compile-time layer rules" — this unambiguously requires
hard-fail mode.

### Consequences

**Positive:**
- Any future upward dependency addition to `checks.metrics` or `checks.sizes` breaks
  `mvn test` immediately, with a clear error message naming the violation.
- The architecture becomes self-defending: the tests outlive the developers who wrote them.

**Negative:**
- Build time increases by ~1.5 seconds (ArchUnit class file scanning).
- Developers who accidentally trigger the rule must understand ArchUnit error messages.
  (Mitigated by: `@DisplayName` annotations explain each rule in plain English.)

**Test code location:** `code-changes/SENG326LayeredArchitectureTest.java`, tests SENG326-12
through SENG326-14.

**Evidence:** `[EV-23]` — 14/14 tests pass, `BUILD SUCCESS`.

---

## ADR Summary

| ADR | Decision | Key Evidence | Violations Fixed |
|-----|---------|-------------|-----------------|
| ADR-001 | Adopt Strict Layered (4 layers, downward only) | Entire refactoring | Structural baseline |
| ADR-002 | Define 4 layers (CLI/Engine/API+Utils/Checks) | Layer table in report | Conceptual layering avoided |
| ADR-003 | Move @FileStatefulCheck, @StatelessCheck to api | `[EV-11]`, `[EV-13-15]` | metrics→root: 5→0; sizes→root: 10→0 |
| ADR-004 | Create api.ApiUtil (package-private) | `[EV-17]`, code-changes/ | api→utils: 8→0 |
| ADR-005 | Move AccessModifierOption to api | `[EV-22]`, `[EV-23]` | sizes→naming: 0; utils→checks: 24→13 |
| ADR-006 | ArchUnit hard-fail mode (SENG326-12/13/14) | `[EV-23]` | Enforcement: build fails on regression |

---

## References

Nygard, M. (2011). *Documenting Architecture Decisions*.
https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions

Zdun, U. (2013). A DSL-based approach for documenting architectural decisions.
In *Proceedings of the 7th European Conference on Software Architecture*.
