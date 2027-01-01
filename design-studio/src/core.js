/* ==========================================================================
   EXECUTING — Design Studio core
   State, mutations, interaction wiring and the render dispatcher that all
   twelve concepts share. Each concept is a pure function of `state`.
   ========================================================================== */

const STUDIO = {
  variant: 'classic',     // classic | vertex | neon | aura
  concept: 'A',           // A | B | C
  mode: 'dark',           // light | dark
  dataset: 'typical',     // typical | empty | heavy | allDone | overdue
  nav: 'glass',           // glass | dock | rail
  labels: false,          // show nav labels
  activeDest: 'today',
  selectedDay: 6,         // 0..6, 6 = the reference day
  expanded: {},           // activityId -> bool
  overrides: {},          // activityId -> state
  added: [],              // user-added activities
  sheetOpen: false,
  fullscreen: false,
  compareOriginal: false,
  reducedMotion: false,
  favorites: {},          // "variant/concept" -> true
  showNav: true,
  viewport: '390',
};

const CONCEPT_META = {
  classic: {
    A: { name: 'Today', blurb: 'Collapsing Today title, compact week strip, seamless grouped list, floating quick capture.' },
    B: { name: 'Daily Brief', blurb: 'One highlighted next action, compact timeline, priorities in the feed.' },
    C: { name: 'Organizer', blurb: 'Collection-based grouping, expandable projects, context-aware capture.' },
  },
  vertex: {
    A: { name: 'Control Center', blurb: 'Asymmetric modular layout, one large metric, operational timeline.' },
    B: { name: 'Discipline Map', blurb: 'Interactive activity map, seven-day inspection, compact execution queue.' },
    C: { name: 'Command Mode', blurb: 'Typography-first, command palette, numbered priorities.' },
  },
  neon: {
    A: { name: 'Live Timeline', blurb: 'Chronological activity path, moving current-time marker, glowing trail.' },
    B: { name: 'Time Orbit', blurb: 'The day as a real 24-hour orbit — schedule, current time, tap to inspect.' },
    C: { name: 'Active Session', blurb: 'One live session surface with controls; the rest of the day waits below.' },
  },
  aura: {
    A: { name: 'Living Landscape', blurb: 'Original layered landscape, atmospheric sky by time of day, editorial type.' },
    B: { name: 'Daily Journal', blurb: 'Editorial date composition, greeting, immersive artwork, quiet agenda.' },
    C: { name: 'Mindful Focus', blurb: 'One meaningful activity, soft environmental motion, progressive reveal.' },
  },
};

const VARIANT_META = {
  classic: { name: 'Classic', font: 'Inter' },
  vertex: { name: 'Vertex', font: 'JetBrains Mono + Inter' },
  neon: { name: 'Neon', font: 'Inter' },
  aura: { name: 'Aura', font: 'Newsreader + Inter' },
};

const CONCEPT_DEFAULT_NAV = { classic: 'glass', vertex: 'rail', neon: 'glass', aura: 'dock' };

/* --------------------------- data accessors ------------------------------ */

function currentActivities() {
  const base = DATASETS[STUDIO.dataset].activities.map(a => ({ ...a }));
  const withOverrides = base.map(a => {
    if (STUDIO.overrides[a.id]) {
      const state = STUDIO.overrides[a.id];
      const logged = state === 'COMPLETED' ? a.target
        : state === 'INTENTIONALLY_SKIPPED' || state === 'MISSED' ? 0 : a.logged;
      return { ...a, state, logged };
    }
    return a;
  });
  return withOverrides.concat(STUDIO.added.map(a => ({ ...a })));
}

function sortedActivities() {
  return currentActivities().sort((a, b) => a.time.localeCompare(b.time));
}

function daySummary() {
  return computeDay(currentActivities());
}

function dayHistory() {
  return historyForActivities(DATASETS[STUDIO.dataset].activities);
}

function cycleState(a) {
  const cur = STUDIO.overrides[a.id] || a.state;
  if (cur === 'COMPLETED') STUDIO.overrides[a.id] = 'PENDING';
  else STUDIO.overrides[a.id] = 'COMPLETED';
}
function markState(a, s) { STUDIO.overrides[a.id] = s; }

