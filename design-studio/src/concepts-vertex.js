/* ==========================================================================
   EXECUTING — Design Studio · VERTEX concepts
   Precision OS. Linear / Nothing OS / Swiss graphic design / Streaks.
   A  Control Center   asymmetric modular grid, one large metric, operational timeline
   B  Discipline Map   seven-day activity map + compact execution queue
   C  Command Mode     typography-first, command palette, numbered priorities
   ========================================================================== */

/* shared: seven-day activity map ----------------------------------------- */
function vertexMap(interactive = true) {
  const acts = sortedActivities();
  if (!acts.length) return '';
  const history = dayHistory();

  return `
    <div class="vx-map" role="grid" aria-label="Seven day activity map">
      <div class="vx-map-head">
        <span class="vx-map-corner"></span>
        ${history.map(d => {
          const day = d.date;
          const label = ['S', 'M', 'T', 'W', 'T', 'F', 'S'][day.getDay()];
          const isSel = d.iso === REF_DATE;
          return `<button class="vx-map-day ${isSel ? 'is-sel' : ''}" data-act="pickday" data-day="${d.iso}"
            aria-pressed="${isSel}" aria-label="${WEEKDAY_NAMES[day.getDay()]} ${day.getDate()}">${label}</button>`;
        }).join('')}
      </div>
      ${acts.map(a => `
        <div class="vx-map-row">
          <div class="vx-map-label" title="${a.title}">${a.title}</div>
          ${history.map(d => {
            const cell = d.cells.find(c => c.id === a.id);
            const isToday = d.iso === REF_DATE;
            const st = isToday ? a.state : (cell && cell.state ? cell.state : 'NOT_SCHEDULED');
            return `<button class="vx-cell" data-state="${st}" data-act="pickday" data-day="${d.iso}"
              aria-label="${a.title} ${d.iso} ${st === 'NOT_SCHEDULED' ? 'not scheduled' : st.toLowerCase()}">
              ${st === 'COMPLETED' ? icon('check', 11) : ''}
            </button>`;
          }).join('')}
        </div>`).join('')}
    </div>`;
}

/* small legend so the map is readable in grayscale */
function vertexLegend() {
  return `
    <div class="vx-legend">
      <span><i class="vx-sw vx-sw--done"></i>Complete</span>
      <span><i class="vx-sw vx-sw--partial"></i>Partial</span>
      <span><i class="vx-sw vx-sw--missed"></i>Missed</span>
      <span><i class="vx-sw vx-sw--skipped"></i>Skipped</span>
      <span><i class="vx-sw vx-sw--none"></i>Not scheduled</span>
    </div>`;
}

