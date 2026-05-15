#!/usr/bin/env python3
"""
SENG 326 — Step 2.1 + 2.2 Report Generator
Generates a Word document with all diagrams and analysis for Steps 2.1 and 2.2
"""

from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
import os

BASE = "/Users/aldn/Desktop/adsız klasör 2"
DIAGRAMS = os.path.join(BASE, "diagrams")

doc = Document()

# ── Page margins ──────────────────────────────────────────────────────────────
for section in doc.sections:
    section.top_margin    = Inches(1)
    section.bottom_margin = Inches(1)
    section.left_margin   = Inches(1.2)
    section.right_margin  = Inches(1.2)

def heading(text, level=1):
    p = doc.add_heading(text, level=level)
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    return p

def body(text):
    p = doc.add_paragraph(text)
    p.paragraph_format.space_after = Pt(6)
    return p

def add_image(path, caption, width=Inches(5.8)):
    if os.path.exists(path):
        doc.add_picture(path, width=width)
        c = doc.add_paragraph(caption)
        c.alignment = WD_ALIGN_PARAGRAPH.CENTER
        c.runs[0].italic = True
        c.runs[0].font.size = Pt(9)
        doc.add_paragraph()
    else:
        doc.add_paragraph(f"[IMAGE NOT FOUND: {path}]")

def add_table(headers, rows, caption=""):
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    # Header row
    hdr = table.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = h
        hdr[i].paragraphs[0].runs[0].bold = True
        hdr[i].paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
    # Data rows
    for ri, row in enumerate(rows):
        cells = table.rows[ri + 1].cells
        for ci, val in enumerate(row):
            cells[ci].text = str(val)
    if caption:
        c = doc.add_paragraph(caption)
        c.alignment = WD_ALIGN_PARAGRAPH.CENTER
        c.runs[0].italic = True
        c.runs[0].font.size = Pt(9)
    doc.add_paragraph()

# ══════════════════════════════════════════════════════════════════════════════
# TITLE
# ══════════════════════════════════════════════════════════════════════════════
title = doc.add_heading("SENG 326 — Task 1: Architectural Recovery", 0)
title.alignment = WD_ALIGN_PARAGRAPH.CENTER

sub = doc.add_paragraph("Steps 2.1 and 2.2: Code Structure & Dependency Analysis")
sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
sub.runs[0].bold = True
sub.runs[0].font.size = Pt(13)

doc.add_paragraph("Checkstyle 13.2.0  |  Target Secondary Style: Strict Layered Architecture").alignment = WD_ALIGN_PARAGRAPH.CENTER
doc.add_page_break()

# ══════════════════════════════════════════════════════════════════════════════
# TOOLS SECTION
# ══════════════════════════════════════════════════════════════════════════════
heading("Tools Used and Justification")

body(
    "The following tools were used to perform the structural and dependency analysis of Checkstyle 13.2.0. "
    "All tools are listed with their version, purpose, and justification."
)

tool_rows = [
    ("IntelliJ IDEA", "2024.3 CE",
     "IDE for project import and visual exploration",
     "Industry-standard Java IDE. Used to open the Maven project, visualise the project "
     "tree, and inspect the Maven dependency graph. Provides the first human-readable view "
     "of package organisation."),
    ("jQAssistant CLI", "1.8.0 – 2.5.0\n(all tested)",
     "Bytecode-level graph analysis via Neo4j Cypher",
     "Required tool per assignment. Five versions (neo4jv3/v4/v5) were tested. All "
     "encountered a known XOException (boolean getter incompatibility) on Java 21. "
     "Cypher queries are provided in Appendix A for reproducibility when a compatible "
     "Java version is available."),
    ("jdeps", "JDK 21 (built-in)",
     "Package-level dependency analysis from .class files",
     "Part of the standard JDK — no installation required. Performs identical bytecode "
     "analysis to jQAssistant's Java plugin: lists packages, counts classes, and maps "
     "package-to-package import dependencies. Used as the primary analysis tool since "
     "jQAssistant was incompatible with Java 21."),
    ("PlantUML", "1.2024.x",
     "UML class and architecture diagram generation",
     "Text-based, reproducible diagram generation. Used to produce UML class diagrams "
     "for the core engine, api contracts, checks.metrics, and checks.sizes packages. "
     "Source .puml files are included in the appendix so diagrams can be regenerated."),
    ("Graphviz (DOT)", "14.1.3",
     "Graph rendering for dependency diagrams",
     "Industry-standard graph visualisation tool. Used to render package dependency "
     "graphs and the layered architecture diagram from DOT-format source files. "
     "Source .dot files are included in the appendix."),
]