/* --------------------------- mutation actions ---------------------------- */

function setState(patch) {
  Object.assign(STUDIO, patch);
  if (patch.variant || patch.concept) {
    if (!patch.nav && patch.concept) {
      STUDIO.nav = CONCEPT_DEFAULT_NAV[STUDIO.variant] || 'glass';
    }
  }
  render();
}

function resetPrototype() {
  STUDIO.overrides = {};
  STUDIO.expanded = {};
  STUDIO.added = [];
  STUDIO.sheetOpen = false;
  STUDIO.selectedDay = 6;
  STUDIO.activeDest = 'today';
  render();
}

function addTask(titleText, timeText) {
  const t = (titleText || '').trim();
  if (!t) return;
  const id = 'added_' + Date.now();
  STUDIO.added.push({
    id, title: t, time: timeText || nextFreeSlot(), type: 'boolean', target: 1,
    logged: 0, unit: '', icon: 'list', state: 'PENDING', streak: 0,
  });
  STUDIO.sheetOpen = false;
  render();
}

function nextFreeSlot() {
  const sorted = sortedActivities();
  const last = sorted.length ? timeToMinutes(sorted[sorted.length - 1].time) : 8 * 60;
  return minutesToTime(Math.min(23 * 60 + 30, last + 30));
}

/* --------------------------- shared fragments ---------------------------- */

function phoneStatus() {
  return `
    <div class="phone-notch" aria-hidden="true"></div>
    <div class="phone-status">
      <span>${minutesToTime(REF_NOW_MIN)}</span>
      <span class="st-right" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 18h2M9 14v6M14 10v10M19 6v14"/></svg>
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="8" width="15" height="9" rx="3"/><path d="M21 11v3"/></svg>
      </span>
    </div>`;
}

function quickCaptureButton() {
  return `<button class="quick-capture" data-act="quickadd" aria-label="Quick capture">${icon('plus', 24)}</button>`;
}

function captureSheet() {
  return `
    <div class="sheet-scrim ${STUDIO.sheetOpen ? 'is-open' : ''}" data-act="closesheet"></div>
    <div class="sheet ${STUDIO.sheetOpen ? 'is-open' : ''}" role="dialog" aria-label="Quick capture">
      <div class="sheet-grip"></div>
      <h3>Quick capture</h3>
      <p>Adds a task to today at the next free slot.</p>
      <input class="sheet-input" id="capture-input" type="text" placeholder="What needs doing?" autocomplete="off" />
      <div class="sheet-actions">
        <button class="btn" data-act="closesheet">Cancel</button>
        <button class="btn btn--primary" data-act="addtask">Add task</button>
      </div>
    </div>`;
}

/* A row used by the list-shaped concepts. `opts` carries per-edition extras. */
function activityRow(a, opts = {}) {
  const expanded = !!STUDIO.expanded[a.id];
  const state = a.state;
  const sub = rowSubtitle(a, state);
  const checkStyle = opts.checkFill || '';
  const time = opts.showTime ? `<span class="row-time">${fmt12(a.time)}</span>` : '';
  return `
    <div class="act" data-id="${a.id}" data-state="${state}">
      <button class="row" data-state="${state}" data-act="row" data-id="${a.id}"
        aria-expanded="${expanded}" aria-label="${a.title}">
        ${opts.leading !== undefined ? opts.leading : `<span class="row-icon">${icon(a.icon, 21)}</span>`}
        ${time}
        <span class="row-main">
          <span class="row-title">${a.title}</span>
          ${sub ? `<span class="row-sub">${sub}</span>` : ''}
        </span>
        <span class="check" data-fill="${checkStyle}" role="checkbox" aria-checked="${state === 'COMPLETED'}" data-act="toggle" data-id="${a.id}">
          <span class="mark">${icon('check', 15)}</span>
        </span>
      </button>
      ${expanded ? rowActions(a) : ''}
    </div>`;
}

