workspace "Checkstyle 13.2.0 — C4 Architecture Model" "SENG 326 Task 1 Step 2.5" {

    model {
        // ── External Actors ──────────────────────────────────────────────────
        javaDev   = person "Java Developer" "Runs Checkstyle to enforce coding standards on local source code." "Developer"
        ciPipeline = person "CI/CD Pipeline" "GitHub Actions / Jenkins — runs Checkstyle as part of automated build." "CI"

        // ── Level 1: System Context ──────────────────────────────────────────
        checkstyleSystem = softwareSystem "Checkstyle 13.2.0" "Open-source Java static code analysis tool. Enforces coding standards via 292 configurable rules across 31 packages." "Checkstyle" {

            // ── Level 2: Containers ──────────────────────────────────────────
            cliEntry = container "CLI Entry (Layer 1)" "Parses command-line arguments and routes to the core engine. Also provides output formatters." "Java / picocli 4.7.7" "CLI" {
                mainJava     = component "Main.java" "CLI entry point. Uses picocli to parse -c, -f flags. Invokes Checker programmatically." "Java class"
                defaultLogger = component "DefaultLogger" "Streams violations to stdout in human-readable format. Implements AuditListener." "Java class"
                xmlLogger    = component "XMLLogger" "Writes violations as XML. Used by Maven/Gradle plugins." "Java class"
                sarifLogger  = component "SarifLogger" "Writes violations in SARIF format for IDE and GitHub integration." "Java class"
            }

            coreEngine = container "Core Engine (Layer 2)" "Orchestrates file iteration, AST construction, and dispatching to check filters. Central pipe in the Pipe-and-Filter architecture." "Java" "Engine" {
                checker        = component "Checker" "Root orchestrator. Iterates file list, invokes FileSetCheck instances, fires AuditEvents. Implements RootModule." "Java class"
                treeWalker     = component "TreeWalker" "Extends AbstractFileSetCheck. Walks the DetailAST and dispatches each token to registered AbstractCheck filters." "Java class"
                javaParser     = component "JavaParser (ANTLR4)" "Invokes ANTLR4-generated lexer/parser to produce immutable DetailAST from .java source files." "Java class"
                configLoader   = component "ConfigurationLoader" "Parses XML config file (google_checks.xml) into Configuration tree. Uses SAX parsing." "Java class"
                pkgObjFactory  = component "PackageObjectFactory" "Reflectively instantiates AbstractCheck implementations using Commons BeanUtils. Enables plugin-style check loading." "Java class"
            }

            apiContracts = container "API Contracts (Layer 3)" "Abstract base classes and interfaces consumed by both the engine and all check implementations. Highest fan-in (24 dependents)." "Java" "API" {
                abstractCheck      = component "AbstractCheck" "Base class for all AST-level checks. Declares visitToken(), leaveToken(), getDefaultTokens()." "Abstract Java class"
                abstractFSCheck    = component "AbstractFileSetCheck" "Base class for file-level checks. Declares process(File, FileText)." "Abstract Java class"
                auditListener      = component "AuditListener" "Observer interface for violation events. Implemented by loggers." "Java interface"
                configuration      = component "Configuration" "Interface for hierarchical XML-based check configuration." "Java interface"
                filter             = component "Filter" "Interface for suppression filters applied after check execution." "Java interface"
                detailAST          = component "DetailAST" "Immutable AST node. Passed to each AbstractCheck filter during the walk." "Java class"
                violation          = component "Violation" "Immutable value object representing a single rule violation with line/column info." "Java class"
            }

            checkImpls = container "Check Implementations (Layer 4)" "292 concrete check rules across 14 categories. Task 2 targets highlighted." "Java" "Checks" {
                coding       = component "checks.coding (62)" "Coding style rules: EmptyStatement, MagicNumber, VisibilityModifier, etc." "Package"
                indentation  = component "checks.indentation (37)" "Indentation rules for blocks, continuations, etc." "Package"
                javadoc      = component "checks.javadoc (31)" "Javadoc comment presence and format rules." "Package"
                naming       = component "checks.naming (23)" "Naming conventions: ClassTypeParameterName, MethodName, etc." "Package"
                whitespace   = component "checks.whitespace (20)" "Whitespace rules: EmptyLines, WhitespaceAround, etc." "Package"
                metrics      = component "checks.metrics ★ (7)" "TASK 2 TARGET. Complexity and coupling metrics: CyclomaticComplexity, JavaNCSS, NPath, ClassFanOut, CDAC, BooleanExpression, AbstractClassCoupling." "Package — Task2"
                sizes        = component "checks.sizes ★ (10)" "TASK 2 TARGET. Size limit rules: LineLength, MethodLength, FileLength, ParameterNumber, MethodCount, etc." "Package — Task2"
            }

            infra = container "Infrastructure (Cross-cutting)" "Grammar, utilities, and suppression components shared across all layers." "Java / ANTLR4" "Infrastructure" {
                grammar  = component "grammar (ANTLR4)" "ANTLR4-generated lexer/parser for Java 21 and Javadoc grammar. Produces token stream consumed by JavaParser." "ANTLR4 generated"
                utils    = component "utils (17)" "Shared utilities: CommonUtil, CheckUtil, TokenUtil. Used by engine and checks." "Package"
                filters  = component "filters (17)" "Suppression filters: SuppressWarnings, SuppressionFilter, etc." "Package"
                xpath    = component "xpath (12)" "XPath-based AST query support for suppression and matching." "Package"
            }
        }

        // ── External Systems ─────────────────────────────────────────────────
        javaSrc   = softwareSystem "Java Source Files (.java)" "Input: Java source files to be analysed." "External"
        configFile = softwareSystem "Config File (XML)" "google_checks.xml or sun_checks.xml specifying which rules to apply." "External"
        report    = softwareSystem "Violations Report" "Output: stdout, XML file, or SARIF file with rule violations." "External"

        // ── Relationships: Context Level ─────────────────────────────────────
        javaDev   -> checkstyleSystem "Runs with: java -jar checkstyle-all.jar -c config.xml src/"
        ciPipeline -> checkstyleSystem "Invokes via Maven Plugin / Gradle Plugin / Ant Task"
        checkstyleSystem -> report "Produces"
        javaSrc   -> checkstyleSystem "Input"
        configFile -> checkstyleSystem "Configuration"
        javaDev   -> report "Reviews"

        // ── Relationships: Container Level ───────────────────────────────────
        javaDev   -> cliEntry "CLI invocation"
        ciPipeline -> coreEngine "Programmatic API"
        cliEntry  -> coreEngine "Invokes Checker.process()"
        coreEngine -> apiContracts "Dispatches to AbstractCheck, fires AuditListener"
        checkImpls -> apiContracts "Extends AbstractCheck / AbstractFileSetCheck"
        infra -> apiContracts "Uses API types"
        coreEngine -> infra "Uses grammar + utils"
        checkImpls -> infra "Uses utils"

        // ── Relationships: Component Level (Core Engine) ─────────────────────
        mainJava -> configLoader "loadConfiguration(configFile)"
        mainJava -> checker "new Checker(); configure(); process(files)"
        checker -> treeWalker "addFileSetCheck(treeWalker)"
        checker -> defaultLogger "addListener(logger)"
        treeWalker -> javaParser "parse(javaFile) → DetailAST"
        treeWalker -> abstractCheck "visitToken(DetailAST); leaveToken(DetailAST)"
        checker -> pkgObjFactory "createRootModule(name)"
        pkgObjFactory -> metrics "instantiates via reflection"
        pkgObjFactory -> sizes "instantiates via reflection"

        // ── Deployment Environment ───────────────────────────────────────────
        deployEnv = deploymentEnvironment "Local / CI" {
            devMachine = deploymentNode "Developer Workstation / CI Runner" "macOS / Linux / Windows" "JVM" {
                jvmInst = deploymentNode "JVM 21" "Java 21 Runtime" "OpenJDK / Temurin" {
                    checkstyleJar = containerInstance checkstyleSystem
                }
            }
        }
    }

    views {
        // ── View 1: System Context ───────────────────────────────────────────
        systemContext checkstyleSystem "C4_L1_SystemContext" {
            include *
            autoLayout tb
            title "C4 Level 1 — System Context: Checkstyle 13.2.0"
            description "Who uses Checkstyle and what it connects to."
        }

        // ── View 2: Container Diagram ────────────────────────────────────────
        container checkstyleSystem "C4_L2_Containers" {
            include *
            autoLayout tb
            title "C4 Level 2 — Container Diagram: Checkstyle 13.2.0"
            description "Four logical layers of Checkstyle plus infrastructure cross-cutting components."
        }

        // ── View 3: Core Engine Component Diagram ────────────────────────────
        component coreEngine "C4_L3_CoreEngine" {
            include *
            autoLayout tb
            title "C4 Level 3 — Core Engine Components"
            description "Pipe-and-Filter components inside the Core Engine container."
        }

        // ── View 4: Check Implementations Component Diagram ──────────────────
        component checkImpls "C4_L3_CheckImpls" {
            include *
            autoLayout tb
            title "C4 Level 3 — Check Implementations (Layer 4)"
            description "14 check categories. Task 2 targets: checks.metrics and checks.sizes."
        }

        // ── Deployment View ──────────────────────────────────────────────────
        deployment checkstyleSystem "Local / CI" "C4_Deployment" {
            include *
            autoLayout tb
            title "C4 Deployment — Checkstyle on JVM"
        }

        // ── Styles ───────────────────────────────────────────────────────────
        styles {
            element "Person" {
                shape Person
                background #08427b
                color #ffffff
            }
            element "Software System" {
                background #1168bd
                color #ffffff
            }
            element "Container" {
                background #438dd5
                color #ffffff
            }
            element "Component" {
                background #85bbf0
                color #000000
            }
            element "CLI" {
                background #e6a817
                color #000000
            }
            element "Engine" {
                background #d63b3b
                color #ffffff
            }
            element "API" {
                background #2e8b57
                color #ffffff
            }
            element "Checks" {
                background #4169e1
                color #ffffff
            }
            element "Infrastructure" {
                background #888888
                color #ffffff
            }
            element "Task2" {
                background #ffd700
                color #000000
                border dashed
            }
            element "External" {
                background #cccccc
                color #000000
                shape RoundedBox
            }
            element "Developer" {
                shape Person
                background #08427b
                color #ffffff
            }
            element "CI" {
                shape Robot
                background #555555
                color #ffffff
            }
        }
    }
}
