/* ==========================================================================
   EXECUTING — Design Studio icon set
   One original, uniform 24x24 stroke icon family (1.75 stroke, round caps).
   No emoji, no mixed metaphors. Rendered as inline SVG so it is crisp at
   every density and inherits `currentColor`.
   ========================================================================== */

const ICON_PATHS = {
  today: '<path d="M4 7.5h16M8 4v3M16 4v3"/><rect x="3.5" y="5.5" width="17" height="15" rx="3.2"/><path d="M8.5 13h3.2"/>',
  habits: '<path d="M4.5 12.5l2.6 2.6 5-5.2"/><path d="M13 12.5l2.6 2.6 4.2-4.4"/><path d="M4.5 18.5h15"/>',
  tasks: '<path d="M4.5 7h15M4.5 12h15M4.5 17h10"/><circle cx="19.5" cy="17" r="1.2"/>',
  stats: '<path d="M5 19V9.5M10 19V5M15 19v-7M20 19v-4"/>',
  focus: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3.2"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  back: '<path d="M14.5 6l-6 6 6 6"/>',
  next: '<path d="M9.5 6l6 6-6 6"/>',
  chevronDown: '<path d="M6 9.5l6 6 6-6"/>',
  chevronRight: '<path d="M9.5 6l6 6-6 6"/>',
  check: '<path d="M5.5 12.5l4 4 9-9.5"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  clockwise: '<path d="M4.5 12a7.5 7.5 0 101.9-5"/><path d="M4.5 5v3.5H8"/>',
  skip: '<path d="M6 6l6 6-6 6M13 6l6 6-6 6"/>',
  play: '<path d="M8.5 6.2l9.5 5.8-9.5 5.8z"/>',
  pause: '<path d="M9 6.5v11M15 6.5v11"/>',
  stop: '<rect x="7" y="7" width="10" height="10" rx="2"/>',
  command: '<path d="M9 7a2 2 0 10-2 2h10a2 2 0 10-2-2v10a2 2 0 102-2H7a2 2 0 102 2z"/>',
  search: '<circle cx="11" cy="11" r="6"/><path d="M15.5 15.5L20 20"/>',
  sun: '<circle cx="12" cy="12" r="4.2"/><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M18.4 5.6L17 7M7 17l-1.4 1.4"/>',
  moon: '<path d="M19 14.5A8 8 0 019.5 5a8 8 0 109.5 9.5z"/>',
  sunrise: '<path d="M3 18h18M7 18a5 5 0 0110 0"/><path d="M12 5v3M5.2 9.2l1.6 1.6M18.8 9.2l-1.6 1.6"/>',
  sunset: '<path d="M3 18h18M7 18a5 5 0 0110 0"/><path d="M12 11V8M5.2 9.4l1.6 1.6M18.8 9.4l-1.6 1.6"/>',
  dumbbell: '<path d="M4 9v6M7 7v10M17 7v10M20 9v6M7 12h10"/>',
  cards: '<rect x="4" y="6.5" width="12.5" height="11" rx="2.4"/><path d="M8 4.5h9.5A2 2 0 0119.5 6.5v8"/>',
  notes: '<path d="M6.5 4.5h11v15h-11z"/><path d="M9.5 9h5M9.5 12.5h5M9.5 16h3"/>',
  book: '<path d="M5 5.5h5.2a2 2 0 012 2v11a1.6 1.6 0 00-1.6-1.6H5z"/><path d="M19 5.5h-5.2a2 2 0 00-2 2v11a1.6 1.6 0 011.6-1.6H19z"/>',
  drop: '<path d="M12 3.8s5.2 5.4 5.2 9.4A5.2 5.2 0 0112 18.4a5.2 5.2 0 01-5.2-5.2c0-4 5.2-9.4 5.2-9.4z"/>',
  laptop: '<rect x="4.5" y="6" width="15" height="10" rx="2"/><path d="M2.5 19h19"/>',
  target: '<circle cx="12" cy="12" r="7.6"/><circle cx="12" cy="12" r="3.6"/><circle cx="12" cy="12" r="0.9"/>',
  walk: '<circle cx="12.6" cy="5.4" r="1.9"/><path d="M10 9.4l3.4 1.4 1.2 3.2 2.4 2.6M13.4 10.8l-2.6 3.4.6 4.8M10.8 14.2l-2.6 2"/>',
  bowl: '<path d="M4 11.5h16a8 8 0 01-8 7.5 8 8 0 01-8-7.5z"/><path d="M9 8.2c0-1.4 1.4-1.4 1.4-2.7M13.4 8.2c0-1.4 1.4-1.4 1.4-2.7"/>',
  pen: '<path d="M5 19l1-4 8.6-8.6a2.2 2.2 0 013.1 3.1L9 18.1z"/><path d="M13.4 7.6l2.9 2.9"/>',
  camera: '<rect x="3.5" y="7" width="17" height="12.5" rx="3"/><circle cx="12" cy="13.2" r="3.4"/><path d="M9 7l1.2-2h3.6L15 7"/>',
  timer: '<circle cx="12" cy="13.2" r="7.2"/><path d="M12 9.5v3.9l2.4 1.6M9.5 3.5h5"/>',
  list: '<path d="M8 6.5h11M8 12h11M8 17.5h11"/><circle cx="4.4" cy="6.5" r="1.1"/><circle cx="4.4" cy="12" r="1.1"/><circle cx="4.4" cy="17.5" r="1.1"/>',
  flame: '<path d="M12 3.5c.6 3.2 4.4 4.6 4.4 8.6A4.6 4.6 0 0112 17a4.6 4.6 0 01-4.4-4.9C7.6 8.6 11 8 12 3.5z"/><path d="M12 13.4c.9.9.9 2.3 0 3.2-.9-.9-.9-2.3 0-3.2z"/>',
  layers: '<path d="M12 4l8 4-8 4-8-4z"/><path d="M4 12l8 4 8-4M4 16l8 4 8-4"/>',
  expand: '<path d="M9 4.5H4.5V9M15 4.5h4.5V9M9 19.5H4.5V15M15 19.5h4.5V15"/>',
  collapse: '<path d="M4.5 9H9V4.5M19.5 9H15V4.5M4.5 15H9v4.5M19.5 15H15v4.5"/>',
};

function icon(name, size = 22, cls = '') {
  const p = ICON_PATHS[name] || ICON_PATHS.tasks;
  return `<svg class="ic ${cls}" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none"
    stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"
    aria-hidden="true">${p}</svg>`;
}

/* Definition list for the sprite sheet used by the overview render. */
function iconSprite() {
  const defs = Object.entries(ICON_PATHS).map(([k, v]) => `<g id="i-${k}">${v}</g>`).join('');
  return `<svg xmlns="http://www.w3.org/2000/svg" style="display:none"><defs>${defs}</defs></svg>`;
}