function rowSubtitle(a, state) {
  if (state === 'MISSED') return 'Missed';
  if (state === 'INTENTIONALLY_SKIPPED') return 'Skipped';
  if (a.type === 'duration') {
    return `${a.logged} of ${a.target} min`;
  }
  if (a.type === 'numerical' && a.unit) {
    return `${fmtNum(a.logged)} / ${fmtNum(a.target)} ${a.unit}`;
  }
  if (state === 'COMPLETED') return 'Done';
  return '';
}

function rowActions(a) {
  return `
    <div class="row-actions">
      <button class="row-action" data-tone="done" data-act="complete" data-id="${a.id}">${icon('check', 14)} Complete</button>
      <button class="row-action" data-tone="skip" data-act="skip" data-id="${a.id}">${icon('skip', 14)} Skip</button>
      <button class="row-action" data-act="undo" data-id="${a.id}">${icon('clockwise', 14)} Reset</button>
    </div>`;
}

function fmtNum(n) {
  return Number.isInteger(n) ? String(n) : n.toFixed(1).replace(/\.0$/, '');
}

/* Navigation destination screens — clearly labelled prototype destinations. */
function focusScreen(id) {
  const list = currentActivities();
  const item = list.find(a => a.id === id)
    || list.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED')
    || list[0];
  if (!item) return destinationScreen('focus');
  const sub = rowSubtitle(item, item.state);
  const focus = window.STUDIO_FOCUS || (window.STUDIO_FOCUS = { startedAt: Date.now(), runs: {} });
  if (!focus.runs[item.id]) focus.runs[item.id] = 1;
  const runs = focus.runs[item.id];
  return `
    <div class="app-scroll">
      <div class="app-pad" style="padding-top:22px">
        <div class="eyebrow">Prototype destination · Focus</div>
        <h1 class="title-xl">Focus session</h1>
        <div class="focus-card">
          <div class="focus-kicker">Now focusing</div>
          <div class="focus-title">${item.title}</div>
          <div class="focus-sub">${sub || 'Scheduled'}</div>
          <div class="focus-ring" role="img" aria-label="Focus timer: 25 minutes">
            <svg viewBox="0 0 120 120" width="188" height="188" aria-hidden="true">
              <circle cx="60" cy="60" r="52" fill="none" stroke="var(--line)" stroke-width="7"/>
              <circle cx="60" cy="60" r="52" fill="none" stroke="var(--accent)" stroke-width="7"
                stroke-linecap="round" stroke-dasharray="326.7" stroke-dashoffset="82"
                transform="rotate(-90 60 60)"/>
            </svg>
            <div class="focus-time">25:00</div>
          </div>
          <div class="focus-actions">
            <button class="btn btn--primary" data-act="complete" data-id="${item.id}">${icon('check', 15)} Complete</button>
            <button class="btn" data-act="focusreset" data-id="${item.id}">${icon('clockwise', 15)} Reset timer</button>
          </div>
          <p class="focus-note">Focus timer state is a prototype control; ${runs ? `${runs} session${runs === 1 ? '' : 's'} started here` : 'no sessions started yet'} in this review. The count resets on reload.</p>
        </div>
        <button class="btn" style="margin-top:18px" data-act="nav" data-dest="today">${icon('back', 15)} Back to Today</button>
      </div>
    </div>`;
}

function destinationScreen(dest) {
  if (dest === 'focus') return focusScreen(STUDIO.focusId || null);
  const meta = {
    today: { t: 'Today', s: 'The homepages you are reviewing live on this destination.' },
    habits: { t: 'Habits', s: 'Habit library, schedules and streaks.' },
    tasks: { t: 'Tasks', s: 'Tasks, projects and the inbox.' },
    stats: { t: 'Stats', s: 'Execution rate, history and trends.' },
    focus: { t: 'Focus', s: 'Focus timer and session history.' },
  }[dest];
  return `
    <div class="app-scroll">
      <div class="app-pad" style="padding-top:22px">
        <div class="eyebrow">Prototype destination</div>
        <h1 class="title-xl">${meta.t}</h1>
        <p class="empty-note">${meta.s}</p>
        <div class="empty-art">${icon('layers', 32)}</div>
        <p class="empty-note">This concept only prototypes the <b>Today</b> destination. The other destinations are placeholder screens so navigation can be evaluated end to end.</p>
        <button class="btn btn--primary" style="margin-top:18px" data-act="nav" data-dest="today">Back to Today</button>
      </div>
    </div>`;
}

