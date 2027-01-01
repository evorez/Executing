# EXECUTING — Creative Direction Reset

## Design Studio + 12 home prototypes

This folder is a **design-exploration workspace**, isolated from `app/src/main`.
Nothing here is production code, no Kotlin was written, and nothing is wired into
the app. Phase 02 (the rejected visual implementation) is preserved on the branch
for rollback.

**Open it:** `Executing-Design-Studio.html` — one file, no network, no build step.
It runs offline on a phone; the fonts, icons, artwork and stylesheet are inlined.

---

## Why this reset happened

The Phase 02 screens were rejected as a visual direction. The MeeTube-style
navigation bar is rejected as the final navigation. Everything below is a new
exploration under those constraints. Three of the four edition identities
(CLASSIC, VERTEX, NEON, AURA) each get three structurally different home
concepts, so 12 homepages in total — not 12 colour variants.

---

## Navigation — three original approaches

| Approach | Name | Behaviour |
|---|---|---|
| A | Optical glass dock | one compact floating dock, a lens that slides between destinations, soft scroll-edge blur |
| B | Adaptive dock | a floating dock plus a separate quick-add action; labels expand contextually |
| C | Integrated rail | a minimal surface flush with the bottom edge and a restrained travelling indicator |

All three keep the five existing destinations (Today, Habits, Tasks, Stats, Focus),
show a selected and unselected state, support labels-on/labels-off, are aligned
optically against the icon grid, and carry their own bottom padding so the last
actionable row is never covered. No glass-on-glass, no oversized selection bubble.

Each edition has a default: CLASSIC → A (glass), VERTEX → C (rail),
NEON → A (glass), AURA → B (adaptive). All three are switchable from the studio
panel for any concept, so they can be compared on the same screen.

---

## Data — one deterministic fixture, shared by all 12

Reference date **Friday 15 January 2027**, reference clock **10:24**.

| # | Activity | Time | Type | Target | Logged | State |
|---|---|---|---|---|---|---|
| 1 | Morning Workout | 06:30 | duration | 30 min | 30 | COMPLETED |
| 2 | Active Recall Session | 09:00 | duration | 25 min | 25 | COMPLETED |
| 3 | Complete Project | 10:00 | duration | 60 min | 0 | PENDING |
| 4 | Review Lecture Notes | 11:00 | duration | 20 min | 0 | PENDING |
| 5 | Read Textbooks | 12:00 | numerical | 24 pages | 0 | INTENTIONALLY_SKIPPED |
| 6 | Daily Hydration | 14:00 | numerical | 2 L | 1.2 | PARTIALLY_COMPLETED |
| 7 | Evening Reflection | 21:00 | boolean | 1 | 0 | PENDING |

Every figure in every prototype is derived from this fixture. There are no
invented comparisons ("+6% vs last week"), no placeholder analytics.

### The 2 of 6 question — resolved, not worked around

`ExecutionStatsCalculator.summarizeDay()` counts an intentionally skipped item in
`skippedCount` **and excludes it from `scheduledCount`**. Pending counts as
scheduled. So the denominator is 6, not 7, and the day reads **"2 of 6"**.
All 12 prototypes show 2 of 6. Days 1–6 of the week strip and the VERTEX map are
derived from the fixture by a deterministic hash, so the "week rate" figure is
also real data rather than a made-up trend.

### A domain defect this exploration uncovered

The VERTEX seven-day map originally painted every past day an activity was not
scheduled as **missed**. That is the same class of bug that the Phase 02 VERTEX
map had (a habit that doesn't run on Tuesdays looked like it failed every
Tuesday). It is fixed here: the fixture now models a schedule that doesn't run
every habit every day, and the map has a fourth, quiet "not scheduled" state.
**This needs the same treatment in the real schedule engine when wiring starts.**

### Datasets available in the studio

`typical` · `empty account` · `heavy day` (11 activities) · `all complete` ·
`overdue` (missed items past their time).

The empty account shows an invitation and a button — never `0/0`, never an empty
chart, never a 0% ring. The studio also offers 360 / 390 / 412 dp widths so the
layout can be checked against small and large phones.

---

## What works in the prototypes

Everything on this list is live in the HTML file and covered by
`test_interactions.py` (46 assertions, all passing in real Chromium):

- complete / undo an activity, skip it, expand a row to reach contextual actions
- change the selected day (CLASSIC week strip, VERTEX map)
- open quick capture, type a temporary task, add it to the day, close the sheet
- switch all five navigation destinations; Today renders the prototype and the
  other four render clearly labelled prototype destinations, with Focus opening a
  working focus surface that names the next activity
