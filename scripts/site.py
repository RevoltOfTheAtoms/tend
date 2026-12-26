#!/usr/bin/env python3
"""Fills site/index.html in from README.md and gradle.properties, so the website never needs its own edits.

    python scripts/site.py    writes the finished site to build/site

Each {{name}} in site/index.html is one piece of text found below. For a feature, the site shows the first line
of its README bullet; lines after it are detail for the README only. If a piece goes missing, this stops with
its name rather than publish a page with a gap.
"""
import html
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "build" / "site"
readme = (ROOT / "README.md").read_text(encoding="utf-8")


def find(name, pattern, text=readme):
    match = re.search(pattern, text, re.MULTILINE | re.DOTALL)
    if not match:
        raise SystemExit(f"site.py: can't find the {name}. If its wording moved, update the pattern in scripts/site.py.")
    return match.group(1)


def plain(markdown):
    """Markdown as page text: links keep their words, * and ` marks go, and HTML characters are escaped."""
    text = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", markdown)
    text = re.sub(r"[*`]", "", text)
    return html.escape(" ".join(text.split()), quote=True)


def feature(name, text):
    text = plain(text)
    return f"      <li><h3>{plain(name)}</h3><p>{text[0].upper()}{text[1:]}</p></li>"


features = re.findall(r"^- \*\*(.+?)\*\*: (.+)$", find("features", r"^## What it does\n(.+?)^## "), re.MULTILINE)
if not features:
    raise SystemExit("site.py: README.md has no '- **Name**: text' lines under What it does.")

# The alpha note is optional: take it out of the README when Tend leaves alpha, and the site drops it too.
stage = re.search(r"^> \[!NOTE\]\n> (.+?) See \[", readme, re.MULTILINE | re.DOTALL)

words = {
    "headline": plain(find("headline", r"^  (A private notebook.+?)\.?$")),
    "who": plain(find("line saying who it's for", r"^(Tend is for .+?\.)\s")),
    "lead": plain(find("introduction", r"^Tend is for .+?\.\s(.+?)\n\n")),
    "android": plain(find("Android version", r"^On an Android ([\d.]+) or newer")),
    "version": plain(find("version", r"^tendVersion=(\S+)", (ROOT / "gradle.properties").read_text(encoding="utf-8"))),
    "features": "\n".join(feature(*f) for f in features),
    "privacy": plain(find("privacy text", r"^Everything stays on the phone\. (.+?)\n\n")),
    "advice": plain(find("medical advice note", r"^(Tend's guidance is .+?)\n\n")),
    "stage": plain(stage.group(1).replace("\n>", " ")) + " " if stage else "",
}

page = (ROOT / "site" / "index.html").read_text(encoding="utf-8")
unknown = set(re.findall(r"\{\{(\w+)\}\}", page)) ^ set(words)
if unknown:
    raise SystemExit(f"site.py: only in site/index.html or only in this script: {', '.join(sorted(unknown))}")
page = re.sub(r"\{\{(\w+)\}\}", lambda m: words[m.group(1)], page)

shutil.rmtree(OUT, ignore_errors=True)
shutil.copytree(ROOT / "site", OUT, ignore=shutil.ignore_patterns("README.md"))
(OUT / "index.html").write_text(page, encoding="utf-8")
print(f"Tend {words['version']}, {len(features)} features: {OUT.relative_to(ROOT).as_posix()}")
