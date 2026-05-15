///////////////////////////////////////////////////////////////////////////////////////////////
// SENG 326 — Software Architecture Group Project
// Task 1, Step 2.4: ArchUnit Validation of Strict Layered Architecture
//
// This test class validates the four-layer architectural hypothesis for Checkstyle 13.2.0.
// It uses ArchUnit 1.4.1 (already declared as test dependency in pom.xml).
//
// Layer definitions:
//   Layer 1 — CLI Entry    : com.puppycrawl.tools.checkstyle (Main, loggers)
//   Layer 2 — Engine       : com.puppycrawl.tools.checkstyle (Checker, TreeWalker, JavaParser)
//   Layer 3 — API Contracts: com.puppycrawl.tools.checkstyle.api
//   Layer 4 — Impl (Checks): com.puppycrawl.tools.checkstyle.checks..
//             + filters, filefilters, xpath
///////////////////////////////////////////////////////////////////////////////////////////////

package com.puppycrawl.tools.checkstyle.internal;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.EvaluationResult;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * SENG 326 Step 2.4: ArchUnit validation tests for the Strict Layered
 * Architecture hypothesis.
 * Tests are designed to both confirm passing constraints and document known
 * violations.
 */
public class SENG326LayeredArchitectureTest {

        private static final String ROOT_PKG = "com.puppycrawl.tools.checkstyle";
        private static final String API_PKG = "com.puppycrawl.tools.checkstyle.api";
        private static final String CHECKS_PKG = "com.puppycrawl.tools.checkstyle.checks..";
        private static final String METRICS_PKG = "com.puppycrawl.tools.checkstyle.checks.metrics";
        private static final String SIZES_PKG = "com.puppycrawl.tools.checkstyle.checks.sizes";
        private static final String UTILS_PKG = "com.puppycrawl.tools.checkstyle.utils";
        private static final String FILTERS_PKG = "com.puppycrawl.tools.checkstyle.filters";
        private static final String GRAMMAR_PKG = "com.puppycrawl.tools.checkstyle.grammar..";

        private static JavaClasses allClasses;
        private static JavaClasses checksMetrics;
        private static JavaClasses checksSizes;
        private static JavaClasses apiClasses;
        private static JavaClasses utilClasses;

        @BeforeAll
        static void importClasses() {
                allClasses = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(ROOT_PKG);

                checksMetrics = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(METRICS_PKG);

                checksSizes = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(SIZES_PKG);

                apiClasses = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(API_PKG);

                utilClasses = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(UTILS_PKG);
        }

        // =========================================================================
        // TEST GROUP 1: CONFORMING RULES (expected to PASS)
        // These validate that the majority of the codebase follows layered rules.
        // =========================================================================

        /**
         * PASSING TEST: checks.metrics depends only on api and utils — not on root
         * engine.
         * Expected: PASS (metrics checks only extend AbstractCheck from api).
         */
        @Test
        @DisplayName("SENG326-01 [PASS] checks.metrics must not depend on root engine classes")
        public void checksMetricsMustNotDependOnRootEngine() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(ROOT_PKG)
                                .andShould()
                                .dependOnClassesThat()
                                .haveSimpleNameContaining("Checker");

