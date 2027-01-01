/* ==========================================================================
   EXECUTING — Design Studio navigation surfaces (three original approaches)
   Each concept states which navigation approach it uses. All three keep the
   five existing destinations (Today, Habits, Tasks, Stats, Focus) and differ
   structurally:
     A  glass  — compact floating optical-glass dock, indicator pill
     B  dock   — adaptive dock: expands contextually, separate quick-add
     C  rail   — integrated minimal bar with a restrained travelling indicator
   ========================================================================== */

let StudioNavStyle = 'glass';

const NAV_DESTINATIONS = [
  { id: 'today', label: 'Today', icon: 'today' },
  { id: 'habits', label: 'Habits', icon: 'habits' },
  { id: 'tasks', label: 'Tasks', icon: 'tasks' },
  { id: 'stats', label: 'Stats', icon: 'stats' },
  { id: 'focus', label: 'Focus', icon: 'focus' },
];

/* --- A — compact floating optical-glass dock ----------------------------- */
function navGlass(variant, active, showLabels, opts = {}) {
  const items = NAV_DESTINATIONS.map(d => `
    <button class="nv-item ${active === d.id ? 'is-active' : ''}" data-act="nav" data-dest="${d.id}"
      aria-label="${d.label}" aria-current="${active === d.id ? 'page' : 'false'}">
      ${icon(d.icon, 22)}
      <span class="nv-label">${d.label}</span>
    </button>`).join('');
  return `
  <nav class="nv nv--glass ${showLabels ? 'nv--labels' : ''}" aria-label="Primary">
    <div class="nv-glass">
      <span class="nv-lens" style="transform: translateX(calc(${NAV_DESTINATIONS.findIndex(d => d.id === active)} * 100%))"></span>
      ${items}
    </div>
  </nav>`;
}

/* --- B — adaptive floating dock + separate quick-add --------------------- */
function navDock(variant, active, showLabels) {
  const items = NAV_DESTINATIONS.map(d => `
    <button class="nv-item ${active === d.id ? 'is-active' : ''}" data-act="nav" data-dest="${d.id}"
      aria-label="${d.label}" aria-current="${active === d.id ? 'page' : 'false'}">
      ${icon(d.icon, 21)}
      <span class="nv-label">${d.label}</span>
    </button>`).join('');
  return `
  <nav class="nv nv--dock ${showLabels ? 'nv--labels' : ''}" aria-label="Primary">
    <div class="nv-dock">
      <div class="nv-dock-items">${items}</div>
    </div>
    <button class="nv-fab" data-act="quickadd" aria-label="Quick capture">${icon('plus', 24)}</button>
  </nav>`;
}

/* --- C — integrated minimal bar, restrained travelling indicator --------- */
function navRail(variant, active, showLabels) {
  const idx = NAV_DESTINATIONS.findIndex(d => d.id === active);
  const items = NAV_DESTINATIONS.map(d => `
    <button class="nv-item ${active === d.id ? 'is-active' : ''}" data-act="nav" data-dest="${d.id}"
      aria-label="${d.label}" aria-current="${active === d.id ? 'page' : 'false'}">
      ${icon(d.icon, 22)}
      <span class="nv-label">${d.label}</span>
    </button>`).join('');
  return `
  <nav class="nv nv--rail ${showLabels ? 'nv--labels' : ''}" aria-label="Primary">
    <div class="nv-rail">
      <span class="nv-rail-mark" style="transform: translateX(calc(${idx} * 100%))"></span>
      ${items}
    </div>
  </nav>`;
}

/* --- dispatcher: returns the markup for the requested approach ----------- */
function navSurface(styleName, variant, active, showLabels) {
  if (styleName === 'dock') return navDock(variant, active, showLabels);
  if (styleName === 'rail') return navRail(variant, active, showLabels);
  return navGlass(variant, active, showLabels);
}
