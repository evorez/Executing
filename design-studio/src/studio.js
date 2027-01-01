/* ==========================================================================
   EXECUTING — Design Studio chrome controls
   Everything this file builds is design-tool UI, never part of the simulated
   app. It sits behind `.studio-*` class names and the `data-studio` attribute
   so the app's interaction handler leaves it alone.
   ========================================================================== */

const STUDIO_UI = [
  {
    label: 'Edition', key: 'variant', options: [
      { v: 'classic', t: 'Classic' }, { v: 'vertex', t: 'Vertex' },
      { v: 'neon', t: 'Neon' }, { v: 'aura', t: 'Aura' },
    ],
  },
  {
    label: 'Concept', key: 'concept', options: [
      { v: 'A', t: 'A' }, { v: 'B', t: 'B' }, { v: 'C', t: 'C' },
    ],
  },
  {
    label: 'Appearance', key: 'mode', options: [
      { v: 'light', t: 'Light' }, { v: 'dark', t: 'Dark' },
    ],
  },
  {
    label: 'Dataset', key: 'dataset', options: [
      { v: 'typical', t: 'Typical' }, { v: 'empty', t: 'Empty' },
      { v: 'heavy', t: 'Heavy' }, { v: 'allDone', t: 'All done' },
      { v: 'overdue', t: 'Overdue' },
    ],
  },
  {
    label: 'Navigation', key: 'nav', options: [
      { v: 'glass', t: 'Glass dock' }, { v: 'dock', t: 'Adaptive' },
      { v: 'rail', t: 'Rail' },
    ],
  },
  {
    label: 'Viewport', key: 'viewport', options: [
      { v: '360', t: '360 dp' }, { v: '390', t: '390 dp' }, { v: '412', t: '412 dp' },
    ],
  },
];

function buildStudio() {
  const panel = document.getElementById('studio-panel');
  panel.innerHTML = `
    <div class="studio-panel-handle" data-studio="1" id="panel-handle">Controls</div>
    ${STUDIO_UI.map(g => `
      <div class="studio-group">
        <div class="studio-label">${g.label}<span id="val-${g.key}"></span></div>
        <div class="seg ${g.options.length <= 2 ? 'seg--2' : g.options.length === 3 ? 'seg--3' : 'seg--4'}">
          ${g.options.map(o => `<button type="button" data-studio="1" data-set="${g.key}" data-value="${o.v}" aria-pressed="false">${o.t}</button>`).join('')}
        </div>
      </div>`).join('')}

    <div class="studio-group">
      <div class="studio-label">Actions</div>
      <div class="dotrow">
        <button class="chipbtn" data-studio="1" data-action="fullscreen">${icon('expand', 15)} Fullscreen</button>
        <button class="chipbtn" data-studio="1" data-action="labels">Labels</button>
        <button class="chipbtn" data-studio="1" data-action="favorite">☆ Favourite</button>
      </div>
      <div class="dotrow" style="margin-top:6px">
        <button class="chipbtn" data-studio="1" data-action="compare">Show current app</button>
        <button class="chipbtn" data-studio="1" data-action="reduced">Reduced motion</button>
      </div>
      <div class="dotrow" style="margin-top:6px">
        <button class="chipbtn" data-studio="1" data-action="reset">${icon('clockwise', 14)} Reset prototype</button>
        <button class="chipbtn" data-studio="1" data-action="next">Next concept →</button>
      </div>
    </div>
    <p class="studio-note">
      Prototype — not an Android render. Interactions are live: tap a row to expand it,
      tap the circle to complete, use the plus for quick capture, and switch destinations
      with the bottom navigation. <span class="studio-kbd">F</span> fullscreen.
    </p>`;

  panel.querySelectorAll('[data-studio][data-set]').forEach(btn => {
    btn.addEventListener('click', () => {
      const key = btn.dataset.set, value = btn.dataset.value;
      if (key === 'variant' || key === 'concept') {
        STUDIO[key] = value;
        STUDIO.nav = CONCEPT_DEFAULT_NAV[STUDIO.variant] || 'glass';
        STUDIO.expanded = {};
        STUDIO.selectedDay = 6;
        STUDIO.activeDest = 'today';
      } else {
        STUDIO[key] = value;
      }
      if (key === 'dataset') {
        STUDIO.overrides = {};
        STUDIO.added = [];
        STUDIO.expanded = {};
      }
      STUDIO.sheetOpen = false;
      render();
    });
  });

  panel.querySelectorAll('[data-studio][data-action]').forEach(btn => {
    btn.addEventListener('click', () => {
      switch (btn.dataset.action) {
        case 'fullscreen': toggleFullscreen(); break;
        case 'labels': STUDIO.labels = !STUDIO.labels; render(); break;
        case 'favorite': {
          const k = STUDIO.variant + '/' + STUDIO.concept;
          if (STUDIO.favorites[k]) delete STUDIO.favorites[k]; else STUDIO.favorites[k] = true;
          render();
          break;
        }
        case 'compare': STUDIO.compareOriginal = !STUDIO.compareOriginal; render(); break;
        case 'reduced': STUDIO.reducedMotion = !STUDIO.reducedMotion; render(); break;
        case 'reset': resetPrototype(); break;
        case 'next': {
          const order = ['A', 'B', 'C'];
          STUDIO.concept = order[(order.indexOf(STUDIO.concept) + 1) % 3];
          STUDIO.expanded = {};
          STUDIO.activeDest = 'today';
          render();
          break;
        }
        default: break;
      }
    });
  });

  const handle = document.getElementById('panel-handle');
  handle.addEventListener('click', () => panel.classList.toggle('is-open'));

  const frame = document.getElementById('stage');
  frame.addEventListener('click', (e) => {
    const cap = e.target.closest('[data-studio="exitfs"]');
    if (cap) toggleFullscreen();
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'f' && !/input|textarea/i.test(document.activeElement.tagName)) toggleFullscreen();
  });
}

