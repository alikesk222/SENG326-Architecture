// ================================================================
// SENG 326 — jQAssistant Cypher Queries
// Checkstyle 13.2.0 — Structural & Dependency Analysis
//
// NOTE: jQAssistant CLI versions 1.8.0–2.5.0 all encountered
// a boolean getter incompatibility (XOException) under Java 21.
// These queries are provided for documentation purposes.
// Equivalent results were obtained using JDK 21 jdeps tool.
// ================================================================

// Q1: List all packages in Checkstyle
MATCH (p:Package)
WHERE p.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p.fqn AS package
ORDER BY p.fqn;

// Q2: Count classes per package
MATCH (p:Package)<-[:BELONGS_TO]-(c:Class)
WHERE p.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p.fqn AS package, count(c) AS classCount
ORDER BY classCount DESC;

// Q3: Package-to-package dependencies
MATCH (p1:Package)-[:DEPENDS_ON]->(p2:Package)
WHERE p1.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
  AND p2.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p1.fqn AS from, p2.fqn AS to
ORDER BY from, to;

// Q4: Most depended-upon packages (fan-in)
MATCH (p1:Package)-[:DEPENDS_ON]->(p2:Package)
WHERE p2.fqn STARTS WITH 'com.puppycrawl.tools.checkstyle'
RETURN p2.fqn AS package, count(p1) AS fanIn
ORDER BY fanIn DESC;

// Q5: Strict Layered violations — api depending on core/engine
// Expected: 0 results for strict layered compliance
MATCH (api:Package)-[:DEPENDS_ON]->(core:Package)
WHERE api.fqn = 'com.puppycrawl.tools.checkstyle.api'
  AND core.fqn = 'com.puppycrawl.tools.checkstyle'
RETURN api.fqn AS apiPackage, core.fqn AS corePackage,
       'VIOLATION: api depends on core engine' AS finding;

// Q6: Find upward dependencies (any layer depending on a higher layer)
MATCH (lower:Package)-[:DEPENDS_ON]->(higher:Package)
WHERE lower.fqn IN [
  'com.puppycrawl.tools.checkstyle.api',
  'com.puppycrawl.tools.checkstyle.utils',
  'com.puppycrawl.tools.checkstyle.grammar'
]
AND higher.fqn = 'com.puppycrawl.tools.checkstyle'
RETURN lower.fqn AS lowerLayer, higher.fqn AS upperLayer,
       'Upward dependency violation' AS finding;

// Q7: checks.metrics dependencies (for Task 2 analysis)
MATCH (p:Package)-[:DEPENDS_ON]->(dep:Package)
WHERE p.fqn = 'com.puppycrawl.tools.checkstyle.checks.metrics'
RETURN p.fqn AS metricsPackage, dep.fqn AS dependsOn;

// Q8: checks.sizes dependencies (for Task 2 analysis)
MATCH (p:Package)-[:DEPENDS_ON]->(dep:Package)
WHERE p.fqn = 'com.puppycrawl.tools.checkstyle.checks.sizes'
RETURN p.fqn AS sizesPackage, dep.fqn AS dependsOn;

// Q9: AbstractCheck subclasses count (plugin count)
MATCH (c:Class)-[:EXTENDS*]->(abstract:Class)
WHERE abstract.fqn = 'com.puppycrawl.tools.checkstyle.api.AbstractCheck'
RETURN count(c) AS totalChecks;

// Q10: Circular dependency check between api and root
MATCH path = (a:Package)-[:DEPENDS_ON*]->(b:Package)-[:DEPENDS_ON*]->(a)
WHERE a.fqn = 'com.puppycrawl.tools.checkstyle.api'
RETURN path LIMIT 5;
