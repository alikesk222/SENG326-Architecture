"""
SENG 326 Task 2 — Part B: Performance Comparison Graph
Plots Task 1 baseline (macOS) vs. Task 2 original vs. Task 2 refactored (Windows).
Primary comparison: original vs. refactored on same machine (Windows).
"""
import math
import os
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import matplotlib.patches as mpatches
import numpy as np

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
OUT_PATH   = os.path.join(SCRIPT_DIR, "..", "diagrams", "partB_task2_comparison.png")

# ---------------------------------------------------------------------------
# LOC map (measured with PowerShell Get-Content | Measure-Object -Line)
# ---------------------------------------------------------------------------
LOC_MAP = {
    "Google Gson 2.10.1":          15216,
    "Apache Commons IO 2.15.1":    48404,
    "Apache Commons Lang3 3.14.0": 86607,
    "Checkstyle 13.2.0":           98296,
    "Jackson Databind 2.17.0":    119323,
}

# ---------------------------------------------------------------------------
# Task 1 baseline — macOS, original Checkstyle 13.2.0, google_checks.xml
# Source: partB/partB_results.csv
# ---------------------------------------------------------------------------
TASK1_DATA = [
    {"project": "Google Gson 2.10.1",          "files": 81,  "runs": [5129.2, 4927.4, 5013.9]},
    {"project": "Apache Commons IO 2.15.1",    "files": 251, "runs": [7793.9, 8262.3, 7759.3]},
    {"project": "Apache Commons Lang3 3.14.0", "files": 246, "runs": [14240.8, 13220.9, 14052.3]},
    {"project": "Checkstyle 13.2.0",           "files": 469, "runs": [11981.6, 12129.8, 11528.8]},
    {"project": "Jackson Databind 2.17.0",     "files": 475, "runs": [23788.6, 23418.4, 23792.1]},
]

# ---------------------------------------------------------------------------
# Task 2 — Windows 11, OpenJDK 21, google_checks.xml
# ORIGINAL JAR (checkstyle-13.2.0-all.jar) and REFACTORED JAR (clean, R1-R5 only)
# Source: background experiment b3ly1ow2k
# ---------------------------------------------------------------------------
TASK2_ORIG_DATA = [
    {"project": "Google Gson 2.10.1",          "files": 81,  "runs": [44739.7, 47738.6, 44141.0]},
    {"project": "Apache Commons IO 2.15.1",    "files": 251, "runs": [65730.8, 72597.7, 61535.1]},
    {"project": "Apache Commons Lang3 3.14.0", "files": 246, "runs": [104265.0, 111246.9, 108606.6]},
    {"project": "Checkstyle 13.2.0",           "files": 473, "runs": [89976.5, 82762.7, 91039.3]},
    {"project": "Jackson Databind 2.17.0",     "files": 475, "runs": [172424.4, 174183.4, 154072.2]},
]

TASK2_REFAC_DATA = [
    {"project": "Google Gson 2.10.1",          "files": 81,  "runs": [44590.5, 42391.7, 47693.7]},
    {"project": "Apache Commons IO 2.15.1",    "files": 251, "runs": [156445.9, 129335.3, 55157.5]},
    {"project": "Apache Commons Lang3 3.14.0", "files": 246, "runs": [101078.0, 133765.7, 104483.1]},
    {"project": "Checkstyle 13.2.0",           "files": 473, "runs": [59517.1, 85168.9, 66267.4]},
    {"project": "Jackson Databind 2.17.0",     "files": 475, "runs": [42856.8, 21685.1, 18673.3]},
]


# ---------------------------------------------------------------------------
# Stats helpers
# ---------------------------------------------------------------------------
def compute_stats(runs):
    n    = len(runs)
    mean = sum(runs) / n
    sd   = math.sqrt(sum((x - mean) ** 2 for x in runs) / (n - 1))
    ci   = 4.303 * (sd / math.sqrt(n))   # t-value for df=2 (n=3), 95% CI
    return mean, sd, ci


def enrich(data):
    out = []
    for d in data:
        mean, sd, ci = compute_stats(d["runs"])
        out.append({**d, "loc": LOC_MAP[d["project"]],
                    "mean": mean, "sd": sd, "ci": ci})
    out.sort(key=lambda r: r["loc"])
    return out


t1 = enrich(TASK1_DATA)
t2o = enrich(TASK2_ORIG_DATA)
t2r = enrich(TASK2_REFAC_DATA)

locs    = [r["loc"]     for r in t1]
labels  = [r["project"] for r in t1]

# ---------------------------------------------------------------------------
# Figure: two subplots side by side
#   Left:  Task 2 — original vs. refactored (same machine — primary comparison)
#   Right: Task 1 (macOS) vs. Task 2 original (Windows) — cross-platform reference
# ---------------------------------------------------------------------------
fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(16, 6))
fig.patch.set_facecolor('#f8f9fa')

# --- Left subplot: Task 2 original vs. refactored ---
ax1.set_facecolor('#f8f9fa')
ax1.set_title("Task 2: Original vs. Refactored\n(Windows 11, OpenJDK 21 — same machine)",
              fontsize=11, fontweight='bold')