/* --- VERTEX A — CONTROL CENTER ------------------------------------------- */
RENDERERS['vertex:A'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const week = weekRate(dayHistory());
  const next = acts.find(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED');

  return `
  <div class="app-scroll">
    <div class="app-pad vx-head">
      <div class="vx-head-row">
        <div>
          <div class="vx-code">EXECUTION · ${REF_DATE.replace(/-/g, '.')}</div>
          <h1 class="vx-title">CONTROL</h1>
        </div>
        <button class="vx-iconbtn" data-act="nav" data-dest="stats" aria-label="Stats">${icon('stats', 20)}</button>
      </div>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad vx-empty">
        <div class="vx-empty-mark">${icon('target', 30)}</div>
        <h2 class="vx-h2">No plan for today</h2>
        <p class="vx-note">Nothing is scheduled, so there is no rate to report. Add an activity to begin tracking.</p>
        <button class="vx-btn" data-act="quickadd">${icon('plus', 15)} ADD ACTIVITY</button>
      </div>` : `
      <div class="app-pad vx-grid">
        <div class="vx-tile vx-tile--metric">
          <div class="vx-tile-label">Day rate</div>
          <div class="vx-metric">${sum.pct ?? '—'}<span>%</span></div>
          <div class="vx-metric-sub">${sum.completed}/${sum.scheduled} complete</div>
          <div class="vx-bar" aria-hidden="true">
            <span class="vx-bar-fill" style="width:${sum.pct || 0}%"></span>
          </div>
        </div>
        <div class="vx-tile vx-tile--stat">
          <div class="vx-tile-label">Week rate</div>
          <div class="vx-stat">${week.rate === null ? '—' : week.rate + '<span>%</span>'}</div>
          <div class="vx-stat-sub">${week.scheduled} scheduled</div>
        </div>
        <div class="vx-tile vx-tile--stat">
          <div class="vx-tile-label">Skipped</div>
          <div class="vx-stat">${sum.skipped}</div>
          <div class="vx-stat-sub">excluded from rate</div>
        </div>
      </div>

      ${next ? `
        <div class="app-pad vx-actions">
          <div class="vx-tile-label">Next</div>
          <div class="vx-next">
            <div class="vx-next-main">
              <div class="vx-next-title">${next.title}</div>
              <div class="vx-next-sub">${fmt12(next.time)} · ${rowSubtitle(next, next.state) || 'pending'}</div>
            </div>
            <button class="vx-btn vx-btn--sm" data-act="complete" data-id="${next.id}">${icon('check', 14)} COMPLETE</button>
          </div>
        </div>` : ''}

      <div class="app-pad">
        <div class="vx-section">Operational timeline<em>${acts.length}</em></div>
        <div class="vx-queue">
          ${acts.map(a => {
            const st = a.state;
            return `<div class="vx-q-row" data-state="${st}">
              <span class="vx-q-time mono-num">${a.time}</span>
              <span class="vx-q-dot" data-state="${st}"></span>
              <div class="vx-q-main">
                <div class="vx-q-title">${a.title}</div>
                <div class="vx-q-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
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

/* --- VERTEX B — DISCIPLINE MAP ------------------------------------------- */
RENDERERS['vertex:B'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const hist = dayHistory();
  const dayCells = hist[hist.length - 1].cells;
  const dayCompleted = dayCells.filter(c => c.state === 'COMPLETED').length;

  return `
  <div class="app-scroll">
    <div class="app-pad vx-head">
      <div class="vx-head-row">
        <div>
          <div class="vx-code">DISCIPLINE · WEEK 03</div>
          <h1 class="vx-title">MAP</h1>
        </div>
        <button class="vx-iconbtn" data-act="nav" data-dest="stats" aria-label="Stats">${icon('stats', 20)}</button>
      </div>
    </div>

    ${DATASETS[STUDIO.dataset].activities.length === 0 ? `
      <div class="app-pad vx-empty">
        <div class="vx-empty-mark">${icon('target', 30)}</div>
        <h2 class="vx-h2">No activity to map</h2>
        <p class="vx-note">Add a habit and its history appears here across the seven days.</p>
        <button class="vx-btn" data-act="quickadd">${icon('plus', 15)} ADD ACTIVITY</button>
      </div>` : `
      <div class="app-pad">
        <div class="vx-card">
          ${vertexMap()}
          ${vertexLegend()}
        </div>
      </div>

      <div class="app-pad">
        <div class="vx-strip">
          <div class="vx-strip-item">
            <div class="vx-tile-label">Selected day</div>
            <div class="vx-strip-value">${dayCompleted}/${dayCells.filter(c => c.state !== 'INTENTIONALLY_SKIPPED').length}</div>
          </div>
          <div class="vx-strip-item">
            <div class="vx-tile-label">Day rate</div>
            <div class="vx-strip-value">${sum.pct === null ? '—' : sum.pct + '%'}</div>
          </div>
          <div class="vx-strip-item">
            <div class="vx-tile-label">Streak</div>
            <div class="vx-strip-value">${longestStreak(acts)}</div>
          </div>
        </div>
      </div>

      <div class="app-pad">
        <div class="vx-section">Execution queue<em>${acts.length}</em></div>
        <div class="vx-queue">
          ${acts.map(a => {
            const st = a.state;
            return `<div class="vx-q-row" data-state="${st}">
              <span class="vx-q-time mono-num">${a.time}</span>
              <span class="vx-q-dot" data-state="${st}"></span>
              <div class="vx-q-main">
                <div class="vx-q-title">${a.title}</div>
                <div class="vx-q-sub">${rowSubtitle(a, st) || (st === 'PENDING' ? 'Scheduled' : '—')}</div>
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

/* --- VERTEX C — COMMAND MODE -------------------------------------------- */
RENDERERS['vertex:C'] = () => {
  const acts = sortedActivities();
  const sum = daySummary();
  const numbered = acts.filter(a => a.state === 'PENDING' || a.state === 'PARTIALLY_COMPLETED');
  const done = acts.filter(a => a.state === 'COMPLETED');
  const skipped = acts.filter(a => a.state === 'INTENTIONALLY_SKIPPED');
  const missed = acts.filter(a => a.state === 'MISSED');

  return `
  <div class="app-scroll">
    <div class="app-pad vx-cmd-head">
      <div class="vx-code">COMMAND MODE</div>
      <h1 class="vx-title">TODAY</h1>
      <div class="vx-cmd-sub mono-num">${sum.pct === null ? '—' : sum.pct + '%'} · ${sum.completed}/${sum.scheduled}</div>
    </div>

    <div class="app-pad">
      <button class="vx-cmd-palette" data-act="quickadd">
        <span class="vx-cmd-palette-ic">${icon('search', 17)}</span>
        <span class="vx-cmd-palette-t">Run a command…</span>
        <span class="vx-cmd-palette-k">⌘K</span>
      </button>
    </div>

    ${acts.length === 0 ? `
      <div class="app-pad vx-empty">
        <div class="vx-empty-mark">${icon('command', 30)}</div>
        <h2 class="vx-h2">Nothing queued</h2>
        <p class="vx-note">No activities scheduled for today. Run a command to add one.</p>
      </div>` : `
      <div class="app-pad">
        <div class="vx-section">Queue<em>${numbered.length}</em></div>
        <div class="vx-cmd-list">
          ${numbered.map((a, i) => `
            <div class="vx-cmd-row" data-state="${a.state}">
              <span class="vx-cmd-num mono-num">${String(i + 1).padStart(2, '0')}</span>
              <div class="vx-cmd-main">
                <div class="vx-cmd-title">${a.title}</div>
                <div class="vx-cmd-sub">${rowSubtitle(a, a.state) || (a.state === 'PENDING' ? 'Scheduled' : '—')}</div>
              </div>
              <button class="vx-cmd-key" data-act="complete" data-id="${a.id}" aria-label="Complete ${a.title}">
                ${icon('check', 15)}
              </button>
            </div>`).join('')}
        </div>

        ${done.length ? `
          <div class="vx-section">Done<em>${done.length}</em></div>
          <div class="vx-cmd-list vx-cmd-list--muted">
            ${done.map(a => `
              <div class="vx-cmd-row" data-state="COMPLETED">
                <span class="vx-cmd-num mono-num">✓</span>
                <div class="vx-cmd-main">
                  <div class="vx-cmd-title">${a.title}</div>
                  <div class="vx-cmd-sub">${rowSubtitle(a, 'COMPLETED') || 'Done'}</div>
                </div>
                <button class="vx-cmd-key" data-act="undo" data-id="${a.id}" aria-label="Undo ${a.title}">
                  ${icon('clockwise', 15)}
                </button>
              </div>`).join('')}
          </div>` : ''}

        ${skipped.length || missed.length ? `
          <div class="vx-section">Not done<em>${skipped.length + missed.length}</em></div>
          <div class="vx-cmd-list vx-cmd-list--muted">
            ${[...missed, ...skipped].map(a => `
              <div class="vx-cmd-row" data-state="${a.state}">
                <span class="vx-cmd-num mono-num">—</span>
                <div class="vx-cmd-main">
                  <div class="vx-cmd-title">${a.title}</div>
                  <div class="vx-cmd-sub">${rowSubtitle(a, a.state) || (a.state === 'PENDING' ? 'Scheduled' : '—')}</div>
                </div>
                <button class="vx-cmd-key" data-act="undo" data-id="${a.id}" aria-label="Reset ${a.title}">
                  ${icon('clockwise', 15)}
                </button>
              </div>`).join('')}
          </div>` : ''}
      </div>`}
  </div>`;
};
