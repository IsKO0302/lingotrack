"""Builds the three Turkish PDF documents of LingoTrack from the Markdown files in docs/pdf-source.

Run from the root of the project:

    python tools/pdf/build_pdfs.py            all three
    python tools/pdf/build_pdfs.py Lesson     only the two lesson PDFs

Needs Microsoft Edge (part of Windows 10 and 11); it turns the HTML pages into PDF. If the package pymupdf is
installed, the table of contents of the project document also gets page numbers; without it the table of
contents has links only. Both lesson PDFs are made from one source file, only their style sheets differ.
"""
from __future__ import annotations

import html
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "docs" / "pdf-source"
STYLES = Path(__file__).resolve().parent
BUILD = ROOT / "target" / "pdf"
OUTPUT = ROOT / "dist" / "documents"
FONTS = ROOT / "src" / "main" / "resources" / "ui" / "fonts"
EDGE_PLACES = [
    Path(os.environ.get("ProgramFiles(x86)", r"C:\Program Files (x86)")) / "Microsoft/Edge/Application/msedge.exe",
    Path(os.environ.get("ProgramFiles", r"C:\Program Files")) / "Microsoft/Edge/Application/msedge.exe",
]

DOCUMENTS = [
    # (source, style sheet, PDF name, title)
    ("proje-tanitimi.tr.md", "project.css", "LingoTrack_Proje_Tanitimi_TR.pdf", "LingoTrack — Proje Tanıtımı"),
    ("grammar-lesson-01.tr.md", "lesson-pc.css", "LingoTrack_Grammar_Lesson_01_PC_TR.pdf",
     "LingoTrack — Dil Bilgisi Dersi 1 (Bilgisayar)"),
    ("grammar-lesson-01.tr.md", "lesson-mobile.css", "LingoTrack_Grammar_Lesson_01_Mobile_TR.pdf",
     "LingoTrack — Dil Bilgisi Dersi 1 (Telefon)"),
]


# ---------------------------------------------------------------- Markdown, only what the sources use

def inline(text: str) -> str:
    """Bold, italic and code inside a line; everything else is escaped."""
    parts = re.split(r"(`[^`]+`)", text)
    out = []
    for part in parts:
        if part.startswith("`") and part.endswith("`") and len(part) > 1:
            out.append(f"<code>{html.escape(part[1:-1])}</code>")
            continue
        part = html.escape(part, quote=False)
        part = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", part)
        part = re.sub(r"(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])", r"<em>\1</em>", part)
        part = re.sub(r"\[([^\]]+)\]\((#[^)]+)\)", r'<a href="\2">\1</a>', part)
        # the only HTML allowed inside a line: coloured marks for wrong and right forms
        part = re.sub(r'&lt;span class="(wrong|right)"&gt;(.*?)&lt;/span&gt;', r'<span class="\1">\2</span>', part)
        out.append(part)
    return "".join(out)


def slug(text: str) -> str:
    table = str.maketrans("çğıöşüÇĞİÖŞÜ", "cgiosuCGIOSU")
    return re.sub(r"[^a-z0-9]+", "-", text.translate(table).lower()).strip("-")


def table_html(rows: list[str]) -> str:
    cells = [[c.strip() for c in row.strip().strip("|").split("|")] for row in rows]
    head, body = cells[0], cells[2:]
    out = ['<table><thead><tr>' + "".join(f"<th>{inline(c)}</th>" for c in head) + "</tr></thead><tbody>"]
    for row in body:
        # data-label lets the phone style show every row as a small card with the names of the columns
        tds = "".join(f'<td data-label="{html.escape(head[i] if i < len(head) else "")}">{inline(c)}</td>'
                      for i, c in enumerate(row))
        out.append(f"<tr>{tds}</tr>")
    out.append("</tbody></table>")
    return "".join(out)