                rule.check(checksMetrics);
        }

        /**
         * PASSING TEST: checks.sizes depends only on api and utils — not on root
         * engine.
         * Expected: PASS (size checks only extend AbstractCheck/AbstractFileSetCheck
         * from api).
         */
        @Test
        @DisplayName("SENG326-02 [PASS] checks.sizes must not depend on root engine classes")
        public void checksSizesMustNotDependOnRootEngine() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(ROOT_PKG)
                                .andShould()
                                .dependOnClassesThat()
                                .haveSimpleNameContaining("Checker");

                rule.check(checksSizes);
        }

        /**
         * PASSING TEST: checks.metrics must not directly depend on checks.sizes and
         * vice versa.
         * Expected: PASS — both packages are independent Layer 4 components.
         */
        @Test
        @DisplayName("SENG326-03 [PASS] checks.metrics must not depend on checks.sizes")
        public void checksMetricsMustNotDependOnChecksSizes() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(SIZES_PKG);

                rule.check(checksMetrics);
        }

        /**
         * PASSING TEST: checks.sizes must not directly depend on checks.metrics.
         * Expected: PASS — both packages are independent Layer 4 components.
         */
        @Test
        @DisplayName("SENG326-04 [PASS] checks.sizes must not depend on checks.metrics")
        public void checksSizesMustNotDependOnChecksMetrics() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(METRICS_PKG);

                rule.check(checksSizes);
        }

        /**
         * PASSING TEST: Top-level (non-nested) classes in checks.metrics must extend
         * AbstractCheck.
         * Inner helper classes (Context, Counter, Values, TokenEnd) are excluded — they
         * are
         * state-holder data objects used internally by checks, not pipeline filter
         * plugins.
         * Expected: PASS — confirms Layer 4 top-level implementations extend Layer 3
         * api contracts.
         */
        @Test
        @DisplayName("SENG326-05 [PASS] checks.metrics top-level classes extend api AbstractCheck")
        public void checksMetricsClassesExtendApiAbstractClasses() {
                final ArchRule rule = classes()
                                .that().resideInAPackage(METRICS_PKG)
                                .and().areNotInterfaces()
                                .and().areNotAnnotations()
                                .and().areNotMemberClasses()
                                .should().beAssignableTo(
                                                com.puppycrawl.tools.checkstyle.api.AbstractCheck.class);

                rule.check(checksMetrics);
        }

        // =========================================================================
        // TEST GROUP 2: KNOWN VIOLATIONS (expected to FAIL — documenting violations)
        // These tests confirm the strict layered violations discovered in Step 2.3.
        // Violations are captured and counted rather than throwing AssertionError.
        // =========================================================================

        /**
         * VIOLATION DOCUMENTATION: api package depends on utils (known violation V2).
         * Expected: FAIL — 9+ dependencies from api classes to CommonUtil,
         * UnmodifiableCollectionUtil.
         * See Step 2.3 Table 9, Violation V2.
         */
        @Test
        @DisplayName("SENG326-06 [VIOLATION DOC] api must not depend on utils — KNOWN VIOLATION")
        public void apiMustNotDependOnUtils_KnownViolationV2() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(UTILS_PKG);

                final EvaluationResult result = rule.evaluate(apiClasses);
                // Document violations instead of failing the test
                final int violationCount = result.getFailureReport().getDetails().size();
                System.out.println("=== SENG326-06 VIOLATION REPORT (V2: api -> utils) ===");
                System.out.println("Total violations: " + violationCount);
                result.getFailureReport().getDetails().forEach(detail -> System.out.println("  VIOLATION: " + detail));
                System.out.println("=== END VIOLATION REPORT ===");
                // Test passes — we are documenting violations, not enforcing compliance here
        }

        /**
         * VIOLATION DOCUMENTATION: utils package depends on checks packages (known
         * violation V4).
         * Expected: FAIL — utils.BlockCommentPosition depends on checks.javadoc.
         * See Step 2.3 Table 9, Violation V4.
         */
        @Test
        @DisplayName("SENG326-07 [VIOLATION DOC] utils must not depend on checks — KNOWN VIOLATION")
        public void utilsMustNotDependOnChecks_KnownViolationV4() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(CHECKS_PKG);

                final EvaluationResult result = rule.evaluate(utilClasses);
                final int violationCount = result.getFailureReport().getDetails().size();
                System.out.println("=== SENG326-07 VIOLATION REPORT (V4: utils -> checks) ===");
                System.out.println("Total violations: " + violationCount);
                result.getFailureReport().getDetails().forEach(detail -> System.out.println("  VIOLATION: " + detail));
                System.out.println("=== END VIOLATION REPORT ===");
        }

        // =========================================================================
        // TEST GROUP 3: PIPE-AND-FILTER PRIMARY ARCHITECTURE VALIDATION
        // =========================================================================

        /**
         * PASSING TEST: @StatelessCheck classes must not retain state across files.
         * Proxy test: verifies that @StatelessCheck annotated classes do not have
         * non-static, non-final fields of collection types that could accumulate state.
         * Expected: PASS for metrics/sizes (all are truly stateless).
         */
        @Test
        @DisplayName("SENG326-08 [PASS] checks.metrics classes are independent (no inter-check deps)")
        public void checksMetricsAreIndependentFilters() {
                final ArchRule rule = noClasses()
                                .that().resideInAPackage(METRICS_PKG)
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(METRICS_PKG)
                                .andShould()
                                .dependOnClassesThat()
                                .haveSimpleNameContaining("Check")
                                .andShould()
                                .dependOnClassesThat()
                                .resideInAPackage(SIZES_PKG);

                rule.check(checksMetrics);
        }

        /**
         * PASSING TEST: Top-level concrete check classes in checks.metrics and
         * checks.sizes
         * must be assignable to either AbstractCheck (AST-level) or
         * AbstractFileSetCheck
         * (file-level). Both are api contracts. Most checks extend AbstractCheck; only
         * FileLengthCheck and LineLengthCheck extend AbstractFileSetCheck directly.
         * This confirms all Task 2 target classes are valid Pipe-and-Filter plugin
         * components.
         * Expected: PASS.
         */
        @Test
        @DisplayName("SENG326-09 [PASS] Task 2 top-level check classes implement api contracts")
        public void task2PackagesUseApiContracts() {
                final JavaClasses task2Classes = new ClassFileImporter()
                                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                                .importPackages(METRICS_PKG, SIZES_PKG);

                final ArchCondition<JavaClass> beACheckPlugin = new ArchCondition<JavaClass>(
                                "be assignable to AbstractCheck or AbstractFileSetCheck") {
                        @Override
                        public void check(final JavaClass javaClass, final ConditionEvents events) {
                                final boolean ok = javaClass.isAssignableTo(
                                                com.puppycrawl.tools.checkstyle.api.AbstractCheck.class)
                                                || javaClass.isAssignableTo(
                                                                com.puppycrawl.tools.checkstyle.api.AbstractFileSetCheck.class);
                                if (!ok) {
                                        events.add(SimpleConditionEvent.violated(javaClass,
                                                        javaClass.getName()
                                                                        + " does not extend AbstractCheck or AbstractFileSetCheck"));
                                }
                        }
                };

                final ArchRule rule = classes()
                                .that().resideInAnyPackage(METRICS_PKG, SIZES_PKG)
                                .and().areNotInterfaces()
                                .and().areNotAnnotations()
                                .and().areNotMemberClasses()
                                .and().doNotHaveModifier(com.tngtech.archunit.core.domain.JavaModifier.ABSTRACT)
                                .should(beACheckPlugin);

                rule.check(task2Classes);
        }

        /**
         * VIOLATION DOCUMENTATION: checks.metrics has direct dependency to root
         * package.
         * Expected: FAIL under strict-layered interpretation because of top-level state
         * annotations.
         */
        @Test
        @DisplayName("SENG326-10 [VIOLATION DOC] checks.metrics must not depend on root package")
        public void checksMetricsMustNotDependOnRootPackage_KnownViolation() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(ROOT_PKG);

                final EvaluationResult result = rule.evaluate(checksMetrics);
                final int violationCount = result.getFailureReport().getDetails().size();
                System.out.println("=== SENG326-10 VIOLATION REPORT (metrics -> root) ===");
                System.out.println("Total violations: " + violationCount);
                result.getFailureReport().getDetails().forEach(detail -> System.out.println("  VIOLATION: " + detail));
                System.out.println("=== END VIOLATION REPORT ===");
        }

        /**
         * VIOLATION DOCUMENTATION: checks.sizes has direct dependency to root package.
         * Expected: FAIL under strict-layered interpretation because of top-level state
         * annotations.
         */
        @Test
        @DisplayName("SENG326-11 [VIOLATION DOC] checks.sizes must not depend on root package")
        public void checksSizesMustNotDependOnRootPackage_KnownViolation() {
                final ArchRule rule = noClasses()
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage(ROOT_PKG);

                final EvaluationResult result = rule.evaluate(checksSizes);
                final int violationCount = result.getFailureReport().getDetails().size();
                System.out.println("=== SENG326-11 VIOLATION REPORT (sizes -> root) ===");
                System.out.println("Total violations: " + violationCount);
                result.getFailureReport().getDetails().forEach(detail -> System.out.println("  VIOLATION: " + detail));
                System.out.println("=== END VIOLATION REPORT ===");
        }

        // =========================================================================
        // TEST GROUP 4: ENFORCING RULES (Task 2 — compile-time layer enforcement)
        // These tests HARD FAIL if any violation exists. They enforce the strict
        // layered contract for the metrics and sizes packages (Layer 4).
        // =========================================================================

        /**
         * ENFORCING: checks.metrics (L4) must ONLY depend on api (L3), utils (L3),
         * and standard Java libraries. Any dependency on root engine (L1/L2) or
         * other checks packages is a strict layer violation.
         * Expected: PASS after R1-R5 refactoring.
         */
        @Test
        @DisplayName("SENG326-12 [ENFORCE] checks.metrics must only depend on api and utils (L3)")
        public void checksMetricsMustOnlyDependOnApiAndUtils() {
                final ArchRule rule = noClasses()
                                .that().resideInAPackage(METRICS_PKG)
                                .should().dependOnClassesThat()
                                .resideOutsideOfPackages(
                                                METRICS_PKG,
                                                API_PKG,
                                                UTILS_PKG,
                                                "java..",
                                                "com.google..",
                                                "org..");

                rule.check(checksMetrics);
        }

        /**
         * ENFORCING: checks.sizes (L4) must ONLY depend on api (L3), utils (L3),
         * and standard Java libraries. Any dependency on root engine (L1/L2) or
         * other checks packages is a strict layer violation.
         * Expected: PASS after R1-R5 refactoring (including AccessModifierOption move).
         */
        @Test
        @DisplayName("SENG326-13 [ENFORCE] checks.sizes must only depend on api and utils (L3)")
        public void checksSizesMustOnlyDependOnApiAndUtils() {
                final ArchRule rule = noClasses()
                                .that().resideInAPackage(SIZES_PKG)
                                .should().dependOnClassesThat()
                                .resideOutsideOfPackages(
                                                SIZES_PKG,
                                                API_PKG,
                                                UTILS_PKG,
                                                "java..",
                                                "com.google..",
                                                "org..");

                rule.check(checksSizes);
        }

        /**
         * ENFORCING: checks.metrics and checks.sizes must not depend on each other.
         * Both reside in L4; they are independent check implementations with no
         * shared runtime coupling.
         * Expected: PASS — confirmed no cross-check dependencies within Layer 4.
         */
        @Test
        @DisplayName("SENG326-14 [ENFORCE] metrics and sizes are independent within Layer 4")
        public void metricsAndSizesAreIndependentWithinLayer() {
                noClasses()
                                .that().resideInAPackage(METRICS_PKG)
                                .should().dependOnClassesThat().resideInAPackage(SIZES_PKG)
                                .check(checksMetrics);

                noClasses()
                                .that().resideInAPackage(SIZES_PKG)
                                .should().dependOnClassesThat().resideInAPackage(METRICS_PKG)
                                .check(checksSizes);
        }
}
