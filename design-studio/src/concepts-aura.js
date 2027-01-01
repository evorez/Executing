/* ==========================================================================
   EXECUTING — Design Studio · AURA concepts
   Cinematic serenity. Apple Weather / Journal / Day One / Endel.
   A  Living Landscape  layered original landscape, sky by time of day
   B  Daily Journal     editorial date, greeting, immersive artwork, quiet agenda
   C  Mindful Focus     one meaningful activity, soft environmental motion
   ========================================================================== */

/* Time-of-day sky stops, keyed to the reference clock (10:24 → day). */
function auraPhase() {
  if (REF_NOW_MIN < 7 * 60) return 'dawn';
  if (REF_NOW_MIN < 11 * 60) return 'morning';
  if (REF_NOW_MIN < 16 * 60) return 'day';
  if (REF_NOW_MIN < 19 * 60 + 30) return 'dusk';
  return 'night';
}

const AURA_SKY = {
  dawn: {
    light: ['#fbe7d6', '#f7d3c4', '#e8c3d8', '#d9c9ec'], ink: '#2b2130',
  },
  morning: {
    light: ['#eaf3f7', '#d4e6f2', '#c2dcf0', '#dce8f2'], ink: '#15212b',
  },
  day: {
    light: ['#e8f1fa', '#d6e6f6', '#c7dcf2', '#e3ecf6'], ink: '#121c26',
  },
  dusk: {
    light: ['#f7d9c6', '#f0b9a4', '#c98b9a', '#6f5d86'], ink: '#231a2b',
  },
  night: {
    light: ['#152238', '#1d2a44', '#2a3550', '#3a2f52'], ink: '#f2eee6',
  },
};
const AURA_SKY_DARK = {
  dawn: ['#2a2233', '#3b2a3a', '#5a3446', '#7a4350'],
  morning: ['#12202e', '#182b3c', '#1f3a4d', '#27485c'],
  day: ['#101d2b', '#152538', '#1b3145', '#213b52'],
  dusk: ['#2b1c2e', '#452340', '#6a3149', '#8f3f52'],
  night: ['#0a1120', '#0e1728', '#131e31', '#1a2640'],
};

function auraSkyStops() {
  const phase = auraPhase();
  return STUDIO.mode === 'dark' ? AURA_SKY_DARK[phase] : AURA_SKY[phase].light;
}

/* Original layered landscape: sky, sun, far/mid/near mountain ridges, foreground.
   Six layers of hand-authored vector paths — no photo, no borrowed art. */
