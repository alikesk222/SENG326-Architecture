/*
 * SENG 326 — Software Architecture Group Project
 * Task 2: Strict Layered Architecture — Target Architecture DSL
 *
 * This Structurizr DSL describes the TARGET architecture for Checkstyle 13.2.0
 * after the SENG 326 Task 2 refactoring of the checks.metrics and checks.sizes
 * packages into a strict four-layer architecture.
 *
 * Four Layers (downward dependencies only):
 *   L1 — CLI / Entry        : Main, DefaultLogger, XMLLogger, SarifLogger
 *   L2 — Core Engine        : Checker, TreeWalker, JavaParser, ConfigurationLoader
 *   L3 — API + Shared Support: api.*, utils.*
 *   L4 — Check Implementations: checks.metrics.*, checks.sizes.*
 *
 * Enforced rules (ArchUnit SENG326-12/13/14):
 *   - L4 depends ONLY on L3 (api + utils) and java.*
 *   - L4 has NO dependency on L1 or L2 (root engine/CLI)
 *   - checks.metrics and checks.sizes are independent (no cross-dependency)
 */

workspace "Checkstyle 13.2.0 — Task 2 Strict Layered Architecture" {

    model {
        developer = person "Developer" "Uses Checkstyle to enforce Java coding standards in their project."
        buildSystem = softwareSystem "Build Pipeline" "Maven, Gradle, or Ant. Invokes Checkstyle as a library." {
            tags "External"
        }

        checkstyle = softwareSystem "Checkstyle 13.2.0" "Static code analysis tool for Java source code. Enforces coding conventions via configurable rule checks." {

            !docs docs
            !adrs adrs

            /* ── L1: CLI / Entry ── */
            cliEntry = container "L1 — CLI / Entry" {
                description "User-facing entry point. Parses CLI arguments, formats output reports. Classes: Main (picocli), DefaultLogger, XMLLogger, SarifLogger."
                technology "Java — com.puppycrawl.tools.checkstyle (root, entry classes)"
                tags "Layer1"

                mainClass = component "Main" {
                    description "CLI entry point. Uses picocli to parse -c config and input file arguments. Delegates to Checker."
                    technology "Java — Main.java"
                }
                defaultLogger = component "DefaultLogger" {
                    description "Formats violations to stdout/stderr as plain text."
                    technology "Java — DefaultLogger.java"
                }
                xmlLogger = component "XMLLogger" {
                    description "Formats violations as Checkstyle XML report."
                    technology "Java — XMLLogger.java"
                }
                sarifLogger = component "SarifLogger" {
                    description "Formats violations as SARIF v2.1 for GitHub Actions integration."
                    technology "Java — SarifLogger.java"
                }
            }

            /* ── L2: Core Engine ── */
            coreEngine = container "L2 — Core Engine" {
                description "Processing orchestrator. Loads configuration, parses Java files into ASTs, dispatches checks, collects violations. Classes: Checker, TreeWalker, JavaParser, ConfigurationLoader, PackageObjectFactory."
                technology "Java — com.puppycrawl.tools.checkstyle (root, engine classes)"
                tags "Layer2"

                checker = component "Checker" {
                    description "Root module. Iterates over input files, dispatches FileSetChecks, aggregates violations, fires AuditEvents."
                    technology "Java — Checker.java"
                }
                treeWalker = component "TreeWalker" {
                    description "Parses each Java file into a DetailAST tree. Dispatches each AST node to registered AbstractCheck implementations."
                    technology "Java — TreeWalker.java"
                }
                javaParser = component "JavaParser" {
                    description "Wraps ANTLR4 runtime to tokenize and parse Java source files into DetailAST."
                    technology "Java — JavaParser.java (ANTLR4)"
                }
                configLoader = component "ConfigurationLoader" {
                    description "Reads XML configuration. Maps element names to check class names. Uses PackageObjectFactory for reflective instantiation."
                    technology "Java — ConfigurationLoader.java"
                }
            }

            /* ── L3: API + Shared Support ── */
            apiSupport = container "L3 — API + Shared Support" {
                description "Abstract contracts and shared utilities consumed by all check implementations. Defines the extension points (AbstractCheck, AbstractFileSetCheck) and shared helpers (CommonUtil, CheckUtil). AccessModifierOption moved here (Task 2 R5)."
                technology "Java — com.puppycrawl.tools.checkstyle.api + com.puppycrawl.tools.checkstyle.utils"
                tags "Layer3"

                abstractCheck = component "AbstractCheck" {
                    description "Base class for all AST-level checks. Defines visitToken/leaveToken callbacks, log() for violations. Implemented by all L4 checks."
                    technology "Java — api/AbstractCheck.java"
                }
                abstractFileSetCheck = component "AbstractFileSetCheck" {
                    description "Base class for file-level checks (e.g., FileLengthCheck, LineLengthCheck). Processes whole files rather than AST nodes."
                    technology "Java — api/AbstractFileSetCheck.java"
                }
                accessModifierOption = component "AccessModifierOption" {
                    description "Enum: PUBLIC, PROTECTED, PACKAGE, PRIVATE. Domain type shared by checks.sizes (RecordComponentNumberCheck) and checks.naming. Moved from checks.naming to api as part of Task 2 R5 to eliminate cross-check L4 dependency."
                    technology "Java — api/AccessModifierOption.java [MOVED from checks.naming — Task 2 R5]"
                    tags "Refactored"
                }
                fileStatefulCheck = component "FileStatefulCheck (annotation)" {
                    description "Marks check classes that maintain per-file state. Moved from root package to api as part of Task 2 R1/R3."
                    technology "Java — api/FileStatefulCheck.java [MOVED from root — Task 2 R3]"
                    tags "Refactored"
                }
                statelessCheck = component "StatelessCheck (annotation)" {
                    description "Marks check classes that hold no state across files. Moved from root package to api as part of Task 2 R2/R4."
                    technology "Java — api/StatelessCheck.java [MOVED from root — Task 2 R4]"
                    tags "Refactored"
                }
                checkUtil = component "CheckUtil" {
                    description "Shared utility methods for check logic: getAccessModifierFromModifiersToken (now returns api.AccessModifierOption), pattern matching helpers."
                    technology "Java — utils/CheckUtil.java"
                }
                commonUtil = component "CommonUtil" {
                    description "General-purpose utilities: string matching, file extension matching, blank-line detection."
                    technology "Java — utils/CommonUtil.java"
                }
            }

            /* ── L4: Check Implementations ── */
            checkImpls = container "L4 — Check Implementations" {
                description "Concrete rule implementations for metrics and size violation checks. All classes extend AbstractCheck or AbstractFileSetCheck (L3). No dependency on L1/L2. Enforced by ArchUnit SENG326-12/13/14."
                technology "Java — com.puppycrawl.tools.checkstyle.checks.metrics + checks.sizes"
                tags "Layer4"

                /* checks.metrics */
                cyclomaticComplexity = component "CyclomaticComplexityCheck" {
                    description "Counts decision points in a method. Reports violation when McCabe cyclomatic complexity exceeds threshold. @FileStatefulCheck (api)."
                    technology "Java — checks/metrics/CyclomaticComplexityCheck.java"
                }
                npathComplexity = component "NPathComplexityCheck" {
                    description "Counts acyclic execution paths through a function (NPath metric). @FileStatefulCheck (api)."
                    technology "Java — checks/metrics/NPathComplexityCheck.java"
                }
                classFanOut = component "ClassFanOutComplexityCheck" {
                    description "Counts number of other classes a class depends on. @FileStatefulCheck (api)."
                    technology "Java — checks/metrics/ClassFanOutComplexityCheck.java"
                }
                booleanExprComplexity = component "BooleanExpressionComplexityCheck" {
                    description "Counts boolean operators in an expression. @FileStatefulCheck (api)."
                    technology "Java — checks/metrics/BooleanExpressionComplexityCheck.java"
                }
                javaNCSS = component "JavaNCSSCheck" {
                    description "Counts Non-Commenting Source Statements (NCSS). @FileStatefulCheck (api)."
                    technology "Java — checks/metrics/JavaNCSSCheck.java"
                }

                /* checks.sizes */
                methodLength = component "MethodLengthCheck" {
                    description "Checks that methods do not exceed a maximum line count. @StatelessCheck (api)."
                    technology "Java — checks/sizes/MethodLengthCheck.java"
                }
                fileLength = component "FileLengthCheck" {
                    description "Checks that source files do not exceed a maximum line count. Extends AbstractFileSetCheck."
                    technology "Java — checks/sizes/FileLengthCheck.java"
                }
                lineLength = component "LineLengthCheck" {
                    description "Checks that lines do not exceed a maximum character count. Extends AbstractFileSetCheck."
                    technology "Java — checks/sizes/LineLengthCheck.java"
                }
                parameterNumber = component "ParameterNumberCheck" {
                    description "Checks that method/constructor parameter counts do not exceed a maximum. @StatelessCheck (api)."
                    technology "Java — checks/sizes/ParameterNumberCheck.java"
                }
                recordComponentNumber = component "RecordComponentNumberCheck" {
                    description "Checks record component counts per access modifier. Uses api.AccessModifierOption (moved from checks.naming in Task 2 R5). @StatelessCheck (api)."
                    technology "Java — checks/sizes/RecordComponentNumberCheck.java"
                    tags "Refactored"
                }
            }
        }

        /* ── External Systems ── */
        javaSource = softwareSystem "Java Source Files" "Input: .java source files to be analysed." {
            tags "External"
        }
        xmlConfig = softwareSystem "XML Configuration" "checkstyle.xml: defines which checks are active and their parameters." {
            tags "External"
        }

        /* ── Relationships ── */
        developer -> checkstyle "Runs Checkstyle via CLI or build plugin"
        buildSystem -> checkstyle "Invokes programmatically (Checker API)"
        checkstyle -> javaSource "Reads and analyses"
        checkstyle -> xmlConfig "Reads configuration from"

        /* L1 → L2 */
        cliEntry -> coreEngine "Delegates file processing to" "method call"
        mainClass -> checker "Instantiates and invokes process()" "method call"

        /* L2 → L3 */
        coreEngine -> apiSupport "Uses contracts and utilities from" "inheritance + method call"
        treeWalker -> abstractCheck "Dispatches visitToken/leaveToken to" "method call"
        checker -> abstractFileSetCheck "Invokes process() on" "method call"

        /* L4 → L3 (downward — conforming) */
        checkImpls -> apiSupport "Implements contracts from; uses utilities from" "inheritance + method call"
        cyclomaticComplexity -> abstractCheck "extends" "inheritance"
        npathComplexity -> abstractCheck "extends" "inheritance"
        booleanExprComplexity -> abstractCheck "extends" "inheritance"
        javaNCSS -> abstractCheck "extends" "inheritance"
        classFanOut -> abstractCheck "extends" "inheritance"
        methodLength -> abstractCheck "extends" "inheritance"
        fileLength -> abstractFileSetCheck "extends" "inheritance"
        lineLength -> abstractFileSetCheck "extends" "inheritance"
        parameterNumber -> abstractCheck "extends" "inheritance"
        recordComponentNumber -> abstractCheck "extends" "inheritance"
        recordComponentNumber -> accessModifierOption "uses (api package — Task 2 R5)" "import"

        /* Annotations (L4 → L3) */
        cyclomaticComplexity -> fileStatefulCheck "annotated with @FileStatefulCheck (api)" "annotation"
        npathComplexity -> fileStatefulCheck "annotated with @FileStatefulCheck (api)" "annotation"
        booleanExprComplexity -> fileStatefulCheck "annotated with @FileStatefulCheck (api)" "annotation"
        javaNCSS -> fileStatefulCheck "annotated with @FileStatefulCheck (api)" "annotation"
        classFanOut -> fileStatefulCheck "annotated with @FileStatefulCheck (api)" "annotation"
        methodLength -> statelessCheck "annotated with @StatelessCheck (api)" "annotation"
        parameterNumber -> statelessCheck "annotated with @StatelessCheck (api)" "annotation"
        recordComponentNumber -> statelessCheck "annotated with @StatelessCheck (api)" "annotation"

        /* checkUtil usage */
        recordComponentNumber -> checkUtil "calls getAccessModifierFromModifiersToken()" "method call"
    }

    views {

        systemContext checkstyle "C4_L1_Task2_SystemContext" {
            include *
            autoLayout
            title "Task 2 — L1 System Context: Checkstyle Strict Layered"
            description "Checkstyle in its environment after Task 2 refactoring."
        }

        container checkstyle "C4_L2_Task2_Containers_StrictLayered" {
            include *
            autoLayout
            title "Task 2 — L2 Container: Four-Layer Architecture"
            description "The four strict layers with enforced downward dependencies. L4 (checks.metrics + checks.sizes) depends only on L3 (api + utils). Enforced by ArchUnit SENG326-12/13/14."
        }

        component apiSupport "C4_L3_Task2_ApiLayer" {
            include *
            autoLayout
            title "Task 2 — L3 Component: API + Shared Support Layer"
            description "Contracts and shared utilities. FileStatefulCheck, StatelessCheck, AccessModifierOption moved here from root/naming packages."
        }

        component checkImpls "C4_L4_Task2_CheckImpls" {
            include *
            autoLayout
            title "Task 2 — L4 Component: Metrics and Sizes Check Implementations"
            description "All concrete checks in checks.metrics and checks.sizes. Enforced by SENG326-12/13: only depend on L3 (api + utils)."
        }

        styles {
            element "Person" {
                shape Person
                background "#08427B"
                color "#ffffff"
            }
            element "Software System" {
                background "#1168BD"
                color "#ffffff"
            }
            element "External" {
                background "#999999"
                color "#ffffff"
            }
            element "Container" {
                background "#438DD5"
                color "#ffffff"
            }
            element "Component" {
                background "#85BBF0"
                color "#000000"
            }
            element "Layer1" {
                background "#E07B39"
                color "#ffffff"
            }
            element "Layer2" {
                background "#D4732C"
                color "#ffffff"
            }
            element "Layer3" {
                background "#2E7D32"
                color "#ffffff"
            }
            element "Layer4" {
                background "#1565C0"
                color "#ffffff"
            }
            element "Refactored" {
                background "#F9A825"
                color "#000000"
                border dashed
            }
        }

        theme default
    }

}
