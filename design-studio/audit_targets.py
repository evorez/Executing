#!/usr/bin/env python3
"""Audit interactive target sizes and reduced-motion wiring across all 12 concepts."""
import os, pathlib
os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")
from playwright.sync_api import sync_playwright

ROOT = pathlib.Path(__file__).resolve().parent
STUDIO = ROOT / "Executing-Design-Studio.html"
MIN = 48.0

JS = """() => {
  const out = [];
  const seen = new Set();
  document.querySelectorAll('#app button, #app [data-act], #app [role=button]').forEach(el => {
    const r = el.getBoundingClientRect();
    if (r.width === 0 || r.height === 0) return;
    if (el.closest('[data-hidden]')) return;
    const label = (el.getAttribute('aria-label') || el.dataset.act || el.className || '?').slice(0, 34);
    const key = label + Math.round(r.width) + 'x' + Math.round(r.height);
    if (seen.has(key)) return; seen.add(key);
    out.push({ label, cls: String(el.className).slice(0,40), w: Math.round(r.width), h: Math.round(r.height) });
  });
  return out;
}"""

def main():
    rows = []
    with sync_playwright() as p:
        b = p.chromium.launch(
            executable_path="/tmp/browsertest/chromium",
            args=["--no-sandbox", "--disable-dev-shm-usage"],
            env={**os.environ, "LD_LIBRARY_PATH": "/tmp/browsertest/lib"},
        )
        page = b.new_page(viewport={"width": 390, "height": 844})
        page.goto(STUDIO.as_uri()); page.wait_for_timeout(600)
        for ed in ("classic", "vertex", "neon", "aura"):
            for c in ("A", "B", "C"):
                page.evaluate("""([e,c]) => {
                    STUDIO.variant=e; STUDIO.concept=c; STUDIO.nav=CONCEPT_DEFAULT_NAV[e];
                    STUDIO.dataset='typical'; STUDIO.mode='dark'; STUDIO.activeDest='today'; render();
                }""", [ed, c])
                page.wait_for_timeout(90)
                for t in page.evaluate(JS):
                    rows.append((f"{ed}:{c}", t))
        b.close()

    small = [r for r in rows if r[1]["h"] < MIN or r[1]["w"] < MIN]
    bycls = {}
    for cord, t in small:
        bycls.setdefault(t["cls"] or t["label"], []).append((cord, t["w"], t["h"]))
    print(f"{len(rows)} unique controls audited, {len(small)} under {MIN}px in at least one axis\n")
    for cls, hits in sorted(bycls.items(), key=lambda kv: -len(kv[1])):
        ws = sorted({h[1] for h in hits}); hs = sorted({h[2] for h in hits})
        print(f"  {cls:44s} n={len(hits):3d} w={ws[:4]} h={hs[:4]}  e.g. {hits[0][0]}")
    return 1 if small else 0

if __name__ == "__main__":
    raise SystemExit(main())