function auraLandscape(height = 300) {
  const stops = auraSkyStops();
  const phase = auraPhase();
  const sunY = phase === 'night' ? 92 : phase === 'day' ? 80 : phase === 'dusk' ? 150 : 130;
  const sunX = phase === 'dusk' ? 232 : 150;
  const sunR = phase === 'night' ? 16 : 26;
  const night = phase === 'night';
  const uid = 'ls_' + Math.random().toString(36).slice(2, 8);

  return `
  <svg class="aura-land" viewBox="0 0 390 ${height}" preserveAspectRatio="xMidYMax slice"
    role="img" aria-label="Layered landscape illustration">
    <defs>
      <linearGradient id="${uid}_sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="${stops[0]}"/>
        <stop offset=".38" stop-color="${stops[1]}"/>
        <stop offset=".68" stop-color="${stops[2]}"/>
        <stop offset="1" stop-color="${stops[3]}"/>
      </linearGradient>
      <linearGradient id="${uid}_haze" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="${stops[2]}" stop-opacity="0"/>
        <stop offset="1" stop-color="${stops[2]}" stop-opacity=".85"/>
      </linearGradient>
      <radialGradient id="${uid}_glow" cx="50%" cy="50%" r="50%">
        <stop offset="0" stop-color="${night ? '#cfd8ff' : '#fff3d6'}" stop-opacity="${night ? .5 : .85}"/>
        <stop offset="1" stop-color="${night ? '#cfd8ff' : '#fff3d6'}" stop-opacity="0"/>
      </radialGradient>
    </defs>

    <rect width="390" height="${height}" fill="url(#${uid}_sky)"/>

    ${night ? `<g fill="#e8eeff" opacity=".7">
      <circle cx="42" cy="38" r="1.1"/><circle cx="88" cy="24" r=".9"/>
      <circle cx="146" cy="52" r="1"/><circle cx="212" cy="30" r=".8"/>
      <circle cx="276" cy="58" r="1.1"/><circle cx="330" cy="36" r=".9"/>
      <circle cx="360" cy="72" r=".7"/><circle cx="24" cy="70" r=".8"/>
    </g>` : ''}

    <circle cx="${sunX}" cy="${sunY}" r="${sunR * 3.4}" fill="url(#${uid}_glow)"/>
    <circle cx="${sunX}" cy="${sunY}" r="${sunR}" fill="${night ? '#dfe6ff' : '#fff6e0'}"
      opacity="${night ? .9 : .95}"/>

    <!-- far ridge -->
    <path d="M0 ${height} L0 ${height * .52} C 40 ${height * .44} 70 ${height * .50} 108 ${height * .43}
      C 150 ${height * .36} 178 ${height * .47} 214 ${height * .42} C 250 ${height * .37} 286 ${height * .46}
      326 ${height * .41} C 356 ${height * .37} 376 ${height * .44} 390 ${height * .40} L390 ${height} Z"
      fill="${stops[3]}" opacity=".55"/>
    <rect y="${height * .34}" width="390" height="${height * .30}" fill="url(#${uid}_haze)" opacity=".6"/>

    <!-- mid ridge -->
    <path d="M0 ${height} L0 ${height * .64} C 34 ${height * .57} 62 ${height * .66} 96 ${height * .59}
      C 132 ${height * .52} 158 ${height * .63} 198 ${height * .57} C 236 ${height * .51} 268 ${height * .62}
      306 ${height * .56} C 340 ${height * .51} 366 ${height * .60} 390 ${height * .55} L390 ${height} Z"
      fill="${stops[3]}" opacity=".78"/>

    <!-- near ridge -->
    <path d="M0 ${height} L0 ${height * .80} C 40 ${height * .74} 74 ${height * .82} 112 ${height * .76}
      C 150 ${height * .70} 180 ${height * .79} 218 ${height * .74} C 256 ${height * .69} 292 ${height * .79}
      330 ${height * .73} C 356 ${height * .70} 376 ${height * .76} 390 ${height * .72} L390 ${height} Z"
      fill="${stops[3]}" opacity=".92"/>

    <!-- foreground silhouette -->
    <path d="M0 ${height} L0 ${height * .93} C 44 ${height * .89} 82 ${height * .95} 128 ${height * .90}
      C 170 ${height * .86} 208 ${height * .93} 250 ${height * .89} C 292 ${height * .85} 330 ${height * .92}
      368 ${height * .88} C 378 ${height * .87} 386 ${height * .90} 390 ${height * .89} L390 ${height} Z"
      fill="${stops[3]}"/>
  </svg>`;
}

