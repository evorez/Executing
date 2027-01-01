#!/usr/bin/env python3
"""Interaction test: drive the studio in real Chromium and assert behaviour."""
import os
import pathlib

os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")
CHROME = "/tmp/browsertest/chromium"
ROOT = pathlib.Path(__file__).resolve().parent
STUDIO = ROOT / "Executing-Design-Studio.html"

from playwright.sync_api import sync_playwright  # noqa: E402

FAILS = []


def check(name, cond, extra=""):
    print(("PASS " if cond else "FAIL ") + name + (f"  [{extra}]" if extra and not cond else ""))
    if not cond:
        FAILS.append(name)


def state(page, path):
    return page.evaluate(f"(() => {{ {path} }})()")


def main():
    with sync_playwright() as p:
        b = p.chromium.launch(
            executable_path=CHROME,
            args=["--no-sandbox", "--disable-dev-shm-usage"],
            env={**os.environ, "LD_LIBRARY_PATH": "/tmp/browsertest/lib"},
        )
        page = b.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=1)
        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))
        page.goto(STUDIO.as_uri())
        page.wait_for_timeout(600)

        # initial state
        check("boots to classic A dark typical",
              page.evaluate("STUDIO.variant === 'classic' && STUDIO.concept === 'A'"))

        # 1. complete a task
        before = page.evaluate("daySummary().completed")
        page.evaluate("document.querySelector('[data-act=\"toggle\"][data-id=\"project\"]').click()")
        page.wait_for_timeout(120)
        after = page.evaluate("daySummary().completed")
        check("completing a task increments completed", after == before + 1, f"{before}->{after}")

        # 2. undo
        page.evaluate("document.querySelector('[data-act=\"toggle\"][data-id=\"project\"]').click()")
        page.wait_for_timeout(100)
        check("re-toggling returns to the prior count",
              page.evaluate("daySummary().completed") == before)

        # 3. skip
        page.evaluate("document.querySelector('[data-act=\"row\"][data-id=\"project\"]').click()")
        page.wait_for_timeout(100)
        check("row expands to show actions", page.evaluate("!!STUDIO.expanded['project']"))
        page.evaluate("document.querySelector('[data-act=\"skip\"][data-id=\"project\"]').click()")
        page.wait_for_timeout(100)
        check("skip marks state INTENTIONALLY_SKIPPED",
              page.evaluate("currentActivities().find(a=>a.id==='project').state") == "INTENTIONALLY_SKIPPED")
        check("skipped is excluded from the denominator",
              page.evaluate("daySummary().scheduled") == 5,
              str(page.evaluate("daySummary().scheduled")))

        # 4. quick capture
        page.evaluate("document.querySelector('[data-act=\"quickadd\"]').click()")
        page.wait_for_timeout(200)
        check("quick capture sheet opens", page.evaluate("STUDIO.sheetOpen"))
        page.fill("#capture-input", "Test capture")
        page.evaluate("document.querySelector('[data-act=\"addtask\"]').click()")
        page.wait_for_timeout(150)
        check("added task appears",
              page.evaluate("currentActivities().some(a=>a.title==='Test capture')"))
        check("sheet closes after adding", not page.evaluate("STUDIO.sheetOpen"))

        # 5. navigation
        page.evaluate("document.querySelector('[data-act=\"nav\"][data-dest=\"stats\"]').click()")
        page.wait_for_timeout(150)
        check("nav switches destination", page.evaluate("STUDIO.activeDest") == "stats")
        check("placeholder destination renders",
              page.evaluate("document.querySelector('.eyebrow').textContent") == "Prototype destination")
        page.evaluate("document.querySelector('[data-act=\"nav\"][data-dest=\"today\"]').click()")
        page.wait_for_timeout(150)
        check("nav returns to today", page.evaluate("STUDIO.activeDest") == "today")

        # 6. studio controls: switch edition / concept / mode / dataset
        page.evaluate("document.querySelector('[data-set=\"variant\"][data-value=\"aura\"]').click()")
        page.wait_for_timeout(200)
        check("edition switch works", page.evaluate("STUDIO.variant") == "aura")
        check("aura renders a real landscape",
              page.evaluate("!!document.querySelector('.aura-land')"))
        page.evaluate("document.querySelector('[data-set=\"concept\"][data-value=\"B\"]').click()")
        page.wait_for_timeout(200)
        check("concept switch works", page.evaluate("STUDIO.concept") == "B")
        page.evaluate("document.querySelector('[data-set=\"mode\"][data-value=\"light\"]').click()")
        page.wait_for_timeout(150)
        check("appearance switch works", page.evaluate("STUDIO.mode") == "light")
        page.evaluate("document.querySelector('[data-set=\"dataset\"][data-value=\"empty\"]').click()")
        page.wait_for_timeout(200)
        check("dataset switch clears overrides",
              page.evaluate("Object.keys(STUDIO.overrides).length === 0 && STUDIO.added.length === 0"))
        check("empty dataset shows the empty state",
              page.evaluate("!!document.querySelector('#app [class*=empty]')"))
        check("empty dataset shows no invented metrics",
              page.evaluate("daySummary().pct === null"))
        page.evaluate("document.querySelector('[data-set=\"dataset\"][data-value=\"typical\"]').click()")
        page.wait_for_timeout(150)

        # 7. all-done + overdue datasets
        page.evaluate("document.querySelector('[data-set=\"dataset\"][data-value=\"allDone\"]').click()")
        page.wait_for_timeout(150)
        check("all-done gives 100%", page.evaluate("daySummary().pct") == 100)
        page.evaluate("document.querySelector('[data-set=\"dataset\"][data-value=\"overdue\"]').click()")
        page.wait_for_timeout(150)
        check("overdue dataset contains MISSED items",
              page.evaluate("currentActivities().some(a=>a.state==='MISSED')"))

        # 8. reset
        page.evaluate("document.querySelector('[data-action=\"reset\"]').click()")
        page.wait_for_timeout(150)
        check("reset clears overrides", page.evaluate("Object.keys(STUDIO.overrides).length === 0"))
        check("reset keeps the selected edition", page.evaluate("STUDIO.variant") == "aura")

        # 9. every concept renders without errors for every edition
        for ed in ("classic", "vertex", "neon", "aura"):
            for c in ("A", "B", "C"):
                page.evaluate("""([e,c]) => {
                    STUDIO.variant = e; STUDIO.concept = c; STUDIO.dataset='typical';
                    STUDIO.mode='dark'; STUDIO.activeDest='today'; STUDIO.sheetOpen=false;
                    STUDIO.nav = CONCEPT_DEFAULT_NAV[e]; render();
                }""", [ed, c])
                page.wait_for_timeout(60)
                has = page.evaluate("document.querySelector('#app').children.length > 0")
                check(f"renders {ed}:{c}", has)

        # 10. nav styles all render
        for n in ("glass", "dock", "rail"):
            page.evaluate("(n)=>{STUDIO.nav=n; STUDIO.variant='classic'; STUDIO.concept='A'; render();}", n)
            page.wait_for_timeout(80)
            check(f"nav style {n} renders", page.evaluate(f"!!document.querySelector('.nv--{n}')"))

        # 11. compare / favourites / reduced motion / labels
        page.evaluate("document.querySelector('[data-action=\"compare\"]').click()")
        page.wait_for_timeout(100)
        check("before/after toggles", page.evaluate("STUDIO.compareOriginal"))
        page.evaluate("document.querySelector('[data-action=\"compare\"]').click()")
        page.evaluate("document.querySelector('[data-action=\"labels\"]').click()")
        page.wait_for_timeout(100)
        check("nav labels toggle adds class", page.evaluate("!!document.querySelector('.nv--labels')"))
        page.evaluate("document.querySelector('[data-action=\"reduced\"]').click()")
        page.wait_for_timeout(100)
        check("reduced motion sets the flag", page.evaluate("STUDIO.reducedMotion"))

        # 11b. pickday + startfocus + focus screen
        page.evaluate("""() => {
            STUDIO.variant='vertex'; STUDIO.concept='B'; STUDIO.dataset='typical';
            STUDIO.mode='dark'; STUDIO.activeDest='today'; STUDIO.selectedDay='2027-01-15'; render();
        }""")
        page.wait_for_timeout(150)
        page.evaluate("document.querySelector('[data-act=\"pickday\"]').click()")
        page.wait_for_timeout(150)
        check("pickday changes the selected day",
              page.evaluate("STUDIO.selectedDay !== '2027-01-15'"),
              str(page.evaluate("STUDIO.selectedDay")))
        page.evaluate("STUDIO.selectedDay='2027-01-15'; render();")
        page.evaluate("""() => {
            STUDIO.variant='classic'; STUDIO.concept='B'; STUDIO.dataset='typical'; render();
        }""")
        page.wait_for_timeout(150)
        page.evaluate("document.querySelector('[data-act=\"startfocus\"]').click()")
        page.wait_for_timeout(200)
        check("start focus opens the Focus destination",
              page.evaluate("STUDIO.activeDest") == "focus")
        check("focus screen renders a timer",
              page.evaluate("!!document.querySelector('.focus-card .focus-time')"))
        check("focus screen names the activity",
              len(page.evaluate("document.querySelector('.focus-title').textContent").strip()) > 3)
        page.evaluate("document.querySelector('[data-act=\"nav\"][data-dest=\"today\"]').click()")
        page.wait_for_timeout(150)
        check("back to today from focus", page.evaluate("STUDIO.activeDest") == "today")

        # 11c. compare layer shows real content
        page.evaluate("document.querySelector('[data-action=\"compare\"]').click()")
        page.wait_for_timeout(120)
        check("compare layer is not empty",
              page.evaluate("document.querySelector('#compare-layer').textContent.trim().length > 60"))
        page.evaluate("document.querySelector('[data-action=\"compare\"]').click()")

        # 12. no page errors
        check("no uncaught page errors", len(errors) == 0, "; ".join(errors[:3]))

        b.close()

    print()
    if FAILS:
        print(f"{len(FAILS)} FAILURE(S):", FAILS)
        raise SystemExit(1)
    print("ALL INTERACTION CHECKS PASSED")


if __name__ == "__main__":
    main()
