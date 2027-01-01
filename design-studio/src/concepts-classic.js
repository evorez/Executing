/* ==========================================================================
   EXECUTING — Design Studio · CLASSIC concepts
   Apple-native elegance. Things 3 / Reminders / Calendar.
   A  Today          collapsing title, week strip, seamless grouped list, capture
   B  Daily Brief    one highlighted next action + compact timeline + feed
   C  Organizer      collection-based grouping, expandable projects
   ========================================================================== */

function classicHeader(eyebrow, title, trailing = '') {
  return `
    <div class="cls-head app-pad">
      <div class="cls-head-row">
        <div>
          <div class="eyebrow">${eyebrow}</div>
          <h1 class="title-xl">${title}</h1>
        </div>
        ${trailing}
      </div>
    </div>`;
}

/* --- week strip ----------------------------------------------------------- */
function weekStrip() {
  const today = refDateObj();
  const days = [];
  const mondayOffset = (today.getDay() + 6) % 7; // 0 = Monday
  for (let i = 0; i < 7; i++) {
    const d = new Date(today);
    d.setDate(d.getDate() - mondayOffset + i);
    days.push(d);
  }
  return `
    <div class="cls-week app-pad" role="tablist" aria-label="Week">
      ${days.map(d => {
        const iso = d.toISOString().slice(0, 10);
        const isSel = iso === REF_DATE;
        const isToday = iso === REF_DATE;
        const letter = ['S', 'M', 'T', 'W', 'T', 'F', 'S'][d.getDay()];
        return `<button class="cls-day ${isSel ? 'is-sel' : ''} ${isToday ? 'is-today' : ''}"
          data-act="pickday" data-day="${iso}" aria-pressed="${isSel}" aria-label="${WEEKDAY_NAMES[d.getDay()]} ${d.getDate()}">
          <span class="cls-day-letter">${letter}</span>
          <span class="cls-day-num mono-num">${d.getDate()}</span>
        </button>`;
      }).join('')}
    </div>`;
}

/* --- CLASSIC A — TODAY ---------------------------------------------------- */
RENDERERS['classic:A'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const done = acts.filter(a => a.state === 'COMPLETED');
  const left = acts.filter(a => a.state !== 'COMPLETED' && a.state !== 'INTENTIONALLY_SKIPPED');
  const skipped = acts.filter(a => a.state === 'INTENTIONALLY_SKIPPED');
  const d = refDateObj();

  return `
  <div class="app-scroll">
    ${classicHeader(
      `${WEEKDAY_NAMES[d.getDay()]}, ${MONTH_NAMES[d.getMonth()]} ${d.getDate()}`,
      'Today',
      `<button class="cls-avatar" data-act="nav" data-dest="stats" aria-label="Profile">A</button>`
    )}
    ${weekStrip()}

    ${acts.length === 0 ? `
      <div class="app-pad cls-empty">
        <div class="empty-art">${icon('today', 34)}</div>
        <h2 class="title-lg">Nothing planned yet</h2>
        <p class="empty-note">Add a habit or a task and it appears here for today.</p>
        <button class="btn btn--primary" style="max-width:180px;margin-top:16px" data-act="quickadd">Add something</button>
      </div>
    ` : `
      <div class="app-pad">
        <div class="cls-summary">
          <span class="cls-summary-num mono-num">${sum.pct ?? '—'}${sum.pct === null ? '' : '%'}</span>
          <span class="cls-summary-text">${sum.completed} of ${sum.scheduled} complete${sum.scheduled ? '' : ''}</span>
        </div>
      </div>

      ${left.length ? `
        <div class="app-pad">
          <div class="section-label">Up next<em>${left.length}</em></div>
          <div class="cls-list">
            ${left.map(a => activityRow(a)).join('')}
          </div>
        </div>` : ''}

      ${done.length ? `
        <div class="app-pad">
          <div class="section-label">Completed<em>${done.length}</em></div>
          <div class="cls-list cls-list--done">
            ${done.map(a => activityRow(a)).join('')}
          </div>
        </div>` : ''}

      ${skipped.length ? `
        <div class="app-pad">
          <div class="section-label">Skipped<em>${skipped.length}</em></div>
          <div class="cls-list">
            ${skipped.map(a => activityRow(a)).join('')}
          </div>
        </div>` : ''}
    `}
  </div>
  ${acts.length ? quickCaptureButton() : ''}`;
};