function toggleFullscreen() {
  STUDIO.fullscreen = !STUDIO.fullscreen;
  document.body.classList.toggle('is-fullscreen', STUDIO.fullscreen);
  if (STUDIO.fullscreen) document.getElementById('studio-panel').classList.remove('is-open');
  syncStudioUI();
}

function syncStudioUI() {
  document.querySelectorAll('[data-studio][data-set]').forEach(btn => {
    btn.setAttribute('aria-pressed', String(STUDIO[btn.dataset.set] === btn.dataset.value));
  });
  document.querySelectorAll('[data-studio][data-action]').forEach(btn => {
    const a = btn.dataset.action;
    if (a === 'labels') btn.setAttribute('aria-pressed', String(STUDIO.labels));
    if (a === 'compare') btn.setAttribute('aria-pressed', String(STUDIO.compareOriginal));
    if (a === 'reduced') btn.setAttribute('aria-pressed', String(STUDIO.reducedMotion));
    if (a === 'fullscreen') btn.setAttribute('aria-pressed', String(STUDIO.fullscreen));
    if (a === 'favorite') {
      const on = !!STUDIO.favorites[STUDIO.variant + '/' + STUDIO.concept];
      btn.setAttribute('aria-pressed', String(on));
      btn.innerHTML = (on ? '★' : '☆') + ' Favourite';
      btn.classList.toggle('studio-fav-on', on);
    }
  });

  const title = document.getElementById('frame-title');
  if (title) {
    title.textContent = `${VARIANT_META[STUDIO.variant].name} · ${CONCEPT_META[STUDIO.variant][STUDIO.concept].name}`;
  }
  const blurb = document.getElementById('frame-blurb');
  if (blurb) blurb.textContent = CONCEPT_META[STUDIO.variant][STUDIO.concept].blurb;

  const cmp = document.getElementById('compare-layer');
  if (cmp) cmp.classList.toggle('hide', !STUDIO.compareOriginal);

  const datasetLabel = document.getElementById('val-dataset');
  if (datasetLabel) datasetLabel.textContent = DATASETS[STUDIO.dataset].label;

  document.querySelectorAll('[data-studio="exitfs"]').forEach(b => b.classList.toggle('hide', !STUDIO.fullscreen));
}
