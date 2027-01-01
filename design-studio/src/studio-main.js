/* ==========================================================================
   EXECUTING — Design Studio bootstrap
   ========================================================================== */

function bootStudio() {
  buildStudio();
  bindInteractions();
  StudioNavStyle = STUDIO.nav;
  render();
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootStudio);
} else {
  bootStudio();
}
