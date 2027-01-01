#!/usr/bin/env python3
"""Render every concept with real Chromium and write PNGs + an overview sheet."""
import os
import pathlib
import sys

os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")
CHROME = "/tmp/browsertest/chromium"
ROOT = pathlib.Path(__file__).resolve().parent
OUT = ROOT / "renders"
OUT.mkdir(exist_ok=True)
STUDIO = ROOT / "Executing-Design-Studio.html"

from PIL import Image  # noqa: E402
from playwright.sync_api import sync_playwright  # noqa: E402

EDITIONS = ["classic", "vertex", "neon", "aura"]
CONCEPTS = ["A", "B", "C"]
CONCEPT_NAMES = {
    "classic": {"A": "today", "B": "daily-brief", "C": "organizer"},
    "vertex": {"A": "control-center", "B": "discipline-map", "C": "command-mode"},
    "neon": {"A": "live-timeline", "B": "time-orbit", "C": "active-session"},
    "aura": {"A": "living-landscape", "B": "daily-journal", "C": "mindful-focus"},
}


def launch(p):
    return p.chromium.launch(
        executable_path=CHROME,
        args=["--no-sandbox", "--disable-dev-shm-usage", "--font-render-hinting=none",
              "--force-color-profile=srgb", "--disable-lcd-text"],
        env={**os.environ, "LD_LIBRARY_PATH": "/tmp/browsertest/lib"},
    )


def set_state(page, **kw):
    page.evaluate("""(s) => {
        Object.assign(STUDIO, s);
        if (s.variant || s.concept) STUDIO.nav = CONCEPT_DEFAULT_NAV[STUDIO.variant];
        STUDIO.activeDest = 'today';
        STUDIO.sheetOpen = false;
        STUDIO.expanded = {};
        render();
    }""", kw)
    page.wait_for_timeout(120)


def main():
    with sync_playwright() as p:
        b = launch(p)
        page = b.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
        page.goto(STUDIO.as_uri())
        page.wait_for_timeout(600)
        page.evaluate("document.fonts.ready")
        page.evaluate("document.body.classList.add('is-fullscreen')")
        page.wait_for_timeout(300)

        # 12 concepts, dark + light (phone element only)
        for ed in EDITIONS:
            for c in CONCEPTS:
                for mode in ("dark", "light"):
                    set_state(page, variant=ed, concept=c, mode=mode, dataset="typical", viewport="390")
                    name = f"{ed}_{CONCEPT_NAMES[ed][c]}_{mode}.png"
                    page.screenshot(path=str(OUT / name))
                print("rendered", ed, c)

        page.set_viewport_size({"width": 390, "height": 844})
        # datasets for the recommended concept per edition (A)
        for ed in EDITIONS:
            for ds in ("empty", "heavy", "allDone", "overdue"):
                set_state(page, variant=ed, concept="A", mode="dark", dataset=ds, viewport="390")
                page.screenshot(path=str(OUT / f"{ed}_A_{ds}_dark.png"))

        # viewport widths
        for w in ("360", "412"):
            for ed in EDITIONS:
                page.set_viewport_size({"width": int(w), "height": 844})
                set_state(page, variant=ed, concept="A", mode="dark", dataset="typical", viewport=w)
                page.wait_for_timeout(120)
                page.screenshot(path=str(OUT / f"{ed}_A_{w}dp_dark.png"))

        b.close()

    build_overview()
    print("done")


def build_overview():
    """One contact sheet: 4 editions x 3 concepts, dark."""
    cell_w, cell_h = 390, 760
    pad = 18
    label_h = 46
    cols, rows = 3, 4
    W = pad + cols * (cell_w + pad)
    H = pad + rows * (cell_h + label_h + pad)
    sheet = Image.new("RGB", (W * 2, H * 2), "#0b0c10")
    from PIL import ImageDraw
    d = ImageDraw.Draw(sheet)
    for ri, ed in enumerate(EDITIONS):
        for ci, c in enumerate(CONCEPTS):
            p = OUT / f"{ed}_{CONCEPT_NAMES[ed][c]}_dark.png"
            if not p.exists():
                continue
            im = Image.open(p).convert("RGB")
            im = im.resize((cell_w * 2, cell_h * 2))
            x = pad * 2 + ci * (cell_w + pad) * 2
            y = pad * 2 + ri * (cell_h + label_h + pad) * 2
            sheet.paste(im, (x, y + label_h * 2))
            d.text((x + 6, y + 12), f"{ed.upper()} · {CONCEPT_NAMES[ed][c]}".upper(),
                   fill="#c9ccd9")
    out = ROOT / "renders" / "Executing-Concepts-Overview.png"
    sheet.save(out)
    print("overview", out, sheet.size)


if __name__ == "__main__":
    main()
