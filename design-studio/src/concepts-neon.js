/* ==========================================================================
   EXECUTING — Design Studio · NEON concepts
   Living time. Structured / Apple Fitness / live-activity surfaces.
   A  Live Timeline   chronological path, moving now-marker, glowing trail
   B  Time Orbit      the real 24-hour day: schedule, current time, tap to inspect
   C  Active Session  one live session surface with controls
   ========================================================================== */

const NEON_DAY_START = 5 * 60;      // the visual day runs 05:00 → 23:00
const NEON_DAY_END = 23 * 60;
const NEON_PPM = 1.1;               // px per minute in the timeline

function neonNowLabel() {
  return minutesToTime(REF_NOW_MIN);
}

/* duration in minutes for an activity, used to size blocks honestly */
function neonDuration(a) {
  if (a.type === 'duration') return Math.max(15, a.target);
  return 30;
}

/* --- NEON A — LIVE TIMELINE ---------------------------------------------- */
RENDERERS['neon:A'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const d = refDateObj();
  const nowMin = REF_NOW_MIN;

  return `
  <div class="app-scroll">
    <div class="app-pad neon-head">
      <div class="neon-head-row">
        <div>
          <div class="neon-kicker">${WEEKDAY_NAMES[d.getDay()]} ${d.getDate()} ${MONTH_NAMES[d.getMonth()].slice(0, 3)}</div>
          <h1 class="neon-title">Today</h1>
        </div>
        <div class="neon-now-pill"><span class="neon-now-dot"></span>${neonNowLabel()}</div>
      </div>
      <div class="neon-sub">${acts.length ? `${sum.completed} of ${sum.scheduled} complete` : 'Nothing planned'}</div>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad neon-empty">
        <div class="neon-empty-art">${icon('timer', 30)}</div>
        <h2 class="neon-h2">An open day</h2>
        <p class="neon-note">Nothing is on the timeline yet. Add an activity and it will take its place on the path.</p>
        <button class="neon-btn" data-act="quickadd">${icon('plus', 15)} Add activity</button>
      </div>` : `
      <div class="app-pad">
        <div class="neon-rail">
          ${acts.map((a, i) => {
            const st = a.state;
            const passed = timeToMinutes(a.time) <= nowMin;
            const nextPassed = i + 1 >= acts.length ? true : timeToMinutes(acts[i + 1].time) <= nowMin;
            const row = `
              <div class="neon-line-item" data-state="${st}" data-passed="${passed}">
                <div class="neon-line-time mono-num">${a.time}</div>
                <div class="neon-line-spine">
                  <span class="neon-line-node" data-state="${st}"></span>
                  <span class="neon-line-stem" aria-hidden="true"></span>
                </div>
                <div class="neon-line-card">
                  <div class="neon-line-top">
                    <div class="neon-line-title">${a.title}</div>
                    <button class="check" data-act="toggle" data-id="${a.id}" aria-label="${a.title}">
                      <span class="mark">${icon('check', 15)}</span>
                    </button>
                  </div>
                  <div class="neon-line-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
                </div>
              </div>`;
            return (passed && !nextPassed ? row + nowMarkerRow() : row);
          }).join('')}
        </div>
        <div class="neon-foot">${sum.completed} of ${sum.scheduled} complete today</div>
      </div>`}
  </div>`;
};

function nowMarkerRow() {
  return `<div class="neon-nowrow" aria-hidden="true">
    <div class="neon-nowrow-time mono-num">${neonNowLabel()}</div>
    <div class="neon-nowrow-line"></div>
  </div>`;
}


/* One shared legend vocabulary: the state colours on the orbit are the same
   ones used by the row ticks, so the two always agree. */
function stateCounts(acts) {
  const order = ['COMPLETED', 'PENDING', 'PARTIALLY_COMPLETED', 'INTENTIONALLY_SKIPPED', 'MISSED'];
  const label = {
    COMPLETED: 'done', PENDING: 'planned', PARTIALLY_COMPLETED: 'partial',
    INTENTIONALLY_SKIPPED: 'skipped', MISSED: 'missed',
  };
  return order
    .map(st => [st, label[st], acts.filter(a => a.state === st).length])
    .filter(([, , n]) => n > 0);
}

/* --- NEON B — TIME ORBIT ------------------------------------------------- */
RENDERERS['neon:B'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const d = refDateObj();

  /* the orbit is a 24-hour clock face: 00:00 at the top, clockwise.
     Each activity becomes an arc from start to start+duration. */
  const R = 118, CX = 150, CY = 150, SW = 14;
  const circ = 2 * Math.PI * R;
  const seg = (a) => {
    const startMin = timeToMinutes(a.time);
    const dur = Math.min(neonDuration(a), 180);
    const a0 = (startMin / 1440) * 2 * Math.PI - Math.PI / 2;
    const a1 = ((startMin + dur) / 1440) * 2 * Math.PI - Math.PI / 2;
    const x0 = CX + R * Math.cos(a0), y0 = CY + R * Math.sin(a0);
    const x1 = CX + R * Math.cos(a1), y1 = CY + R * Math.sin(a1);
    const large = (a1 - a0) > Math.PI ? 1 : 0;
    return { path: `M ${x0.toFixed(2)} ${y0.toFixed(2)} A ${R} ${R} 0 ${large} 1 ${x1.toFixed(2)} ${y1.toFixed(2)}`, a0, a1 };
  };
  const nowAngle = (REF_NOW_MIN / 1440) * 2 * Math.PI - Math.PI / 2;
  const nowX = CX + R * Math.cos(nowAngle), nowY = CY + R * Math.sin(nowAngle);

  return `
  <div class="app-scroll">
    <div class="app-pad neon-head">
      <div class="neon-head-row">
        <div>
          <div class="neon-kicker">${WEEKDAY_NAMES[d.getDay()]} ${d.getDate()} ${MONTH_NAMES[d.getMonth()].slice(0, 3)}</div>
          <h1 class="neon-title">Orbit</h1>
        </div>
      </div>
    </div>

    <div class="app-pad">
      <div class="neon-orbit-wrap">
        <svg class="neon-orbit" viewBox="0 0 300 300" role="img" aria-label="Today as a 24 hour orbit">
          <circle cx="${CX}" cy="${CY}" r="${R}" fill="none" stroke="var(--line)" stroke-width="${SW}" />
          ${acts.map(a => {
            const s = seg(a);
            const color = a.state === 'COMPLETED' ? 'var(--done)'
              : a.state === 'INTENTIONALLY_SKIPPED' ? 'var(--skipped)'
              : a.state === 'MISSED' ? 'var(--missed)'
              : a.state === 'PARTIALLY_COMPLETED' ? 'var(--partial)' : 'var(--accent)';
            /* a planned activity is a lighter arc so a completed one reads as
               solid at a glance -- accent and done are close in some palettes */
            const opacity = a.state === 'INTENTIONALLY_SKIPPED' ? 0.42
              : a.state === 'PENDING' ? 0.34 : 1;
            return `<path d="${s.path}" fill="none" stroke="${color}" stroke-width="${SW}"
              stroke-linecap="round" opacity="${opacity}"><title>${a.title} · ${fmt12(a.time)}</title></path>`;
          }).join('')}
          <line x1="${(CX + 78 * Math.cos(nowAngle)).toFixed(2)}" y1="${(CY + 78 * Math.sin(nowAngle)).toFixed(2)}"
            x2="${nowX.toFixed(2)}" y2="${nowY.toFixed(2)}"
            stroke="var(--fg)" stroke-width="2" stroke-linecap="round" opacity=".55" />
          <circle cx="${nowX.toFixed(2)}" cy="${nowY.toFixed(2)}" r="6" fill="var(--fg)" />
        </svg>
        <div class="neon-orbit-centre">
          <div class="neon-orbit-pct mono-num">${sum.pct === null ? '—' : sum.pct + '%'}</div>
          <div class="neon-orbit-sub">${acts.length ? `${sum.completed} of ${sum.scheduled} done` : 'No plan'}</div>
          <div class="neon-orbit-now"><span class="neon-now-dot"></span>${neonNowLabel()} now</div>
        </div>
      </div>
      ${acts.length ? `<div class="neon-orbit-legend">
        ${stateCounts(acts).map(([state, label, n]) => `
          <span class="neon-lg-item"><i class="neon-lg-dot" data-state="${state}"></i>${n} ${label}</span>`).join('')}
      </div>` : ''}
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad neon-empty neon-empty--compact">
        <h2 class="neon-h2">An open day</h2>
        <p class="neon-note">Add an activity to place it on the orbit.</p>
        <button class="neon-btn" data-act="quickadd">${icon('plus', 15)} Add activity</button>
      </div>` : `
      <div class="app-pad">
        <div class="neon-list">
          ${acts.map(a => {
            const st = a.state;
            return `<div class="neon-row" data-state="${st}">
              <span class="neon-row-tick" data-state="${st}"></span>
              <span class="neon-row-time mono-num">${a.time}</span>
              <div class="neon-row-main">
                <div class="neon-row-title">${a.title}</div>
                <div class="neon-row-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
              </div>
              <button class="check" data-act="toggle" data-id="${a.id}" aria-label="${a.title}">
                <span class="mark">${icon('check', 15)}</span>
              </button>
            </div>`;
          }).join('')}
        </div>
      </div>`}
  </div>`;
};