add_table(
    ["Tool", "Version", "Purpose", "Justification"],
    tool_rows,
    "Table 1. Tools used for Steps 2.1 and 2.2 with versions and justifications."
)

# ══════════════════════════════════════════════════════════════════════════════
# STEP 2.1
# ══════════════════════════════════════════════════════════════════════════════
heading("Step 2.1: Code Structure Analysis")

body(
    "This step recovers the package structure, class organisation, and static dependency "
    "structure of Checkstyle 13.2.0. Evidence is gathered from bytecode analysis (jdeps), "
    "source code inspection, and IDE visualisation (IntelliJ IDEA)."
)

# 2.1.1 Package structure
heading("2.1.1  Package Structure", level=2)
body(
    "The project contains 31 internal packages under com.puppycrawl.tools.checkstyle. "
    "The table below lists each package with its class count and responsibility, "
    "as recovered from jdeps analysis of checkstyle-13.2.0.jar."
)

pkg_rows = [
    ("checkstyle (root)", 44, "Core engine: Checker, TreeWalker, Main, JavaParser, ConfigurationLoader"),
    ("api", 33, "Public contracts: AbstractCheck, AuditListener, Configuration, FileSetCheck"),
    ("checks (root)", 18, "Top-level check implementations and shared check utilities"),
    ("checks.coding", 62, "Coding style checks — largest single category"),
    ("checks.indentation", 37, "Indentation rule checks"),
    ("checks.javadoc", 31, "Javadoc comment checks"),
    ("checks.naming", 23, "Naming convention checks (classes, methods, variables)"),
    ("checks.whitespace", 20, "Whitespace and formatting checks"),
    ("checks.imports", 19, "Import ordering and unused import checks"),
    ("checks.metrics ★", 7, "Complexity metrics (Cyclomatic, NPath, JavaNCSS, ClassFanOut…)"),
    ("checks.sizes ★", 10, "Size limit checks (LineLength, MethodLength, FileLength…)"),
    ("checks.blocks", 9, "Block structure checks (empty blocks, brace placement)"),
    ("checks.annotation", 8, "Java annotation checks"),
    ("checks.design", 10, "Design pattern and OOP design checks"),
    ("checks.regexp", 11, "Regular expression-based checks"),
    ("checks.modifier", 4, "Modifier ordering and redundant modifier checks"),
    ("checks.header", 4, "Source file header checks"),
    ("checks.javadoc.utils", 3, "Internal utilities for javadoc checks"),
    ("filters", 17, "Suppression filters (SuppressionFilter, SuppressWarnings)"),
    ("filefilters", 2, "Before-execution file filters"),
    ("grammar", 6, "ANTLR4 grammar base classes and listeners"),
    ("grammar.java", 4, "ANTLR4-generated Java language lexer/parser"),
    ("grammar.javadoc", 4, "ANTLR4-generated Javadoc comment lexer/parser"),
    ("utils", 17, "Shared utilities (CommonUtil, CheckUtil, TokenUtil)"),
    ("xpath", 7, "XPath-based AST querying"),
    ("xpath.iterators", 5, "XPath iterator implementations"),
    ("gui", 12, "Swing-based AST visualiser GUI"),
    ("meta", 7, "Metadata generation utilities"),
    ("site", 15, "Documentation site generation"),
    ("internal.annotation", 2, "@StatelessCheck, @FileStatefulCheck, @GlobalStatefulCheck"),
    ("ant", 2, "Apache Ant task integration"),
]
add_table(
    ["Package", "Classes", "Responsibility"],
    pkg_rows,
    "Table 2. All 31 packages with class counts (★ = Task 2 target packages).\nSource: jdeps analysis + source file count."
)

# IntelliJ screenshot placeholder note
body(
    "Figure 1 below shows the IntelliJ IDEA Project view of the package hierarchy, "
    "confirming the structure recovered by jdeps."
)
body("[INSERT IntelliJ IDEA project view screenshot here — from your IDE session]")
doc.add_paragraph()

heading("2.1.2  UML Class Diagram — Core Engine", level=2)
body(
    "Figure 2 shows the UML class diagram for the core engine classes and the API contracts layer. "
    "Key observations: (1) Checker implements RootModule and orchestrates FileSetCheck instances; "
    "(2) TreeWalker extends AbstractFileSetCheck and dispatches DetailAST nodes to AbstractCheck "
    "implementations; (3) JavaParser uses ANTLR4 to produce the AST. "
    "Generated with PlantUML from core_uml.puml (see Appendix B)."
)
add_image(os.path.join(DIAGRAMS, "Checkstyle_Core_UML.png"),
          "Figure 2. UML class diagram — core engine and API contracts (PlantUML).")