def convert(text: str, base: Path) -> str:
    lines = text.splitlines()
    out: list[str] = []
    i = 0
    paragraph: list[str] = []

    def flush() -> None:
        if paragraph:
            out.append(f"<p>{inline(' '.join(paragraph))}</p>")
            paragraph.clear()

    while i < len(lines):
        line = lines[i]
        stripped = line.strip()
        if not stripped:
            flush(); i += 1; continue
        if stripped.startswith("```"):
            flush()
            j = i + 1
            while j < len(lines) and not lines[j].strip().startswith("```"):
                j += 1
            code = "\n".join(lines[i + 1:j])
            out.append(f"<pre><code>{html.escape(code)}</code></pre>")
            i = j + 1
            continue
        if stripped.startswith(":::"):
            flush()
            head = stripped[3:].strip()
            kind, _, title = head.partition(" ")
            depth, j = 1, i + 1
            while j < len(lines):
                s = lines[j].strip()
                if s.startswith(":::") and s[3:].strip():
                    depth += 1
                elif s == ":::":
                    depth -= 1
                    if depth == 0:
                        break
                j += 1
            inner = convert("\n".join(lines[i + 1:j]), base)
            title_html = f'<div class="box-title">{inline(title)}</div>' if title else ""
            out.append(f'<div class="box {html.escape(kind)}">{title_html}{inner}</div>')
            i = j + 1
            continue
        match = re.match(r"^(#{1,4})\s+(.*)$", stripped)
        if match:
            flush()
            level, title = len(match.group(1)), match.group(2)
            out.append(f'<h{level} id="{slug(title)}">{inline(title)}</h{level}>')
            i += 1; continue
        if stripped.startswith("|"):
            flush()
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append(lines[i]); i += 1
            out.append(table_html(rows))
            continue
        image = re.match(r"^!\[(.*)\]\((.+)\)$", stripped)
        if image:
            flush()
            caption, path = image.group(1), (base / image.group(2)).resolve()
            out.append(f'<figure><img src="{path.as_uri()}" alt="{html.escape(caption)}">'
                       f"<figcaption>{inline(caption)}</figcaption></figure>")
            i += 1; continue
        if re.match(r"^(- |\d+\. )", stripped):
            flush()
            ordered = not stripped.startswith("- ")
            items = []
            while i < len(lines) and re.match(r"^(- |\d+\. )", lines[i].strip()):
                item = re.sub(r"^(- |\d+\. )", "", lines[i].strip())
                i += 1
                while i < len(lines) and lines[i].startswith("  ") and lines[i].strip() \
                        and not re.match(r"^(- |\d+\. )", lines[i].strip()):
                    item += " " + lines[i].strip(); i += 1
                items.append(f"<li>{inline(item)}</li>")
            tag = "ol" if ordered else "ul"
            out.append(f"<{tag}>{''.join(items)}</{tag}>")
            continue
        if re.match(r"^</?(div|p|nav|figure|figcaption|img|svg|section|h1)\b|^<!--", stripped):
            flush()
            # pictures in HTML lines are written relative to the source folder, like in Markdown
            out.append(re.sub(r'src="(?!file:|https?:)([^"]+)"',
                              lambda m: f'src="{(base / m.group(1)).resolve().as_uri()}"', line))
            i += 1; continue
        paragraph.append(stripped)
        i += 1
    flush()
    return "\n".join(out)


# ---------------------------------------------------------------- pages

def page(body: str, style: str, title: str) -> str:
    fonts = "".join(
        f'@font-face{{font-family:"Manrope";src:url("{(FONTS / f).as_uri()}");font-weight:{w};}}'
        for f, w in [("Manrope.ttf", "200 600"), ("Manrope-Bold.ttf", "700"), ("Manrope-ExtraBold.ttf", "800")])
    css = (STYLES / "base.css").read_text(encoding="utf-8") + (STYLES / style).read_text(encoding="utf-8")
    return (f'<!DOCTYPE html><html lang="tr"><head><meta charset="utf-8"><title>{html.escape(title)}</title>'
            f"<style>{fonts}{css}</style></head><body>{body}</body></html>")


def edge() -> Path:
    for place in EDGE_PLACES:
        if place.exists():
            return place
    sys.exit("Microsoft Edge bulunamadı. PDF oluşturmak için Edge gerekli.")


