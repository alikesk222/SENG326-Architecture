"""
Convert SENG326_Task2_FINAL_REPORT_v2.md to a print-ready HTML file.
Open the HTML in Chrome, then Ctrl+P → Save as PDF (no headers/footers).
"""
import os
import re
import markdown

REPORT_DIR = r"c:\Users\alike\Desktop\seng326\task2-documents\report"
REPORT_MD  = os.path.join(REPORT_DIR, "SENG326_Task2_FINAL_REPORT_v2.md")
OUTPUT_HTML = os.path.join(REPORT_DIR, "SENG326_Task2_FINAL_REPORT_v2.html")

with open(REPORT_MD, encoding="utf-8") as f:
    md_text = f.read()

# Convert relative image paths to absolute file:// URLs
def fix_image_path(match):
    alt = match.group(1)
    path = match.group(2)
    if path.startswith("http"):
        return match.group(0)
    abs_path = os.path.normpath(os.path.join(REPORT_DIR, path))
    if os.path.exists(abs_path):
        return f"![{alt}](file:///{abs_path.replace(os.sep, '/')})"
    print(f"  [WARN] Image not found: {abs_path}")
    return f"*[Image: {alt}]*"

md_text = re.sub(r'!\[([^\]]*)\]\(([^)]+)\)', fix_image_path, md_text)

html_body = markdown.markdown(
    md_text,
    extensions=["tables", "fenced_code", "toc", "sane_lists"],
)

CSS = """
* { box-sizing: border-box; }
body {
    font-family: 'Segoe UI', Arial, sans-serif;
    font-size: 10pt;
    line-height: 1.55;
    color: #222;
    max-width: 210mm;
    margin: 0 auto;
    padding: 20mm 18mm;
}
h1 { font-size: 18pt; color: #003366; margin-top: 24pt; page-break-before: always; }
h1:first-of-type { page-break-before: avoid; margin-top: 0; }
h2 { font-size: 14pt; color: #003366; border-bottom: 1.5px solid #aac; padding-bottom: 4px; margin-top: 18pt; }
h3 { font-size: 11.5pt; color: #004488; margin-top: 14pt; }
h4 { font-size: 10.5pt; color: #335; margin-top: 10pt; }
code { font-family: 'Consolas', 'Courier New', monospace; font-size: 8.5pt;
       background: #f5f5f5; padding: 1px 4px; border-radius: 2px; }
pre { font-family: 'Consolas', 'Courier New', monospace; font-size: 8pt;
      background: #f5f5f5; padding: 10px 14px; border: 1px solid #ddd;
      border-radius: 3px; overflow-x: auto; white-space: pre-wrap; word-wrap: break-word; }
pre code { background: none; padding: 0; }
table { border-collapse: collapse; width: 100%; font-size: 8.5pt; margin: 10px 0; }
th { background: #003366; color: white; padding: 5px 9px; text-align: left; font-weight: 600; }
td { padding: 4px 9px; border-bottom: 1px solid #e8e8e8; vertical-align: top; }
tr:nth-child(even) td { background: #f9f9f9; }
img { max-width: 100%; height: auto; display: block; margin: 12px auto; border: 1px solid #ddd; }
blockquote { border-left: 3px solid #003366; padding: 4px 14px; color: #444;
             background: #f0f5ff; margin: 10px 0; border-radius: 0 4px 4px 0; }
hr { border: none; border-top: 1px solid #ccc; margin: 20px 0; }
a { color: #003366; }
ul, ol { padding-left: 22px; }
li { margin-bottom: 2px; }
@media print {
    @page { size: A4; margin: 15mm 15mm; }
    h1 { page-break-before: always; }
    h1:first-of-type { page-break-before: avoid; }
    pre, table, blockquote { page-break-inside: avoid; }
    img { page-break-inside: avoid; max-height: 150mm; }
}
"""

html_doc = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1"/>
<title>SENG 326 Task 2 — Final Report</title>
<style>{CSS}</style>
</head>
<body>
{html_body}
</body>
</html>"""

with open(OUTPUT_HTML, "w", encoding="utf-8") as f:
    f.write(html_doc)

size_kb = os.path.getsize(OUTPUT_HTML) / 1024
print(f"HTML report saved: {OUTPUT_HTML}")
print(f"File size: {size_kb:.1f} KB")
print()
print("To generate PDF:")
print("  1. Open the HTML file in Chrome/Edge")
print("  2. Press Ctrl+P (Print)")
print("  3. Destination: Save as PDF")
print("  4. More settings: Uncheck 'Headers and footers'")
print("  5. Scale: Default or 90%")
print("  6. Save as: SENG326_Task2_FINAL_REPORT_v2.pdf")