/* --- CLASSIC B — DAILY BRIEF ---------------------------------------------- */
RENDERERS['classic:B'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const d = refDateObj();
  const next = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED');
  const rest = acts.filter(a => a !== next);
  const greet = REF_NOW_MIN < 12 * 60 ? 'Good morning' : REF_NOW_MIN < 18 * 60 ? 'Good afternoon' : 'Good evening';

  return `
  <div class="app-scroll">
    <div class="app-pad" style="padding-top:10px">
      <div class="eyebrow">${greet}, Alex</div>
      <h1 class="title-xl">Your day</h1>
    </div>

    ${next ? `
      <div class="app-pad">
        <div class="cls-brief-card">
          <div class="cls-brief-eyebrow">Next action · ${fmt12(next.time)}</div>
          <div class="cls-brief-title">${next.title}</div>
          <div class="cls-brief-meta">${rowSubtitle(next, next.state) || 'Ready when you are'}</div>
          <div class="cls-brief-actions">
            <button class="btn btn--primary" data-act="complete" data-id="${next.id}">${icon('check', 15)} Complete</button>
            <button class="btn" data-act="startfocus" data-id="${next.id}">${icon('play', 15)} Focus</button>
          </div>
        </div>
      </div>` : ''}

    ${acts.length === 0 ? `
      <div class="app-pad cls-empty">
        <div class="empty-art">${icon('today', 34)}</div>
        <h2 class="title-lg">Nothing planned yet</h2>
        <p class="empty-note">Add a habit or a task and it appears here for today.</p>
        <button class="btn btn--primary" style="max-width:180px;margin-top:16px" data-act="quickadd">Add something</button>
      </div>` : `
      <div class="app-pad">
        <div class="section-label">Your day<em>${sum.completed} of ${sum.scheduled}</em></div>
        <div class="cls-timeline">
          ${acts.map(a => {
            const st = a.state;
            return `<div class="cls-tl-item" data-state="${st}">
              <div class="cls-tl-time mono-num">${a.time}</div>
              <div class="cls-tl-rail"><span class="cls-tl-dot"></span></div>
              <div class="cls-tl-body">
                <div class="cls-tl-title">${a.title}</div>
                <div class="cls-tl-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
              </div>
              <button class="check" data-fill="" data-act="toggle" data-id="${a.id}"
                aria-label="${a.title}" aria-pressed="${st === 'COMPLETED'}">
                <span class="mark">${icon('check', 15)}</span>
              </button>
            </div>`;
          }).join('')}
        </div>
      </div>`}
  </div>
  ${acts.length ? quickCaptureButton() : ''}`;
};

/* --- CLASSIC C — ORGANIZER ------------------------------------------------ */
RENDERERS['classic:C'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const byGroup = [
    { id: 'morning', title: 'Morning', range: '05:00 – 10:00', from: 5 * 60, to: 10 * 60 - 1 },
    { id: 'midday', title: 'Midday', range: '10:00 – 18:00', from: 10 * 60, to: 18 * 60 - 1 },
    { id: 'evening', title: 'Evening', range: '18:00 – 23:59', from: 18 * 60, to: 23 * 60 + 59 },
  ];
  const groups = byGroup.map(g => {
    const items = acts.filter(a => {
      const t = timeToMinutes(a.time);
      return t >= g.from && t <= g.to;
    });
    return { ...g, items };
  }).filter(g => g.items.length);

  return `
  <div class="app-scroll">
    <div class="app-pad" style="padding-top:10px">
      <div class="eyebrow">Organizer</div>
      <h1 class="title-xl">Today</h1>
      <div class="cls-coll-tools">
        <button class="cls-chip" data-act="nav" data-dest="habits">${icon('habits', 15)} Habits</button>
        <button class="cls-chip" data-act="nav" data-dest="tasks">${icon('tasks', 15)} Projects</button>
        <button class="cls-chip" data-act="nav" data-dest="stats">${icon('stats', 15)} Stats</button>
      </div>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad cls-empty">
        <div class="empty-art">${icon('layers', 34)}</div>
        <h2 class="title-lg">No collections yet</h2>
        <p class="empty-note">Group today's work into time collections.</p>
        <button class="btn btn--primary" style="max-width:180px;margin-top:16px" data-act="quickadd">Add something</button>
      </div>` : groups.map(g => `
      <div class="app-pad">
        <div class="section-label">${g.title}<em>${g.range}</em></div>
        <div class="cls-collection">
          ${g.items.map(a => `
            <div class="cls-col-row" data-state="${a.state}">
              <div class="cls-col-info">
                <div class="cls-col-title">${a.title}</div>
                <div class="cls-col-sub">${rowSubtitle(a, a.state) || (a.state === 'PENDING' ? 'Scheduled' : '—')}</div>
              </div>
              <button class="check" data-act="toggle" data-id="${a.id}" aria-label="${a.title}">
                <span class="mark">${icon('check', 15)}</span>
              </button>
            </div>`).join('')}
        </div>
      </div>`).join('')}

    ${acts.length ? `
      <div class="app-pad" style="margin-top:24px;padding-bottom:80px">
        <div class="cls-coll-footer">
          <span>${sum.completed} of ${sum.scheduled} complete today</span>
          <button class="cls-chip cls-chip--accent" data-act="quickadd">${icon('plus', 14)} Add to today</button>
        </div>
      </div>` : ''}
  </div>`;
};
