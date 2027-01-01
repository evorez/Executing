#!/usr/bin/env python3
"""Functional checks for the CLASSIC iOS prototype, run in headless chromium.

Every assertion is a behaviour the spec names: the 8 required interactions,
the 5 datasets, the appearance toggle, reduced motion and quick add.
"""
import os
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent
HTML = ROOT / "Executing-Classic-iOS-Prototype.html"

os.environ.setdefault("LD_LIBRARY_PATH", "/tmp/browsertest/lib")
from playwright.sync_api import sync_playwright  # noqa: E402

CHROMIUM = "/tmp/browsertest/chromium"
FAILS = []
PASSES = []


def check(name, cond, detail=""):
    if cond:
        PASSES.append(name)
        print(f"  ok   {name}")
    else:
        FAILS.append((name, detail))
        print(f"  FAIL {name}  {detail}")


def main() -> int:
    url = HTML.as_uri()
    errors = []
    with sync_playwright() as p:
        browser = p.chromium.launch(
            executable_path=CHROMIUM,
            args=["--no-sandbox", "--disable-dev-shm-usage", "--font-render-hinting=none"],
        )
        page = browser.new_page(viewport={"width": 390, "height": 844})
        page.on("pageerror", lambda e: errors.append(str(e)))
        page.goto(url)
        page.wait_for_timeout(400)

        # ---- 1. boot fixture ------------------------------------------------
        check("boot: 7 rows on Today", page.locator(".row").count() == 7,
              f"rows={page.locator('.row').count()}")
        pill = page.locator(".count-pill").inner_text().strip()
        check("boot: count pill reads 2 of 7", pill == "2 of 7", pill)
        eyebrow = page.locator(".hero-eyebrow").inner_text().strip()
        check("boot: eyebrow FRIDAY, JAN 1", eyebrow == "FRIDAY, JAN 1", eyebrow)
        check("boot: Completed group starts collapsed",
              "is-collapsed" in page.locator('.card[data-group="completed"]').get_attribute("class"))

        # ---- 2. completion + undo ------------------------------------------
        page.locator('.row[data-id="recall"] .check').click()
        page.wait_for_timeout(120)
        st = page.locator('.row[data-id="recall"]').get_attribute("data-state")
        check("complete: row flips to COMPLETED", st == "COMPLETED", st)
        check("complete: undo pill shown",
              page.locator("body").get_attribute("data-undo") == "1")
        check("complete: toast names the task",
              "Active Recall Session" in page.locator("#undo-msg").inner_text())
        check("complete: ring gets the checkmark",
              page.locator('.row[data-id="recall"] .check .ring').get_attribute("aria-pressed") != "false")
        page.locator(".undo-btn").click()
        page.wait_for_timeout(150)
        st = page.locator('.row[data-id="recall"]').get_attribute("data-state")
        check("undo: row returns to PENDING", st == "PENDING", st)

        # ---- 3. collapse / expand ------------------------------------------
        page.locator('.card[data-group="completed"] .group-head').click()
        page.wait_for_timeout(120)
        cls = page.locator('.card[data-group="completed"]').get_attribute("class")
        check("collapse: Completed expands on tap", "is-collapsed" not in cls, cls)
        check("collapse: expanded group shows its 2 rows",
              page.locator('.card[data-group="completed"] .row').count() == 2)
        page.locator('.card[data-group="completed"] .group-head').click()
        page.wait_for_timeout(120)
        check("collapse: collapses again",
              "is-collapsed" in page.locator('.card[data-group="completed"]').get_attribute("class"))

        # ---- 4. dock lens + destinations ------------------------------------
        x0 = page.locator("#lens").evaluate("el => el.style.transform")
        page.locator('.tab[data-tab="plan"]').click()
        page.wait_for_timeout(420)
        check("dock: Plan opens Daily Brief", page.locator("#topbar").inner_text() == "Daily Brief")
        x1 = page.locator("#lens").evaluate("el => el.style.transform")
        check("dock: lens slid to the new tab", x0 != x1, f"{x0} → {x1}")
        check("dock: Plan tab marked selected",
              page.locator('.tab[data-tab="plan"]').get_attribute("aria-selected") == "true")
        check("brief: sub reads 2 of 7 completed · 5 remaining today",
              "2 of 7 completed · 5 remaining today" in page.locator(".hero-sub").inner_text(),
              page.locator(".hero-sub").inner_text())
        up = page.locator(".featured-title").inner_text().strip()
        check("brief: up next is Active Recall Session", up == "Active Recall Session", up)
        meta = page.locator(".featured-meta").inner_text()
        check("brief: up next meta 4:00 PM · 45 min", meta == "4:00 PM · 45 min", meta)
        later = page.locator(".tl-row .tl-title").all_inner_texts()
        check("brief: later today has 4 rows", len(later) == 4, str(later))
        check("brief: later today starts at Review Lecture Notes",
              later and later[0] == "Review Lecture Notes", str(later))

        # ---- 5. Start → Focus shared-element entry --------------------------
        page.locator(".start-btn").click()
        page.wait_for_timeout(420)
        check("focus: Start opens the Focus view",
              page.locator(".focus-title").inner_text().strip() == "Active Recall Session",
              page.locator(".focus-title").inner_text())
        check("focus: meta keeps time and duration",
              "4:00 PM · 45 min" in page.locator(".focus-meta").inner_text())
        check("focus: dock highlights Focus",
              page.locator('.tab[data-tab="focus"]').get_attribute("aria-selected") == "true")

        # ---- 6. Organizer + segmented control -------------------------------
        page.locator('.tab[data-tab="plan"]').click()
        page.wait_for_timeout(200)
        page.locator('[data-act="pop"]').click()
        page.wait_for_timeout(150)
        page.locator('[data-act="pop-nav"][data-view="organizer"]').click()
        page.wait_for_timeout(400)
        check("organizer: title", page.locator(".hero-title").inner_text().strip() == "Organizer")
        check("organizer: sub Friday, Jan 1 · 2/7",
              page.locator(".hero-sub").inner_text().strip() == "Friday, Jan 1 · 2/7",
              page.locator(".hero-sub").inner_text())
        names = page.locator(".group-name").all_inner_texts()
        check("organizer: Study / Project / Evening / Health in order",
              names == ["Study", "Project", "Evening", "Health"], str(names))
        counts = page.locator(".group-count").all_inner_texts()
        check("organizer: counts 0/3 0/1 0/1 2/2 completed",
              [c.strip() for c in counts] == ["0/3", "0/1", "0/1", "2/2 completed"], str(counts))
        check("organizer: Health starts collapsed (all done)",
              "is-collapsed" in page.locator('.card[data-group="grp-Health"]').get_attribute("class"))
        check("organizer: dock highlights Plan, not Today (override rule)",
              page.locator('.tab[data-tab="plan"]').get_attribute("aria-selected") == "true"
              and page.locator('.tab[data-tab="today"]').get_attribute("aria-selected") == "false")
        page.locator('[data-act="segment"][data-key="habits"]').click()
        page.wait_for_timeout(320)
        titles = page.locator(".row-title").all_inner_texts()
        check("segment: Habits filter hides Study tasks",
              all("Review Lecture Notes" not in t for t in titles) and any("Evening Reflection" in t for t in titles),
              str(titles))
        check("segment: thumb moved",
              page.locator("#segthumb").evaluate("el => el.style.transform") != "translateX(0%)")
        page.locator('[data-act="segment"][data-key="projects"]').click()
        page.wait_for_timeout(320)
        titles = page.locator(".row-title").all_inner_texts()
        check("segment: Projects filter keeps only tasks",
              any("Complete Project" in t for t in titles) and all("Daily Hydration" not in t for t in titles),
              str(titles))
        page.locator('[data-act="segment"][data-key="all"]').click()
        page.wait_for_timeout(320)

        # ---- 7. week strip --------------------------------------------------
        page.locator('.tab[data-tab="today"]').click()
        page.wait_for_timeout(300)
        wx0 = page.locator("#weeklens").evaluate("el => el.style.transform")
        page.locator('.week-day[data-iso="2026-12-28"]').click()
        page.wait_for_timeout(420)
        check("week: eyebrow follows the picked day",
              page.locator(".hero-eyebrow").inner_text().strip() == "MONDAY, DEC 28",
              page.locator(".hero-eyebrow").inner_text())
        check("week: selection circle moved",
              page.locator("#weeklens").evaluate("el => el.style.transform") != wx0)
        check("week: picked day marked selected",
              page.locator('.week-day[data-iso="2026-12-28"]').get_attribute("aria-selected") == "true")
        page.locator('.week-day[data-iso="2027-01-01"]').click()
        page.wait_for_timeout(320)

        # ---- 8. quick add sheet --------------------------------------------
        page.locator('[data-act="quickadd"]').click()
        page.wait_for_timeout(420)
        check("sheet: opens", page.locator("body").get_attribute("data-sheet") == "1")
        check("sheet: input focused", page.evaluate("document.activeElement.id") == "sheet-input")
        page.locator("#sheet-input").fill("Draft thesis outline")
        page.locator('[data-act="addtask"]').click()
        page.wait_for_timeout(420)
        titles = page.locator(".row-title").all_inner_texts()
        check("sheet: new task appears in the list",
              any("Draft thesis outline" in t for t in titles), str(titles))
        check("sheet: count pill goes to 2 of 8",
              page.locator(".count-pill").inner_text().strip() == "2 of 8",
              page.locator(".count-pill").inner_text())
        page.locator('[data-act="pop"]').click()
        page.wait_for_timeout(120)
        page.locator('[data-act="pop-reset"]').click()
        page.wait_for_timeout(300)

        # ---- 9. datasets ----------------------------------------------------
        def set_dataset(k):
            page.evaluate("""(k) => { STUDIO.dataset = k; STUDIO.view = 'today';
                STUDIO.selectedDay = REF.iso; STUDIO.overrides = {}; STUDIO.added = [];
                buildStudio(); render(); }""", k)
            page.wait_for_timeout(240)

        set_dataset("empty")
        check("dataset empty: shows an empty state, never 0/0",
              page.locator(".empty h2").count() == 1 and page.locator(".count-pill").count() == 0)
        set_dataset("allDone")
        check("dataset allDone: 7 of 7", page.locator(".count-pill").inner_text().strip() == "7 of 7",
              page.locator(".count-pill").inner_text())
        check("dataset allDone: no open rows, Completed group holds 7",
              page.locator('.card[data-group="completed"] .row').count() == 7)
        set_dataset("heavy")
        check("dataset heavy: 11 rows", page.locator(".row").count() == 11,
              str(page.locator(".row").count()))
        check("dataset heavy: partial habit shows 3.2 / 6",
              any("3.2 / 6" in t for t in page.locator(".row-meta").all_inner_texts()),
              str(page.locator(".row-meta").all_inner_texts()))
        set_dataset("overdue")
        metas = page.locator(".row-meta").all_inner_texts()
        check("dataset overdue: five missed", metas.count("Missed") == 5, str(metas))
        set_dataset("typical")

        # ---- 10. reduced motion ---------------------------------------------
        page.evaluate("() => { STUDIO.rm = true; buildStudio(); render(); }")
        page.wait_for_timeout(160)
        dur = page.locator('.row[data-id="reading"] .strike').evaluate(
            "el => getComputedStyle(el).transitionDuration")
        check("reduced motion: transitions off", dur in ("0s", "0s, 0s"), dur)
        check("reduced motion: dock lens snaps without a spring",
              page.locator("#lens").evaluate("el => el.style.transform").startswith("translateX("))
        page.evaluate("() => { STUDIO.rm = false; buildStudio(); render(); }")

        # ---- 11. appearance + fullscreen ------------------------------------
        page.evaluate("() => { STUDIO.theme = 'dark'; buildStudio(); render(); }")
        page.wait_for_timeout(200)
        check("theme: dark canvas is #000000",
              page.evaluate("getComputedStyle(document.querySelector('.phone')).backgroundColor")
              == "rgb(0, 0, 0)")
        page.evaluate("() => { STUDIO.theme = 'light'; buildStudio(); render(); }")
        page.wait_for_timeout(200)
        check("theme: light canvas is #F2F2F7",
              page.evaluate("getComputedStyle(document.querySelector('.phone')).backgroundColor")
              == "rgb(242, 242, 247)")
        page.evaluate("() => toggleFullscreen()")
        check("fullscreen: on", page.evaluate("document.body.classList.contains('fullscreen')"))
        page.evaluate("() => toggleFullscreen()")
        check("fullscreen: off", not page.evaluate("document.body.classList.contains('fullscreen')"))

        # ---- 12. collapsing nav ---------------------------------------------
        page.evaluate("() => { STUDIO.view='today'; render(); document.getElementById('scroll').scrollTop = 200; }")
        page.wait_for_timeout(320)
        check("scroll: compact inline title appears",
              page.locator("#phone").get_attribute("data-scrolled") == "1")
        check("scroll: dock compacts on scroll down",
              page.locator("#phone").get_attribute("data-dock") == "compact",
              page.locator("#phone").get_attribute("data-dock"))

        # ---- 13. the BitChord pill: lift, interruption, drag ---------------
        page.evaluate("() => { STUDIO.view='today'; STUDIO.selectedDay=REF.iso; "
                      "STUDIO.dataset='typical'; buildStudio(); render(); }")
        page.wait_for_timeout(300)
        rest_h = page.evaluate("document.getElementById('lens').getBoundingClientRect().height")
        page.locator('.tab[data-tab="more"]').click()
        page.wait_for_timeout(90)
        mid = page.evaluate("""() => { const l = document.getElementById('lens');
            return { h: l.getBoundingClientRect().height, liftY: PILL.liftY,
                     lifted: l.classList.contains('is-lifted'), t: l.style.transform }; }""")
        check("pill: stands taller than the bar while lifted", mid["liftY"] > 0.05, str(mid))
        check("pill: carries the lifted rim/shadow class", mid["lifted"] is True, str(mid))
        check("pill: stretches along its travel", "scaleX(1." in mid["t"], mid["t"])
        page.wait_for_timeout(900)
        end = page.evaluate("""() => { const l = document.getElementById('lens');
            return { liftY: PILL.liftY, lifted: l.classList.contains('is-lifted'),
                     liftedClass: l.className }; }""")
        check("pill: sits back down after landing", end["liftY"] < 0.02 and not end["lifted"], str(end))

        page.locator('.tab[data-tab="today"]').click()
        page.wait_for_timeout(70)
        page.locator('.tab[data-tab="focus"]').click()
        page.wait_for_timeout(40)
        iv = page.evaluate("({ v: PILL.v, target: PILL.target, x: PILL.x })")
        check("pill: re-tap mid-flight keeps its velocity", abs(iv["v"]) > 0.5 and iv["target"] == 2, str(iv))
        page.wait_for_timeout(900)
        check("pill: lands exactly on the second target",
              abs(page.evaluate("PILL.x") - 2) < 1e-6, str(page.evaluate("PILL.x")))

        page.locator('.tab[data-tab="today"]').click()
        page.wait_for_timeout(700)
        box = page.locator("#dockpill").bounding_box()
        y = box["y"] + box["height"] / 2
        x0 = box["x"] + 12
        page.mouse.move(x0, y)
        page.mouse.down()
        for i in range(1, 13):
            page.mouse.move(x0 + i * 30, y)
            page.wait_for_timeout(12)
        drag = page.evaluate("({ x: PILL.x, liftY: PILL.liftY, dragging: PILL.dragging })")
        check("drag: the pill is carried by the finger", drag["x"] > 1.5, str(drag))
        check("drag: the pill stays lifted while dragged", drag["liftY"] > 0.5, str(drag))
        page.mouse.up()
        page.wait_for_timeout(800)
        landed = page.evaluate("({ view: STUDIO.view, x: PILL.x })")
        check("drag: release settles on a tab and selects it",
              abs(landed["x"] - round(landed["x"])) < 0.01 and landed["view"] != "today", str(landed))

        page.locator('.tab[data-tab="today"]').click()
        page.wait_for_timeout(700)
        page.mouse.move(x0 + 60, y)
        page.mouse.down()
        for i in range(1, 11):
            page.mouse.move(x0 + 60 - i * 40, y)
            page.wait_for_timeout(12)
        res = page.evaluate("PILL.x")
        check("drag: resists past the first tab", res > -0.25, str(res))
        page.mouse.up()
        page.wait_for_timeout(700)
        check("drag: snaps back to Today", page.evaluate("STUDIO.view") == "today",
              page.evaluate("STUDIO.view"))

        check("no page errors", not errors, str(errors[:2]))
        browser.close()

    print(f"\n{len(PASSES)} passed, {len(FAILS)} failed")
    for n, d in FAILS:
        print("  FAILED:", n, d)
    return 1 if FAILS else 0


if __name__ == "__main__":
    sys.exit(main())