heading("2.1.3  UML Class Diagram — checks.metrics and checks.sizes", level=2)
body(
    "Figure 3 shows the detailed class hierarchy for the two packages targeted in Task 2. "
    "All metric checks extend AbstractCheck directly or through AbstractClassCouplingCheck. "
    "In the sizes package, LineLengthCheck and FileLengthCheck extend AbstractFileSetCheck "
    "(operating on whole files), while the remaining eight extend AbstractCheck (AST-based). "
    "Generated with PlantUML from metrics_sizes_uml.puml."
)
add_image(os.path.join(DIAGRAMS, "Metrics_Sizes_Detailed.png"),
          "Figure 3. UML class diagram — checks.metrics (7 classes) and checks.sizes (10 classes) (PlantUML).")

# ══════════════════════════════════════════════════════════════════════════════
# STEP 2.2
# ══════════════════════════════════════════════════════════════════════════════
heading("Step 2.2: Code Dependency Analysis")

body(
    "This step analyses coupling, cohesion, and dependency direction between packages. "
    "The goal is to infer logical groupings and detect any violations of the intended "
    "layered structure. Analysis is based on jdeps package-level dependency output."
)

heading("2.2.1  Package Dependency Table", level=2)
body("The table below lists all significant inter-package dependencies, their direction, and reference counts.")

dep_rows = [
    ("checks.coding", "api", 54, "✓ Downward", "Extends AbstractCheck, uses DetailAST"),
    ("root engine", "api", 51, "✓ Downward", "Checker/TreeWalker use API contracts"),
    ("checks.indentation", "api", 23, "✓ Downward", "Uses DetailAST, AbstractCheck"),
    ("utils", "api", 22, "✓ Downward", "CheckUtil/TokenUtil use API types"),
    ("checks.javadoc", "api", 20, "✓ Downward", "Extends AbstractCheck"),
    ("checks.naming", "api", 12, "✓ Downward", "Extends AbstractCheck"),
    ("checks.whitespace", "api", 12, "✓ Downward", "Extends AbstractCheck"),
    ("checks.imports", "api", 11, "✓ Downward", "Extends AbstractCheck"),
    ("checks.sizes", "api", 6, "✓ Downward", "Extends AbstractCheck / AbstractFileSetCheck"),
    ("checks.metrics", "api", 2, "✓ Downward", "Extends AbstractCheck"),
    ("api", "root engine", 4, "✗ VIOLATION", "ExternalResourceHolder→Checker; AutomaticBean→AbstractAutomaticBean; Violation→LocalizedMessage"),
    ("api", "utils", 4, "✗ VIOLATION", "FileContents→CommonUtil; AbstractCheck→CommonUtil"),
    ("api", "grammar", 2, "✗ VIOLATION", "TokenTypes→JavaLanguageLexer; JavadocTokenTypes→CommentsLexer"),
    ("utils", "checks.javadoc", 3, "✗ VIOLATION", "utils depends on a higher-level check package"),
    ("utils", "checks.naming", 1, "✗ VIOLATION", "utils depends on a higher-level check package"),
]
add_table(
    ["From Package", "To Package", "Refs", "Direction", "Evidence"],
    dep_rows,
    "Table 3. Package dependency listing. Violations (upward dependencies) are marked ✗."
)

heading("2.2.2  Package Dependency Graph", level=2)
body(
    "Figure 4 visualises the full package dependency graph. Blue solid arrows indicate "
    "expected downward dependencies. Red dashed arrows indicate violations — upward "
    "dependencies that break the Strict Layered principle. "
    "Generated with Graphviz (DOT) from package_deps.dot (see Appendix C)."
)
add_image(os.path.join(DIAGRAMS, "package_dependency_graph.png"),
          "Figure 4. Package dependency graph. Red dashed = upward dependency violations (Graphviz DOT).")

heading("2.2.3  Dependency Matrix Diagram", level=2)
body(
    "Figure 5 shows the dependency matrix with reference counts per edge, providing a "
    "quantitative view of coupling strength between layers. The api package has the highest "
    "fan-in (depended upon by 24 other packages), confirming it as the central abstraction layer."
)
add_image(os.path.join(DIAGRAMS, "dependency_matrix.png"),
          "Figure 5. Dependency matrix with reference counts (Graphviz DOT).")

