#!/usr/bin/env python3
"""Build the single-file offline EXECUTING Design Studio.

Inlines every stylesheet, script, icon set and font into one HTML document.
No CDN, no server, no network at open time.
"""
import base64
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent
SRC = ROOT / "src"
FONTS = ROOT / "fonts"

JS_ORDER = [
    "data.js",
    "icons.js",
    "nav.js",
    "core.js",
    "concepts-classic.js",
    "concepts-vertex.js",
    "concepts-neon.js",
    "concepts-aura.js",
    "studio.js",
    "studio-main.js",
]

CSS_ORDER = ["studio.css", "theme.css", "app.css", "concepts-classic.css", "concepts-vertex.css", "concepts-neon.css", "concepts-aura.css"]


def inline_fonts(css: str) -> str:
    def repl(m):
        name = m.group(1)
        path = FONTS / name
        if not path.exists():
            print("  ! missing font", name)
            return m.group(0)
        b64 = base64.b64encode(path.read_bytes()).decode("ascii")
        return f"data:font/woff2;base64,{b64}"
    return re.sub(r"FONTS/([A-Za-z0-9\-\.]+\.woff2)", repl, css)


def main() -> None:
    parts: list[str] = []
    for name in CSS_ORDER:
        css = (SRC / name).read_text()
        if name == "studio.css":
            css = inline_fonts(css)
        parts.append(css)

    js: list[str] = []
    for name in JS_ORDER:
        p = SRC / name
        if not p.exists():
            print("  ! missing script", name)
            continue
        js.append(f"/* ==== {name} ==== */\n" + p.read_text())

    shell = (SRC / "shell.html").read_text()

    css_blob = "\n".join(parts)
    js_blob = "\n".join(js)
    html = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
<meta name="color-scheme" content="dark light" />
<title>EXECUTING — Design Studio</title>
<style>
{css_blob}
</style>
</head>
<body>
<div class="studio">
{shell}
</div>
<script>
{js_blob}
</script>
</body>
</html>
"""
    out = ROOT / "Executing-Design-Studio.html"
    out.write_text(html)
    print(f"wrote {out} ({out.stat().st_size/1024:.0f} KB)")


if __name__ == "__main__":
    main()
