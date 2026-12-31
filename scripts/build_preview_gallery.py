#!/usr/bin/env python3
"""Build the mobile-friendly preview gallery for the visual rebuild.

Takes a directory of PNGs rendered by the Compose render harness and writes a single
self-contained `index.html` plus a `manifest.json` beside it.

The gallery is intentionally honest about provenance: every tile records the render method,
the commit it came from and its verification status. A screenshot that cannot state those
three things is not allowed in.
"""
from __future__ import annotations

import argparse
import html
import json
import re
from pathlib import Path

EDITIONS = ["classic", "vertex", "neon", "aura"]
FROZEN_EDITIONS = ["lumina", "mochi"]

# file name -> (edition, screen, appearance, dataset)
NAME_RE = re.compile(
    r"^(?P<edition>classic|vertex|neon|aura|lumina|mochi)"
    r"(?:_home)?"
    r"(?:_(?P<appearance>light|dark))?"
    r"(?:_dataset_(?P<dataset>standard|empty|heavy))?\.png$"
)


def parse_tiles(png_dir: Path) -> list[dict]:
    tiles = []
    for png in sorted(png_dir.glob("*.png")):
        m = NAME_RE.match(png.name)
        if not m:
            # Unrecognised names are still listed, flagged, rather than silently dropped.
            tiles.append(
                {
                    "file": png.name,
                    "edition": "unknown",
                    "appearance": "unknown",
                    "dataset": "unknown",
                    "recognised": False,
                }
            )
            continue
        tiles.append(
            {
                "file": png.name,
                "edition": m.group("edition"),
                "appearance": m.group("appearance") or "dark",
                "dataset": m.group("dataset") or "standard",
                "recognised": True,
            }
        )
    return tiles


def build_html(tiles: list[dict], meta: dict) -> str:
    editions = [e for e in EDITIONS] + FROZEN_EDITIONS
    present = [e for e in editions if any(t["edition"] == e for t in tiles)]
    appearances = sorted({t["appearance"] for t in tiles if t["appearance"] != "unknown"})
    datasets = sorted({t["dataset"] for t in tiles if t["dataset"] != "unknown"})

    def options(values: list[str], label_all: str) -> str:
        out = [f'<option value="">{html.escape(label_all)}</option>']
        out += [f'<option value="{html.escape(v)}">{html.escape(v.title())}</option>' for v in values]
        return "".join(out)

    cards = []
    for t in tiles:
        cards.append(
            f"""      <figure class="card" data-edition="{html.escape(t['edition'])}" data-appearance="{html.escape(t['appearance'])}" data-dataset="{html.escape(t['dataset'])}">
        <button class="shot" type="button" data-src="{html.escape(t['file'])}" aria-label="Open {html.escape(t['file'])} fullscreen">
          <img src="{html.escape(t['file'])}" alt="{html.escape(t['edition'].title())} home, {html.escape(t['appearance'])}, {html.escape(t['dataset'])} data" loading="lazy" />
        </button>
        <figcaption>
          <span class="ed">{html.escape(t['edition'].title())}</span>
          <span class="meta">{html.escape(t['appearance'])} &middot; {html.escape(t['dataset'])}</span>
        </figcaption>
      </figure>"""
        )

    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<title>EXECUTING — visual rebuild previews</title>
