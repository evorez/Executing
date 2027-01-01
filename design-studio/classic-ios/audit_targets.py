#!/usr/bin/env python3
"""Touch-target audit for the CLASSIC iOS prototype.

Spec floor: 48dp. Runs at 360dp (the narrowest supported width) and checks
every interactive element on: complete targets, and records every violation
with its box so the report can name them precisely.
"""
import os
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent
HTML = ROOT / "Executing-Classic-iOS-Prototype.html"

os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")
from playwright.sync_api import sync_playwright  # noqa: E402

CHROMIUM = "/tmp/browsertest/chromium"
INTERACTIVE = (".check, .row-main, .week-day, .group-head, .more-btn, .tab, .fab, "
               ".start-btn, .undo-btn, .sheet-btn, .sheet-input, .segment button, "
               ".pop button, .week-day")

JS = """(sel) => {
  const out = [];
  document.querySelectorAll(sel).forEach(el => {
    if (!el.getClientRects().length) return;                 // not rendered
    const r = el.getBoundingClientRect();
    if (r.width === 0 && r.height === 0) return;
    const cs = getComputedStyle(el);
    if (cs.visibility === 'hidden' || cs.display === 'none' || cs.pointerEvents === 'none') return;
    out.push({
      cls: (el.className || el.tagName).toString().slice(0, 40),
      text: (el.innerText || el.getAttribute('aria-label') || '').trim().slice(0, 28),
      w: +r.width.toFixed(1), h: +r.height.toFixed(1),
    });
  });
  return out;
}"""


def run(view, page):
    page.evaluate("""(v) => { STUDIO.view = v; STUDIO.dataset = 'typical';
        STUDIO.selectedDay = REF.iso; STUDIO.overrides = {}; STUDIO.added = [];
        STUDIO.theme = 'light'; buildStudio(); render(); }""", view)
    page.wait_for_timeout(260)
    return page.evaluate(JS, INTERACTIVE)


def main() -> int:
    rows = []
    with sync_playwright() as p:
        browser = p.chromium.launch(
            executable_path=CHROMIUM,
            args=["--no-sandbox", "--disable-dev-shm-usage", "--font-render-hinting=none"],
        )
        page = browser.new_page(viewport={"width": 360, "height": 800})
        page.goto(HTML.as_uri() + "?chrome=0")
        page.wait_for_timeout(400)
        for view in ("today", "brief", "organizer", "focus"):
            for t in run(view, page):
                t["view"] = view
                rows.append(t)
        # expanded surfaces: sheet, popover, expanded Completed, undo pill
        page.evaluate("""() => { STUDIO.view='today'; render();
            document.querySelector('[data-act="quickadd"]').click(); }""")
        page.wait_for_timeout(420)
        for t in page.evaluate(JS, INTERACTIVE):
            t["view"] = "sheet"; rows.append(t)
        page.evaluate("""() => { STUDIO.sheetOpen = false;
            document.querySelector('[data-act="pop"]').click(); }""")
        page.wait_for_timeout(260)
        for t in page.evaluate(JS, ".pop button"):
            t["view"] = "popover"; rows.append(t)
        page.evaluate("""() => { STUDIO.popOpen = false;
            document.querySelector('.card[data-group="completed"] .group-head').click();
            document.querySelector('.row[data-id="reading"] .check').click(); }""")
        page.wait_for_timeout(260)
        for t in page.evaluate(JS, INTERACTIVE):
            t["view"] = "undo"; rows.append(t)
        browser.close()

    small = [r for r in rows if r["w"] < 48 or r["h"] < 48]
    print(f"{len(rows)} interactive boxes measured at 360dp")
    print(f"{len(small)} below the 48dp floor\n")
    for r in small:
        print(f"  {r['view']:10s} {r['cls'][:34]:34s} {r['w']:5.1f} x {r['h']:5.1f}  {r['text']}")
    return 1 if small else 0


if __name__ == "__main__":
    sys.exit(main())