/* --- NEON C — ACTIVE SESSION --------------------------------------------- */
RENDERERS['neon:C'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const active = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED') || acts[0];
  const rest = acts.filter(a => a !== active);
  const d = refDateObj();

  const elapsedPct = active && active.type === 'duration' && active.target > 0
    ? Math.round((active.logged / active.target) * 100) : 0;

  return `
  <div class="app-scroll">
    <div class="app-pad neon-head">
      <div class="neon-head-row">
        <div>
          <div class="neon-kicker">${WEEKDAY_NAMES[d.getDay()]} ${d.getDate()} ${MONTH_NAMES[d.getMonth()].slice(0, 3)}</div>
          <h1 class="neon-title">Session</h1>
        </div>
        <div class="neon-now-pill"><span class="neon-now-dot"></span>${neonNowLabel()}</div>
      </div>
    </div>

    ${!active ? `
      <div class="app-pad neon-empty">
        <div class="neon-empty-art">${icon('play', 30)}</div>
        <h2 class="neon-h2">Nothing to run</h2>
        <p class="neon-note">Add an activity and it becomes the session you can start from here.</p>
        <button class="neon-btn" data-act="quickadd">${icon('plus', 15)} Add activity</button>
      </div>` : `
      <div class="app-pad">
        <div class="neon-session" data-state="${active.state}">
          <div class="neon-session-top">
            <span class="neon-session-tag">${active.state === 'PARTIALLY_COMPLETED' ? 'In progress' : active.state === 'COMPLETED' ? 'Complete' : 'Up next'}</span>
            <span class="neon-session-time mono-num">${fmt12(active.time)}</span>
          </div>
          <div class="neon-session-title">${active.title}</div>
          <div class="neon-session-sub">${rowSubtitle(active, active.state) || '—'}</div>

          <div class="neon-session-progress" aria-hidden="true">
            <span style="width:${active.state === 'COMPLETED' ? 100 : elapsedPct}%"></span>
          </div>

          <div class="neon-session-controls">
            <button class="neon-ctl neon-ctl--primary" data-act="complete" data-id="${active.id}">
              ${icon('play', 20)}
            </button>
            <button class="neon-ctl" data-act="skip" data-id="${active.id}" aria-label="Skip">
              ${icon('skip', 18)}
            </button>
            <button class="neon-ctl" data-act="nav" data-dest="focus" aria-label="Open focus">
              ${icon('timer', 18)}
            </button>
          </div>
        </div>
      </div>

      ${rest.length ? `
        <div class="app-pad">
          <div class="neon-section">Up next<em>${rest.length}</em></div>
          <div class="neon-queue">
            ${rest.map(a => {
              const st = a.state;
              return `<div class="neon-q" data-state="${st}">
                <span class="neon-q-time mono-num">${a.time}</span>
                <div class="neon-q-main">
                  <div class="neon-q-title">${a.title}</div>
                  <div class="neon-q-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
                </div>
                <button class="check" data-act="toggle" data-id="${a.id}" aria-label="${a.title}">
                  <span class="mark">${icon('check', 15)}</span>
                </button>
              </div>`;
            }).join('')}
          </div>
        </div>` : ''}`}

    ${acts.length ? `
      <div class="app-pad" style="margin-top:20px">
        <div class="neon-foot">${sum.completed} of ${sum.scheduled} complete today</div>
      </div>` : ''}
  </div>`;
};