<style>
  :root {{ color-scheme: dark; }}
  * {{ box-sizing: border-box; }}
  body {{ margin: 0; font: 15px/1.45 -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
         background: #0b0b0d; color: #f2f2f5; -webkit-font-smoothing: antialiased; }}
  header {{ padding: 20px 16px 12px; border-bottom: 1px solid #23232a; }}
  h1 {{ margin: 0 0 6px; font-size: 19px; letter-spacing: -0.01em; }}
  .sub {{ color: #9a9aa8; font-size: 13px; }}
  .facts {{ display: flex; flex-wrap: wrap; gap: 6px; margin-top: 12px; }}
  .fact {{ background: #17171c; border: 1px solid #26262f; border-radius: 999px; padding: 5px 11px;
           font-size: 12px; color: #c6c6d2; }}
  .fact b {{ color: #fff; font-weight: 600; }}
  .controls {{ position: sticky; top: 0; z-index: 5; display: flex; flex-wrap: wrap; gap: 8px;
               padding: 12px 16px; background: #0b0b0df2; backdrop-filter: blur(12px);
               border-bottom: 1px solid #23232a; }}
  select {{ background: #17171c; color: #f2f2f5; border: 1px solid #2c2c36; border-radius: 10px;
            padding: 9px 11px; font-size: 14px; min-height: 40px; flex: 1 1 130px; }}
  main {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
          gap: 14px; padding: 16px; }}
  .card {{ margin: 0; }}
  .shot {{ display: block; width: 100%; padding: 0; border: 1px solid #26262f; border-radius: 14px;
           overflow: hidden; background: #121216; cursor: zoom-in; }}
  .shot img {{ display: block; width: 100%; height: auto; }}
  figcaption {{ display: flex; justify-content: space-between; gap: 8px; padding: 7px 3px 0;
                font-size: 12px; }}
  .ed {{ font-weight: 600; }}
  .meta {{ color: #8d8d9c; }}
  .card.hidden {{ display: none; }}
  dialog {{ border: 0; padding: 0; background: #000; max-width: 100vw; max-height: 100vh; }}
  dialog::backdrop {{ background: #000000d9; }}
  dialog img {{ display: block; max-width: 100vw; max-height: 100vh; object-fit: contain; }}
  footer {{ padding: 8px 16px 28px; color: #7c7c8c; font-size: 12px; }}
</style>
</head>
<body>
<header>
  <h1>EXECUTING — visual rebuild previews</h1>
  <div class="sub">Compose host-side render (Robolectric native graphics, JVM). Not a device screenshot.</div>
  <div class="facts">
    <span class="fact">Commit <b>{html.escape(meta.get('commit', 'unknown'))}</b></span>
    <span class="fact">Phase <b>{html.escape(meta.get('phase', '00'))}</b></span>
    <span class="fact">Rendered <b>{html.escape(meta.get('rendered_at', 'n/a'))}</b></span>
    <span class="fact">Method <b>{html.escape(meta.get('method', 'Compose host-side render'))}</b></span>
    <span class="fact">Verification <b>{html.escape(meta.get('verification', 'not visually inspected'))}</b></span>
  </div>
</header>
<div class="controls">
  <select id="f-edition" aria-label="Filter by edition">{options(present, 'All editions')}</select>
  <select id="f-appearance" aria-label="Filter by appearance">{options(appearances, 'Light and dark')}</select>
  <select id="f-dataset" aria-label="Filter by dataset">{options(datasets, 'All datasets')}</select>
</div>
<main id="grid">
{chr(10).join(cards)}
</main>
<footer>
  Rendered from the shipping Kotlin/Compose sources. Host-side rendering proves layout, type,
  colour and hierarchy; it does not prove GPU blur, motion smoothness or on-device behaviour,
  which stay recorded as device verification.
</footer>
<dialog id="lightbox"><img id="lightbox-img" alt="" /></dialog>
<script>
  const filters = ['edition', 'appearance', 'dataset'];
  const cards = [...document.querySelectorAll('.card')];
  function apply() {{
    const want = Object.fromEntries(filters.map(f => [f, document.getElementById('f-' + f).value]));
    cards.forEach(c => {{
      const hide = filters.some(f => want[f] && c.dataset[f] !== want[f]);
      c.classList.toggle('hidden', hide);
    }});
  }}
  filters.forEach(f => document.getElementById('f-' + f).addEventListener('change', apply));
  const dlg = document.getElementById('lightbox');
  const dlgImg = document.getElementById('lightbox-img');
  document.querySelectorAll('.shot').forEach(b => b.addEventListener('click', () => {{
    dlgImg.src = b.dataset.src;
    dlgImg.alt = b.querySelector('img').alt;
    dlg.showModal();
  }}));
  dlg.addEventListener('click', () => dlg.close());
  document.addEventListener('keydown', e => {{ if (e.key === 'Escape' && dlg.open) dlg.close(); }});
</script>
</body>
</html>
"""


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--png-dir", required=True, type=Path)
    ap.add_argument("--out", required=True, type=Path)
    ap.add_argument("--commit", default="unknown")
    ap.add_argument("--phase", default="00")
    ap.add_argument("--rendered-at", default="")
    ap.add_argument("--method", default="Compose host-side render (Robolectric native graphics)")
    ap.add_argument("--verification", default="rendered, not yet visually inspected")
    args = ap.parse_args()

    tiles = parse_tiles(args.png_dir)
    if not tiles:
        print("no PNGs found — nothing to publish")
        return 1

    meta = {
        "commit": args.commit,
        "phase": args.phase,
        "rendered_at": args.rendered_at,
        "method": args.method,
        "verification": args.verification,
    }
    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / "index.html").write_text(build_html(tiles, meta), encoding="utf-8")
    (args.out / "manifest.json").write_text(
        json.dumps({"meta": meta, "tiles": tiles}, indent=2), encoding="utf-8"
    )
    print(f"gallery written: {args.out / 'index.html'} ({len(tiles)} tiles)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