/* --- AURA A — LIVING LANDSCAPE ------------------------------------------ */
RENDERERS['aura:A'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const d = refDateObj();
  const next = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED');

  return `
  <div class="app-scroll aura-scroll">
    <div class="aura-hero">
      ${auraLandscape(330)}
      <div class="aura-hero-text">
        <div class="aura-hero-eyebrow">${WEEKDAY_NAMES[d.getDay()]} · ${MONTH_NAMES[d.getMonth()]} ${d.getDate()}</div>
        <h1 class="aura-hero-title">${greetingWord()}</h1>
        <p class="aura-hero-sub">${acts.length ? `${sum.completed} of ${sum.scheduled} complete` : 'A quiet day ahead'}</p>
      </div>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad aura-empty">
        <h2 class="aura-h2">Nothing planned</h2>
        <p class="aura-note">Your day is an open page. Add a habit or a task to begin.</p>
        <button class="aura-btn" data-act="quickadd">${icon('plus', 15)} Add something</button>
      </div>` : `
      <div class="app-pad">
        ${next ? `
          <div class="aura-now">
            <div class="aura-now-label">Now</div>
            <div class="aura-now-title">${next.title}</div>
            <div class="aura-now-sub">${fmt12(next.time)} · ${rowSubtitle(next, next.state) || 'ready'}</div>
            <div class="aura-now-actions">
              <button class="aura-btn aura-btn--quiet" data-act="complete" data-id="${next.id}">${icon('check', 15)} Complete</button>
              <button class="aura-btn aura-btn--ghost" data-act="nav" data-dest="focus">${icon('play', 15)} Focus</button>
            </div>
          </div>` : ''}

        <div class="aura-agenda">
          <div class="aura-section">Today</div>
          ${acts.map(a => {
            const st = a.state;
            return `<div class="aura-row" data-state="${st}">
              <div class="aura-row-num mono-num">${a.time.slice(0, 5)}</div>
              <div class="aura-row-main">
                <div class="aura-row-title">${a.title}</div>
                <div class="aura-row-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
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

function greetingWord() {
  if (REF_NOW_MIN < 12 * 60) return 'Good morning';
  if (REF_NOW_MIN < 18 * 60) return 'Good afternoon';
  return 'Good evening';
}

/* --- AURA B — DAILY JOURNAL ---------------------------------------------- */
RENDERERS['aura:B'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const d = refDateObj();
  const next = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED');

  return `
  <div class="app-scroll aura-scroll">
    <div class="app-pad aura-j-head">
      <div class="aura-j-date mono-num">${d.getDate()}</div>
      <div class="aura-j-meta">
        <div class="aura-j-month">${MONTH_NAMES[d.getMonth()]} ${d.getFullYear()}</div>
        <div class="aura-j-dayeyebrow">${WEEKDAY_NAMES[d.getDay()]}</div>
      </div>
    </div>

    <div class="app-pad">
      <h1 class="aura-j-title">${greetingWord()},<br/>Alex.</h1>
      <p class="aura-j-lede">${acts.length === 0
        ? 'There is nothing on the page today. That is allowed.'
        : `${sum.completed} of ${sum.scheduled} activities done. ${next ? 'Next is ' + next.title + '.' : 'Everything is complete.'}`}</p>
    </div>

    <div class="app-pad">
      <div class="aura-frame">
        ${auraLandscape(210)}
        <div class="aura-frame-cap">${phaseWord()}</div>
      </div>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad aura-empty">
        <p class="aura-note">Write the first line of today: add a habit or a task.</p>
        <button class="aura-btn" data-act="quickadd">${icon('plus', 15)} Add something</button>
      </div>` : `
      <div class="app-pad">
        <div class="aura-section">The day's pages</div>
        ${acts.map(a => {
          const st = a.state;
          return `<div class="aura-page" data-state="${st}">
            <div class="aura-page-head">
              <span class="aura-page-time mono-num">${fmt12(a.time)}</span>
            </div>
            <div class="aura-page-title">${a.title}</div>
            <div class="aura-page-sub">${a.state === 'COMPLETED' ? 'Done' : a.state === 'MISSED' ? 'Missed' : a.state === 'INTENTIONALLY_SKIPPED' ? 'Skipped' : a.state === 'PARTIALLY_COMPLETED' ? 'In progress' : (rowSubtitle(a, st) || 'Scheduled')}</div>
            <button class="check aura-page-check" data-act="toggle" data-id="${a.id}" aria-label="${a.title}">
              <span class="mark">${icon('check', 15)}</span>
            </button>
          </div>`;
        }).join('')}
      </div>`}

    <div class="app-pad aura-reflect">
      <button class="aura-reflect-btn" data-act="quickadd">
        <span class="aura-reflect-ic">${icon('pen', 18)}</span>
        <span class="aura-reflect-t">Write a reflection…</span>
      </button>
    </div>
  </div>`;
};

function phaseWord() {
  const p = auraPhase();
  return { dawn: 'Dawn', morning: 'Morning', day: 'Midday', dusk: 'Dusk', night: 'Night' }[p];
}

/* --- AURA C — MINDFUL FOCUS ---------------------------------------------- */
RENDERERS['aura:C'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const active = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED') || acts[0];
  const activeTime = active ? timeToMinutes(active.time) : 0;
  const later = acts.filter(a => a !== active && timeToMinutes(a.time) > activeTime);

  return `
  <div class="app-scroll aura-scroll">
    <div class="aura-scene">
      ${auraLandscape(360)}
      <div class="aura-scene-veil"></div>
    </div>

    ${!active ? `
      <div class="app-pad aura-empty">
        <h2 class="aura-h2">Nothing to focus on</h2>
        <p class="aura-note">Add an activity and it becomes your one thing for the next stretch of the day.</p>
        <button class="aura-btn" data-act="quickadd">${icon('plus', 15)} Add something</button>
      </div>` : `
      <div class="app-pad aura-focus">
        <div class="aura-focus-kicker">${phaseWord()} · one thing</div>
        <h1 class="aura-focus-title">${active.title}</h1>
        <p class="aura-focus-sub">${rowSubtitle(active, active.state) || 'ready when you are'}</p>
        <div class="aura-focus-actions">
          <button class="aura-btn" data-act="complete" data-id="${active.id}">${icon('check', 15)} Complete</button>
          <button class="aura-btn aura-btn--ghost" data-act="nav" data-dest="focus">${icon('play', 15)} Focus</button>
        </div>
      </div>

      ${later.length ? `
        <div class="app-pad">
          <div class="aura-section">Later</div>
          <div class="aura-later">
            ${later.map(a => {
              const st = a.state;
              return `<button class="aura-later-row" data-state="${st}" data-act="toggle" data-id="${a.id}">
                <span class="aura-later-dot" data-state="${st}"></span>
                <span class="aura-later-title">${a.title}</span>
                <span class="aura-later-time mono-num">${a.time}</span>
              </button>`;
            }).join('')}
          </div>
          <div class="aura-foot">${sum.completed} of ${sum.scheduled} complete today</div>
        </div>` : ''}`}
  </div>`;
};