/* ------------------------------ dispatcher ------------------------------- */

const RENDERERS = {};

function renderPhoneBody() {
  if (STUDIO.activeDest !== 'today') return destinationScreen(STUDIO.activeDest);
  const fn = RENDERERS[`${STUDIO.variant}:${STUDIO.concept}`];
  return fn ? fn() : '<div class="app-pad" style="padding-top:40px"><p class="empty-note">Not implemented.</p></div>';
}

function render() {
  const phone = document.getElementById('phone');
  if (!phone) return;
  const status = document.getElementById('phone-status');
  if (status) status.innerHTML = `<span>${minutesToTime(REF_NOW_MIN)}</span>
      <span class="st-right" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 18h2M9 14v6M14 10v10M19 6v14"/></svg>
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="8" width="15" height="9" rx="3"/><path d="M21 11v3"/></svg>
      </span>`;
  phone.dataset.variant = STUDIO.variant;
  phone.dataset.mode = STUDIO.mode;
  phone.dataset.concept = STUDIO.concept;
  phone.dataset.viewport = STUDIO.viewport;
  phone.dataset.reduced = STUDIO.reducedMotion ? '1' : '0';

  const app = document.getElementById('app');
  const body = renderPhoneBody();
  StudioNavStyle = STUDIO.nav;
  const nav = navSurface(StudioNavStyle, STUDIO.variant, STUDIO.activeDest, STUDIO.labels);
  app.innerHTML = body + nav + captureSheet();

  syncStudioChrome();
}

/* --------------------------- global interaction -------------------------- */

function bindInteractions() {
  document.addEventListener('click', (e) => {
    const t = e.target.closest('[data-act]');
    if (!t) return;

    // studio controls are handled by studio.js, flagged with data-studio
    if (t.dataset.studio) return;

    const act = t.dataset.act;
    const id = t.dataset.id;
    const list = currentActivities();
    const item = list.find(a => a.id === id);

    switch (act) {
      case 'toggle':
        e.preventDefault();
        if (item) cycleState(item);
        render();
        break;
      case 'row':
        if (id) {
          STUDIO.expanded[id] = !STUDIO.expanded[id];
          render();
        }
        break;
      case 'complete':
        if (item) markState(item, 'COMPLETED');
        render();
        break;
      case 'skip':
        if (item) markState(item, 'INTENTIONALLY_SKIPPED');
        render();
        break;
      case 'undo':
        if (item) markState(item, 'PENDING');
        render();
        break;
      case 'quickadd':
        STUDIO.sheetOpen = true;
        render();
        const inp = document.getElementById('capture-input');
        if (inp) setTimeout(() => inp.focus(), 60);
        break;
      case 'closesheet':
        STUDIO.sheetOpen = false;
        render();
        break;
      case 'addtask': {
        const el = document.getElementById('capture-input');
        addTask(el ? el.value : '', null);
        break;
      }
      case 'nav':
        STUDIO.activeDest = t.dataset.dest;
        STUDIO.sheetOpen = false;
        render();
        break;
      case 'pickday':
        if (t.dataset.day) {
          STUDIO.selectedDay = t.dataset.day;
          render();
        }
        break;
      case 'startfocus':
        STUDIO.activeDest = 'focus';
        STUDIO.focusId = id || null;
        window.STUDIO_FOCUS = { startedAt: Date.now(), runs: {} };
        render();
        break;
      case 'focusreset': {
        const f = window.STUDIO_FOCUS;
        if (f) delete f.runs[id || ''];
        render();
        break;
      }
      default: break;
    }
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && document.activeElement && document.activeElement.id === 'capture-input') {
      addTask(document.activeElement.value, null);
    }
    if (e.key === 'Escape' && STUDIO.sheetOpen) { STUDIO.sheetOpen = false; render(); }
  });
}

/* ---------------------------- studio chrome ------------------------------ */

function syncStudioChrome() {
  if (typeof syncStudioUI === 'function') syncStudioUI();
}
