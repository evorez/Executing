#!/usr/bin/env python3
"""Inline the studio woff2 fonts into the CLASSIC iOS prototype.

Reads design-studio/classic-ios/prototype.html and writes
design-studio/classic-ios/Executing-Classic-iOS-Prototype.html
as a single offline file.
"""
import base64
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent
FONTS = ROOT.parent / "fonts"
SRC = ROOT / "prototype.html"
OUT = ROOT / "Executing-Classic-iOS-Prototype.html"

FONT_FACES = [
    ("Inter", 400, "normal", "inter-latin-400-normal.woff2"),
    ("Inter", 500, "normal", "inter-latin-500-normal.woff2"),
    ("Inter", 600, "normal", "inter-latin-600-normal.woff2"),
    ("Inter", 700, "normal", "inter-latin-700-normal.woff2"),
]


def font_css() -> str:
    blocks = []
    for family, weight, style, name in FONT_FACES:
        path = FONTS / name
        if not path.exists():
            print("  ! missing font", name)
            continue
        b64 = base64.b64encode(path.read_bytes()).decode("ascii")
        blocks.append(
            "@font-face{font-family:'%s';font-style:%s;font-weight:%d;font-display:swap;"
            "src:url(data:font/woff2;base64,%s) format('woff2');}"
            % (family, style, weight, b64)
        )
    return "\n".join(blocks)


def main() -> None:
    html = SRC.read_text()
    html = html.replace("/*__FONTS__*/", font_css())
    OUT.write_text(html)
    print("wrote", OUT, f"{OUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