ax1.errorbar(
    [r["loc"] for r in t2o],
    [r["mean"] for r in t2o],
    yerr=[r["ci"] for r in t2o],
    fmt='o-', color='#e74c3c', linewidth=2.2, markersize=8,
    capsize=6, capthick=2, elinewidth=1.5,
    label='Original JAR (pre-refactoring)')

ax1.errorbar(
    [r["loc"] for r in t2r],
    [r["mean"] for r in t2r],
    yerr=[r["ci"] for r in t2r],
    fmt='s--', color='#27ae60', linewidth=2.2, markersize=8,
    capsize=6, capthick=2, elinewidth=1.5,
    label='Refactored JAR (post-refactoring, R1-R5)')

for r in t2o:
    short = r["project"].split()[0]
    ax1.annotate(short, (r["loc"], r["mean"]),
                 textcoords="offset points", xytext=(4, 6),
                 fontsize=7, color='#c0392b')

# Set limits AFTER plotting so autoscale can determine a sensible range first
max_y1 = max(r["mean"] for r in list(t2o) + list(t2r))
ax1.set_xlim(left=0, right=max(locs) * 1.12)
ax1.set_ylim(bottom=0, top=max_y1 * 1.25)
ax1.grid(True, linestyle='--', alpha=0.5, color='#cccccc')
ax1.set_xlabel("Codebase Size (LOC)", fontsize=11)
ax1.set_ylabel("Response Time (ms)", fontsize=11)
ax1.legend(loc='upper left', fontsize=9, framealpha=0.85)

# Annotate the Jackson suspect point
ax1.annotate("Jackson:\nhigh variance\n(FS cache\neffect suspect)",
             xy=(119323, 27738),
             xytext=(80000, 100000),
             fontsize=7.5, color='#888888',
             arrowprops=dict(arrowstyle='->', color='#aaaaaa', lw=0.8),
             bbox=dict(boxstyle='round,pad=0.3', fc='white', ec='#cccccc', alpha=0.8))

# --- Right subplot: Task 1 (macOS) vs Task 2 original (Windows) ---
ax2.set_facecolor('#f8f9fa')
ax2.set_title("Cross-Platform Reference\n(Task 1 macOS vs. Task 2 Windows — original JAR)",
              fontsize=11, fontweight='bold')

ax2.errorbar(
    [r["loc"] for r in t1],
    [r["mean"] for r in t1],
    yerr=[r["ci"] for r in t1],
    fmt='o-', color='#2c7bb6', linewidth=2.2, markersize=8,
    capsize=6, capthick=2, elinewidth=1.5,
    label='Task 1 — macOS (Apple Silicon)')

ax2.errorbar(
    [r["loc"] for r in t2o],
    [r["mean"] for r in t2o],
    yerr=[r["ci"] for r in t2o],
    fmt='s--', color='#e74c3c', linewidth=2.2, markersize=8,
    capsize=6, capthick=2, elinewidth=1.5,
    label='Task 2 — Windows 11 (x64)')

for r in t1:
    short = r["project"].split()[0]
    ax2.annotate(short, (r["loc"], r["mean"]),
                 textcoords="offset points", xytext=(4, 6),
                 fontsize=7, color='#1a5a8a')

max_y2 = max(r["mean"] for r in list(t1) + list(t2o))
ax2.set_xlim(left=0, right=max(locs) * 1.12)
ax2.set_ylim(bottom=0, top=max_y2 * 1.25)
ax2.grid(True, linestyle='--', alpha=0.5, color='#cccccc')
ax2.set_xlabel("Codebase Size (LOC)", fontsize=11)
ax2.set_ylabel("Response Time (ms)", fontsize=11)
ax2.legend(loc='upper left', fontsize=9, framealpha=0.85)

plt.suptitle("SENG 326 Task 2 — Scalability Analysis: Performance vs. Codebase Size\n"
             "google_checks.xml · warmup + 3 runs · 95% CI error bars",
             fontsize=12, fontweight='bold', y=1.02)

plt.tight_layout()
os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
plt.savefig(OUT_PATH, dpi=150, bbox_inches='tight')
print(f"Graph saved to: {OUT_PATH}")

# ---------------------------------------------------------------------------
# Console summary
# ---------------------------------------------------------------------------
print("\n=== TASK 2 RESULTS (Windows) ===")
print(f"{'Project':<35} {'Files':>6} {'LOC':>8} | {'Orig mean':>10} {'Refac mean':>11} {'Delta%':>7}")
print("-" * 82)
for o, r in zip(t2o, t2r):
    delta = ((r["mean"] - o["mean"]) / o["mean"] * 100) if o["mean"] > 0 else 0
    print(f"{o['project']:<35} {o['files']:>6} {o['loc']:>8,} | "
          f"{o['mean']:>10.1f} {r['mean']:>11.1f} {delta:>+6.1f}%")

print("\n=== TASK 1 BASELINE (macOS) ===")
print(f"{'Project':<35} {'Files':>6} {'LOC':>8} {'Mean (ms)':>12} {'±CI':>8}")
print("-" * 75)
for r in t1:
    print(f"{r['project']:<35} {r['files']:>6} {r['loc']:>8,} {r['mean']:>12.1f} {r['ci']:>8.1f}")