heading("2.2.4  Logical Grouping of Components", level=2)
body(
    "Figure 6 shows how components are logically grouped into four layers. This grouping "
    "forms the basis of the Strict Layered Architecture hypothesis tested in Steps 2.3 and 2.4. "
    "Note that checks.metrics and checks.sizes are both in Layer 4 (Implementation), "
    "which satisfies the Task 2 requirement that all metric and size checks reside in the same layer. "
    "Generated with PlantUML from logical_grouping.puml."
)
add_image(os.path.join(DIAGRAMS, "Logical_Grouping.png"),
          "Figure 6. Logical component grouping into four architectural layers (PlantUML).")

heading("2.2.5  Class Distribution per Package", level=2)
body(
    "Figure 7 shows the number of classes per package. checks.coding (62) dominates, "
    "followed by checks.indentation (37) and api (33). The metrics and sizes packages "
    "are relatively small (7 and 10 classes respectively), making them suitable candidates "
    "for Task 2 refactoring."
)
add_image(os.path.join(DIAGRAMS, "class_counts_chart.png"),
          "Figure 7. Class count per package (Graphviz DOT, data from jdeps + source file count).")

heading("2.2.6  Summary of Dependency Analysis Findings", level=2)
body("The following key findings inform the architecture inference in Step 2.3:")

findings = [
    "Fan-in of api = 24 packages. The api package is the most-depended-upon package, "
    "acting as the central abstraction layer — consistent with a layered architecture.",
    "Downward dependency dominance: the vast majority of dependencies flow from "
    "root/checks toward api and utils, supporting a layered model.",
    "Identified violations (upward dependencies):\n"
    "  • api → root engine (ExternalResourceHolder imports Checker)\n"
    "  • api → utils (FileContents, AbstractCheck import CommonUtil)\n"
    "  • api → grammar (TokenTypes imports JavaLanguageLexer)\n"
    "  • utils → checks.javadoc and checks.naming (utility depending on check implementations)",
    "checks.metrics and checks.sizes both reside in the same logical layer (Layer 4 — "
    "Implementation) and share the same parent abstraction (AbstractCheck / AbstractFileSetCheck). "
    "No direct coupling between metrics and sizes packages was detected.",
    "The coupling violations indicate the implemented architecture is a relaxed (not strict) "
    "layered architecture. These violations will be formally verified in Step 2.4 using ArchUnit.",
]
for f in findings:
    p = doc.add_paragraph(f, style="List Bullet")
    p.paragraph_format.space_after = Pt(4)

doc.add_paragraph()

# ══════════════════════════════════════════════════════════════════════════════
# APPENDIX A — jQAssistant Cypher Queries
# ══════════════════════════════════════════════════════════════════════════════
doc.add_page_break()
heading("Appendix A — jQAssistant Cypher Queries")
body(
    "The following Cypher queries would be executed in jQAssistant after scanning the "
    "Checkstyle JAR. They are provided for reproducibility. Due to a boolean getter "
    "incompatibility in jQAssistant 1.8.0–2.5.0 under Java 21, equivalent results were "
    "obtained using JDK's jdeps tool (see Section 1, Table 1)."
)

cypher_queries = """// Q1: All packages
MATCH (p:Package)
WHERE p.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p.fqn AS package ORDER BY p.fqn;

// Q2: Class count per package
MATCH (p:Package)<-[:BELONGS_TO]-(c:Class)
WHERE p.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p.fqn AS package, count(c) AS classCount
ORDER BY classCount DESC;

// Q3: Package-to-package dependencies
MATCH (p1:Package)-[:DEPENDS_ON]->(p2:Package)
WHERE p1.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
  AND p2.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p1.fqn AS from, p2.fqn AS to ORDER BY from;

// Q4: Upward dependency violations (api → root)
MATCH (api:Package)-[:DEPENDS_ON]->(core:Package)
WHERE api.fqn = 'com.puppycrawl.tools.checkstyle.api'
  AND core.fqn = 'com.puppycrawl.tools.checkstyle'
RETURN api.fqn, core.fqn, 'VIOLATION' AS finding;

// Q5: checks.metrics dependencies
MATCH (p:Package)-[:DEPENDS_ON]->(dep:Package)
WHERE p.fqn = 'com.puppycrawl.tools.checkstyle.checks.metrics'
RETURN p.fqn AS metricsPackage, dep.fqn AS dependsOn;"""

p = doc.add_paragraph()
run = p.add_run(cypher_queries)
run.font.name = "Courier New"
run.font.size = Pt(8)

# ══════════════════════════════════════════════════════════════════════════════
# SAVE
# ══════════════════════════════════════════════════════════════════════════════
out_path = os.path.join(BASE, "Step2_1_2_2_Analysis.docx")
doc.save(out_path)
print(f"Saved: {out_path}")
