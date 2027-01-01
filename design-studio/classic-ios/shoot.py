#!/usr/bin/env python3
"""Render the CLASSIC iOS prototype at 360 / 390 / 412 dp, light + dark,
plus the 5 dataset states, the 1.3x font-scale stress and a grayscale pass.

Uses the sandbox's prebuilt chromium in /tmp/browsertest (non-persistent).
"""
import os
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent
HTML = ROOT / "Executing-Classic-iOS-Prototype.html"
OUT = ROOT / "renders"
OUT.mkdir(exist_ok=True)

os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")

from playwright.sync_api import sync_playwright  # noqa: E402

CHROMIUM = "/tmp/browsertest/chromium"


def shot(page, name):
    path = OUT / f"{name}.png"
    page.screenshot(path=str(path))
    print("  ", path.name, path.stat().st_size // 1024, "KB")


def main() -> None:
    url = HTML.as_uri()
    with sync_playwright() as p:
        browser = p.chromium.launch(
            executable_path=CHROMIUM,
            args=["--no-sandbox", "--disable-dev-shm-usage", "--font-render-hinting=none"],
        )
        # ---------- device widths ----------
        for w, h, tag in [(360, 800, "360dp"), (390, 844, "390dp"), (412, 892, "412dp")]:
            page = browser.new_page(viewport={"width": w, "height": h}, device_scale_factor=2)
            page.goto(url + "?chrome=0")
            page.wait_for_timeout(350)
            for theme in ("light", "dark"):
                page.evaluate(
                    """(theme) => {
                        STUDIO.theme = theme; STUDIO.view = 'today';
                        STUDIO.selectedDay = REF.iso; STUDIO.dataset = 'typical';
                        buildStudio(); render();
                    }""",
                    theme,
                )
                page.wait_for_timeout(240)
                shot(page, f"today_{tag}_{theme}")
            page.close()

        # ---------- the two other views, dark 390 ----------
        page = browser.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
        page.goto(url + "?chrome=0")
        page.wait_for_timeout(300)
        for theme in ("light", "dark"):
            for v in ("brief", "organizer"):
                page.evaluate(
                    """([theme, v]) => {
                        STUDIO.theme = theme; STUDIO.dataset = 'typical';
                        STUDIO.view = v; STUDIO.selectedDay = REF.iso;
                        buildStudio(); render();
                    }""",
                    [theme, v],
                )
                page.wait_for_timeout(240)
                shot(page, f"{v}_390dp_{theme}")

        # ---------- 5 dataset states, dark 390, today ----------
        for key in ("empty", "heavy", "allDone", "overdue"):
            page.evaluate(
                """(key) => {
                    STUDIO.theme = 'dark'; STUDIO.dataset = key;
                    STUDIO.view = 'today'; STUDIO.selectedDay = REF.iso;
                    STUDIO.overrides = {}; STUDIO.added = [];
                    buildStudio(); render();
                }""",
                key,
            )
            page.wait_for_timeout(240)
            shot(page, f"dataset_{key}_390dp_dark")

        # ---------- the lifted pill, frozen mid-flight ----------
        # BitChord inflates the selection pill past the bar while it travels;
        # the lens is frozen here at 40% of the trip so the state is visible.
        for theme in ("light", "dark"):
            page.evaluate(
                """(theme) => {
                    STUDIO.theme = theme; STUDIO.dataset = 'typical';
                    STUDIO.view = 'today'; STUDIO.selectedDay = REF.iso;
                    buildStudio(); render();
                    /* renderDock queues a snap on the next frame; freeze after it */
                    return new Promise(res => requestAnimationFrame(() => requestAnimationFrame(() => {
                        PILL.running = false;
                        PILL.lifting = true; PILL.liftTarget = 1;
                        PILL.from = 0; PILL.target = 1; PILL.x = 0.42; PILL.v = 0;
                        PILL.liftX = 1; PILL.liftY = 1;
                        paintPill();
                        res(true);
                    })));
                }""",
                theme,
            )
            page.wait_for_timeout(220)
            shot(page, f"dock_lift_390dp_{theme}")
            page.evaluate("() => { PILL.lifting = false; PILL.liftTarget = 0; PILL.liftX = 0; PILL.liftY = 0; PILL.x = 0; PILL.target = 0; paintPill(); }")

        # ---------- focus view ----------
        page.evaluate("""() => { STUDIO.theme='dark'; STUDIO.dataset='typical';
            STUDIO.view='focus'; STUDIO.focusId='recall'; buildStudio(); render(); }""")
        page.wait_for_timeout(240)
        shot(page, "focus_390dp_dark")

        # ---------- sheet (quick add) ----------
        page.evaluate("""() => { STUDIO.theme='dark'; STUDIO.view='today';
            STUDIO.selectedDay=REF.iso; buildStudio(); render();
            document.querySelector('[data-act="quickadd"]').click(); }""")
        page.wait_for_timeout(420)
        shot(page, "quickadd_390dp_dark")
        page.evaluate("""() => { STUDIO.theme='light'; buildStudio(); render();
            document.querySelector('[data-act="quickadd"]').click(); }""")
        page.wait_for_timeout(420)
        shot(page, "quickadd_390dp_light")

        # ---------- font scale 1.3x stress ----------
        for theme in ("light", "dark"):
            page.goto(url + "?chrome=0&fs=1.3")
            page.wait_for_timeout(320)
            page.evaluate(
                """(theme) => {
                    STUDIO.theme = theme; STUDIO.view = 'today';
                    STUDIO.selectedDay = REF.iso; STUDIO.dataset = 'typical';
                    buildStudio(); render();
                }""",
                theme,
            )
            page.wait_for_timeout(260)
            shot(page, f"fontscale130_390dp_{theme}")
        page.close()

        # ---------- grayscale pass ----------
        page = browser.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
        page.goto(url + "?chrome=0&fs=1")
        page.wait_for_timeout(320)
        page.add_style_tag(content="""
            html[data-theme='light'] { --accent: #555 !important; --accent-soft: #ddd !important; }
            html[data-theme='dark']  { --accent: #bbb !important; --accent-soft: #333 !important; }
            .done { color: #777 !important; }
            .row[data-state='COMPLETED'] .row-meta,
            .row[data-state='INTENTIONALLY_SKIPPED'] .row-meta,
            .row[data-state='MISSED'] .row-meta,
            .row[data-state='PARTIALLY_COMPLETED'] .row-meta { color: var(--text-2) !important; }
        """)
        for theme in ("light", "dark"):
            for v in ("today", "organizer"):
                page.evaluate(
                    """([theme, v]) => {
                        STUDIO.theme = theme; STUDIO.view = v;
                        STUDIO.selectedDay = REF.iso; STUDIO.dataset = 'heavy';
                        STUDIO.overrides = {}; STUDIO.added = [];
                        buildStudio(); render();
                    }""",
                    [theme, v],
                )
                page.wait_for_timeout(240)
                shot(page, f"grayscale_{v}_390dp_{theme}")
        page.close()

        browser.close()
    print("done →", OUT)


if __name__ == "__main__":
    main()