def finished(pdf: Path) -> bool:
    """A complete PDF ends with %%EOF."""
    return pdf.exists() and pdf.read_bytes()[-32:].rstrip().endswith(b"%%EOF")


def print_pdf(page_file: Path, pdf: Path) -> None:
    profile = BUILD / "edge-profile"
    command = [str(edge()), "--headless=new", "--disable-gpu", "--no-first-run", "--no-pdf-header-footer",
               "--generate-pdf-document-outline", f"--user-data-dir={profile}",
               f"--print-to-pdf={pdf}", page_file.as_uri()]
    if pdf.exists():
        pdf.unlink()
    subprocess.run(command, check=True, capture_output=True, timeout=180)
    # Edge may hand the work to another process and return before the file is there
    deadline = time.monotonic() + 60
    while not finished(pdf) and time.monotonic() < deadline:
        time.sleep(0.2)
    if not finished(pdf):
        sys.exit(f"PDF oluşturulamadı: {pdf.name}")


def number_contents(html_text: str, pdf: Path) -> str | None:
    """Writes the page of every section into the table of contents; None if pymupdf is missing."""
    try:
        import pymupdf
    except ImportError:
        return None
    titles = re.findall(r'<a class="toc-link" href="#([^"]+)" data-title="([^"]+)">', html_text)
    document = pymupdf.open(pdf)
    lines = [[line.strip() for line in p.get_text().splitlines()] for p in document]
    pages = {}
    for anchor, title in titles:
        wanted = html.unescape(title)
        # the contents come first, so the last page with the title as a whole line is the section itself
        found = [n for n, page_lines in enumerate(lines) if wanted in page_lines]
        if len(found) >= 2:
            pages[anchor] = found[-1] + 1
    document.close()
    missing = [a for a, _ in titles if a not in pages]
    if missing:
        sys.exit(f"İçindekiler için sayfa bulunamadı: {missing}")
    return re.sub(r'(<a class="toc-link" href="#([^"]+)" data-title="[^"]+">.*?</a>)<span class="toc-page"></span>',
                  lambda m: f'{m.group(1)}<span class="toc-page">{pages[m.group(2)]}</span>', html_text)


def contents(body: str) -> str:
    """A table of contents from the second-level headings, placed where the source says <!-- İÇİNDEKİLER -->."""
    entries = re.findall(r'<h2 id="([^"]+)">(.*?)</h2>', body)
    rows = "".join(
        f'<li><a class="toc-link" href="#{a}" data-title="{html.escape(re.sub("<[^>]+>", "", t))}">{t}</a>'
        f'<span class="toc-page"></span></li>' for a, t in entries)
    return body.replace("<!-- İÇİNDEKİLER -->", f'<nav class="toc"><h2 class="toc-title">İçindekiler</h2>'
                                                f'<ol>{rows}</ol></nav>')


def build(only: list[str]) -> list[Path]:
    """Builds every document, or only those whose PDF name contains one of the given words."""
    BUILD.mkdir(parents=True, exist_ok=True)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    made = []
    for source, style, name, title in DOCUMENTS:
        if only and not any(word.lower() in name.lower() for word in only):
            continue
        body = convert((SOURCE / source).read_text(encoding="utf-8"), SOURCE)
        body = contents(body)
        page_file = BUILD / (Path(name).stem + ".html")
        pdf = OUTPUT / name
        text = page(body, style, title)
        page_file.write_text(text, encoding="utf-8")
        print_pdf(page_file, pdf)
        if 'class="toc-link"' in text:
            numbered = number_contents(text, pdf)
            if numbered:
                page_file.write_text(numbered, encoding="utf-8")
                print_pdf(page_file, pdf)
        made.append(pdf)
        print(f"{pdf.relative_to(ROOT)}  {pdf.stat().st_size // 1024} KB")
    shutil.rmtree(BUILD / "edge-profile", ignore_errors=True)
    return made


if __name__ == "__main__":
    build(sys.argv[1:])