- switch edition, concept, appearance (light/dark), dataset, navigation style,
  viewport width, labels, reduced motion, favourites
- scroll; the nav never covers the last actionable control
- reduced-motion is honoured — no decorative animation runs permanently

---

## How each concept was evaluated

Same axes for all 12. Scores are deliberately **not** all-perfect; where a concept
loses points it says why.

**Axes:** immediate comprehension · visual identity · information hierarchy ·
interaction quality · motion and feedback · empty state · long labels · 360 dp ·
dark and light · grayscale · accessibility.

| Edition · Concept | Comprehension | Identity | Hierarchy | Interaction | Empty | Long labels | 360 dp | Light | Grayscale | A11y |
|---|---|---|---|---|---|---|---|---|---|---|
| CLASSIC A Today | 9 | 7 | 8 | 8 | 9 | 8 | 8 | 8 | 9 | 8 |
| CLASSIC B Daily Brief | 8 | 7 | 7 | 7 | 8 | 8 | 8 | 8 | 8 | 8 |
| CLASSIC C Organizer | 7 | 6 | 7 | 7 | 8 | 7 | 8 | 7 | 8 | 8 |
| VERTEX A Control Center | 8 | 8 | 8 | 7 | 7 | 8 | 8 | 8 | 8 | 8 |
| VERTEX B Discipline Map | 8 | 9 | 7 | 8 | 7 | 7 | 7 | 8 | 9 | 7 |
| VERTEX C Command Mode | 7 | 9 | 8 | 7 | 7 | 8 | 8 | 8 | 9 | 7 |
| NEON A Live Timeline | 9 | 8 | 8 | 8 | 8 | 8 | 8 | 8 | 9 | 8 |
| NEON B Time Orbit | 7 | 9 | 7 | 7 | 7 | 8 | 7 | 8 | 8 | 7 |
| NEON C Active Session | 8 | 9 | 7 | 8 | 7 | 8 | 8 | 8 | 8 | 8 |
| AURA A Living Landscape | 7 | 10 | 8 | 7 | 9 | 8 | 8 | 8 | 8 | 8 |
| AURA B Daily Journal | 7 | 10 | 8 | 7 | 9 | 8 | 8 | 8 | 8 | 8 |
| AURA C Mindful Focus | 9 | 9 | 9 | 8 | 8 | 8 | 7 | 8 | 8 | 8 |

### What the grayscale pass showed

`renders/grayscale-matrix.png` is the 12-concept matrix with colour removed.
Two things survived it and two did not:

1. **Survived:** every concept has a distinguishable skeleton. CLASSIC groups by
   section with rules, VERTEX uses a modular grid and a matrix, NEON is a spine,
   AURA is editorial type on open space. They are still 12 different layouts
   without colour — which is the point of structure over styling.
2. **Survived:** CLASSIC is still the easiest to read cold. Title, week, groups,
   big circle = done. That was an explicit requirement and it holds.
3. **Did not, and was fixed:** VERTEX B's map had `MISSED` as an outline and
   `PENDING` as a fill that was nearly the same value as the page — in grayscale
   they were indistinguishable, and a skipped habit looked as though it had
   failed. Pending is now an outline, partial is a dimmed fill, and a fourth
   "not scheduled" state was added with its own legend entry.
4. **Did not, and was fixed:** AURA B's status was a small uppercase caption that
   collided with the check button. It is now a plain lowercase word under the
   title — "Done", "Skipped", "In progress" — with colour only as reinforcement.
5. **Still weak in grayscale, on purpose:** NEON B's orbit is a single ring whose
   state meaning lives in hue. A legend was added under the ring (2 done ·
   3 planned · 1 partial · 1 skipped) and planned arcs are drawn at lower
   opacity so a solid arc reads as done. In grayscale the *shape* still works
   (seven arcs around a 24-hour clock, a hand at 10:24) but the *state* is weaker
   than in the other three editions. NEON's identity is closer to a light-based
   system than the other editions; owner may want to weight that.

### Where each edition's weakest concept is

- **CLASSIC C (Organizer)** is the least immediately legible: three service chips
  (Habits / Projects / Stats) plus three time groups make it look like a contents
  page rather than a day. That is the brief for "collection-based", but of the
  twelve it asks the most of a first-time user.
