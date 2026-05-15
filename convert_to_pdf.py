"""
Convert SENG326_Task2_FINAL_REPORT_v2.md to PDF using weasyprint.
Resolves image paths relative to the markdown file location.
"""
import os
import re
import markdown

REPORT_DIR = r"c:\Users\alike\Desktop\seng326\task2-documents\report"
REPORT_MD  = os.path.join(REPORT_DIR, "SENG326_Task2_FINAL_REPORT_v2.md")
OUTPUT_PDF = os.path.join(REPORT_DIR, "SENG326_Task2_FINAL_REPORT_v2.pdf")

with open(REPORT_MD, encoding="utf-8") as f:
    md_text = f.read()

# Convert relative image paths to absolute file:// URLs for weasyprint
def fix_image_path(match):
    alt = match.group(1)
    path = match.group(2)
    if path.startswith("http"):
        return match.group(0)
    # Resolve relative to report directory
    abs_path = os.path.normpath(os.path.join(REPORT_DIR, path))
    if os.path.exists(abs_path):
        return f"![{alt}](file:///{abs_path.replace(os.sep, '/')})"
    # Image not found — omit it to avoid render failure
    print(f"  [WARN] Image not found, skipping: {abs_path}")
    return f"*[Image: {alt} — file not found]*"

md_text = re.sub(r'!\[([^\]]*)\]\(([^)]+)\)', fix_image_path, md_text)

# Convert markdown to HTML
html_body = markdown.markdown(
    md_text,
    extensions=["tables", "fenced_code", "toc", "sane_lists"],
    extension_configs={"toc": {"permalink": False}}
)

CSS = """
@page {
    size: A4;
    margin: 20mm 18mm 20mm 18mm;
    @bottom-center {
        content: counter(page) " / " counter(pages);
        font-size: 9pt;
        color: #888;
    }
}
body {
    font-family: Arial, "Helvetica Neue", Helvetica, sans-serif;
    font-size: 10pt;
    line-height: 1.5;
    color: #222;
}
h1 { font-size: 18pt; color: #003366; page-break-before: always; margin-top: 0; }
h1:first-of-type { page-break-before: avoid; }
h2 { font-size: 14pt; color: #003366; border-bottom: 1px solid #ccc; padding-bottom: 3px; }
h3 { font-size: 12pt; color: #003366; }
h4 { font-size: 10.5pt; color: #444; }
h5, h6 { font-size: 10pt; color: #666; }
code, pre { font-family: "Courier New", monospace; font-size: 8.5pt; background: #f5f5f5; }
pre { padding: 8px; border: 1px solid #ddd; border-radius: 3px; overflow-x: auto; }
code { padding: 1px 4px; border-radius: 2px; }
table { border-collapse: collapse; width: 100%; font-size: 8.5pt; margin: 8px 0; }
th { background: #003366; color: white; padding: 4px 8px; text-align: left; }
td { padding: 3px 8px; border-bottom: 1px solid #eee; }
tr:nth-child(even) td { background: #f9f9f9; }
img { max-width: 100%; height: auto; display: block; margin: 8px auto; }
blockquote { border-left: 3px solid #003366; padding-left: 12px; color: #444; margin-left: 0; }
hr { border: none; border-top: 1px solid #ccc; margin: 16px 0; }
a { color: #003366; text-decoration: none; }
"""

html_doc = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<style>{CSS}</style>
</head>
<body>
{html_body}
</body>
</html>"""

print(f"Converting {REPORT_MD} ...")
print(f"Output:    {OUTPUT_PDF}")

from weasyprint import HTML
HTML(string=html_doc, base_url=f"file:///{REPORT_DIR.replace(os.sep, '/')}/").write_pdf(OUTPUT_PDF)

size_mb = os.path.getsize(OUTPUT_PDF) / 1_048_576
print(f"Done. PDF size: {size_mb:.1f} MB → {OUTPUT_PDF}")