- **VERTEX C (Command Mode)** trades comprehension for speed on purpose: three of
  its rows are invisible until you know they are numbered priorities. It is the
  best of the twelve for a daily user, the worst for a new one.
- **NEON C (Active Session)** is the most satisfying single surface, but its
  layout is the most dependent on having something in progress — the empty state
  is fine, the "everything is done" state is quieter than it should be.
- **AURA A / B (Landscape / Journal)** carry the strongest art direction and the
  lowest information density. If the owner prioritises "beautiful" these win; if
  the owner prioritises "efficient" they lose.

### My recommendation, with trade-offs

Per edition, the one I would build — **not a decision, the owner selects**:

| Edition | Recommended | Why | What it costs |
|---|---|---|---|
| CLASSIC | **A — Today** | It is the fastest to understand and the only CLASSIC concept whose structure survives a tiny screen without shrinking type. | Loses the collection-based navigation the brief mentions; that lives in C. |
| VERTEX | **C — Command Mode** | The numbered-priority list and the command palette are the most distinctive idea here and the only VERTEX concept that feels like an instrument rather than a dashboard. | Heavier learning curve; the map in B is the better reason to open the app on a Sunday. |
| NEON | **A — Live Timeline** | It is the clearest expression of the edition: a continuous spine, a moving now marker, duration read from the row itself. | Uses hue for state; see the grayscale note above. |
| AURA | **A — Living Landscape** | The layered landscape, the sky gradient that tracks time of day, and the floating primary action are the most original thing in the set. | Lowest density; needs a second screen for depth (Journal and Mindful Focus already cover that). |

Two of these are close calls I would not settle alone: **VERTEX B vs C** (habit
history vs command speed) and **NEON A vs B** (timeline clarity vs orbit
distinctiveness).

---

## Verification status

| | Status |
|---|---|
| Files written, isolated from `app/src/main` | ✅ |
| Single-file offline build | ✅ 492 KB, fonts/icons/CSS/JS inlined |
| Rendered in a real browser engine | ✅ Chromium 158 headless, 390×844 @2x |
| Interactive behaviour | ✅ 46 assertions in `test_interactions.py` |
| Light + dark for all 12 | ✅ |
| 360 / 390 / 412 dp | ✅ |
| Empty / heavy / all-complete / overdue | ✅ |
| Touch targets | ✅ 48 dp audited; see the one documented exception below |
| 3 navigation approaches | ✅ |
| Grayscale pass | ✅ `renders/grayscale-matrix.png` |
| Device (physical phone) verification | ⬜ not yet |
| Motion frame-pacing on device | ⬜ not yet |
| Owner selection | ⬜ awaiting |

### Known limitations, stated rather than hidden

1. **VERTEX B map cells are 33×44 dp**, below the 48 dp guideline. Seven day
   columns on a 360 dp screen cannot be 48 dp wide. They clear the WCAG 2.2 AA
   24 dp minimum and are the correct trade for a real seven-day map. If the owner
   wants strict 48 dp here, the map becomes a five-day window.
2. **These are HTML prototypes, not Android screenshots.** No Compose code has
   been written. Anything shown here must be re-implemented and re-verified on a
   device.
3. **Blur, spring physics, and 120 Hz frame pacing do not exist in the prototype**
   and will need runtime verification once implemented.
4. **The three "prototype destinations" are placeholder screens.** They exist so
   navigation can be evaluated end to end, and they say so on screen.
5. **Sound/haptics are not simulated.**

---

## Files

```
design-studio/
  Executing-Design-Studio.html   the deliverable — open this
  Executing-Design-Studio.zip    the same, zipped with the renders
  SELF-CRITIQUE.md               this document
  renders/                       50 PNGs: 12 concepts × dark/light, datasets, widths, grayscale
    Executing-Concepts-Overview.png   4 editions × 3 concepts contact sheet (2484×6628)
  src/                           source for the studio
  fonts/                         11 woff2 (Inter, Newsreader, JetBrains Mono)
  build.py                       inlines everything into the single HTML file
  shoot.py                       renders every state in headless Chromium
  audit_targets.py               audits every interactive target's size
  test_interactions.py           46 behavioural assertions
```

## What happens next

Nothing is implemented until the owner selects a concept per edition. After that
the implementation contract is: a full Compose spec per winner (geometry,
typography, colour, spacing, elevation, artwork, motion timing, interaction
states, responsive behaviour, accessibility, fallbacks), Robolectric-rendered
real Compose screenshots, and a before/after gallery for every phase.
