/* ==========================================================================
   EXECUTING — Design Studio fixtures + domain calculations
   One deterministic dataset shared by every concept. No random values, no
   invented statistics: every number is derived from the fixture below.
   Reference date: Friday, 15 January 2027. Reference clock: 10:24.
   ========================================================================== */

const REF_DATE = '2027-01-15';
const REF_NOW_MIN = 10 * 60 + 24; // 10:24

/* The seven canonical activities named in the brief.
   Ordered by scheduled start time. `state` values follow the production
   HabitDayState enum (COMPLETED, PARTIALLY_COMPLETED, PENDING, MISSED,
   INTENTIONALLY_SKIPPED). */
const BASE_ACTIVITIES = [
  { id: 'workout',   title: 'Morning Workout',       time: '06:30', type: 'duration',  target: 30, logged: 30,  unit: 'min',   icon: 'dumbbell', state: 'COMPLETED',             streak: 12 },
  { id: 'recall',    title: 'Active Recall Session', time: '09:00', type: 'duration',  target: 25, logged: 25,  unit: 'min',   icon: 'cards',    state: 'COMPLETED',             streak: 6 },
  { id: 'project',   title: 'Complete Project',      time: '10:00', type: 'duration',  target: 60, logged: 0,   unit: 'min',   icon: 'laptop',   state: 'PENDING',               streak: 3 },
  { id: 'review',    title: 'Review Lecture Notes',  time: '11:00', type: 'duration',  target: 20, logged: 0,   unit: 'min',   icon: 'notes',    state: 'PENDING',               streak: 6 },
  { id: 'textbooks', title: 'Read Textbooks',        time: '12:00', type: 'numerical', target: 24, logged: 0,   unit: 'pages', icon: 'book',     state: 'INTENTIONALLY_SKIPPED', streak: 4 },
  { id: 'hydration', title: 'Daily Hydration',       time: '14:00', type: 'numerical', target: 2,  logged: 1.2, unit: 'L',     icon: 'drop',     state: 'PARTIALLY_COMPLETED',   streak: 21 },
  { id: 'reflect',   title: 'Evening Reflection',    time: '21:00', type: 'boolean',   target: 1,  logged: 0,   unit: '',      icon: 'moon',     state: 'PENDING',               streak: 4 },
];

/* Extra activities used by the "heavy" dataset only. */
const HEAVY_EXTRAS = [
  { id: 'deepwork', title: 'Deep Work Block',  time: '08:00', type: 'duration',  target: 90, logged: 90, unit: 'min',  icon: 'target', state: 'COMPLETED', streak: 8 },
  { id: 'walk',     title: 'Walk 6000 Steps',  time: '13:00', type: 'numerical', target: 6,  logged: 3.2, unit: 'km',  icon: 'walk',   state: 'PARTIALLY_COMPLETED', streak: 5 },
  { id: 'meal',     title: 'Meal Prep',        time: '16:00', type: 'boolean',   target: 1,  logged: 0,  unit: '',     icon: 'bowl',   state: 'PENDING', streak: 2 },
  { id: 'journal',  title: 'Journal Entry',    time: '20:00', type: 'duration',  target: 10, logged: 0,  unit: 'min',  icon: 'pen',    state: 'PENDING', streak: 7 },
];

function clone(list) { return list.map(a => ({ ...a })); }

/* --------------------------------------------------------------------------
   Datasets. `typical` is the canonical one named in the brief.
   -------------------------------------------------------------------------- */
const DATASETS = {
  typical: {
    label: 'Typical',
    activities: clone(BASE_ACTIVITIES),
  },
  empty: {
    label: 'Empty account',
    activities: [],
  },
  heavy: {
    label: 'Heavy day',
    activities: clone(HEAVY_EXTRAS).concat(clone(BASE_ACTIVITIES))
      .sort((a, b) => a.time.localeCompare(b.time)),
  },
  allDone: {
    label: 'All complete',
    activities: clone(BASE_ACTIVITIES).map(a => ({
      ...a,
      state: 'COMPLETED',
      logged: a.target,
    })),
  },
  overdue: {
    label: 'Overdue',
    activities: clone(BASE_ACTIVITIES).map(a => {
      if (a.time === '10:00' || a.time === '11:00' || a.time === '12:00') {
        return { ...a, state: 'MISSED', logged: 0 };
      }
      return a;
    }),
  },
};

/* --------------------------------------------------------------------------
   History: seven days ending on the reference date. Deterministic so the
   same week always renders identically. Used by the week strip, the VERTEX
   map and any streak/rate figure — never invented.
   -------------------------------------------------------------------------- */
function seed(str) {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0) / 4294967295;
}

function historyForActivities(activities) {
  const days = [];
  for (let d = 6; d >= 0; d--) {
    const date = new Date(REF_DATE + 'T00:00:00');
    date.setDate(date.getDate() - d);
    const iso = date.toISOString().slice(0, 10);
    const cells = activities.map(a => {
      if (d === 0) return { id: a.id, state: a.state, scheduled: true };
      const r = seed(a.id + iso);
      /* The production schedule engine does not run every habit every day.
         A habit that was never scheduled on a past day has no log at all, so
         the map must render it as "none" rather than as a missed day --
         otherwise a 5-day-a-week habit looks like it failed every weekend. */
      const scheduled = r >= 0.07;            // ~93% of habit-days are scheduled
      if (!scheduled) return { id: a.id, state: 'NOT_SCHEDULED', scheduled: false };
      const s2 = seed(iso + '|' + a.id);
      if (s2 < 0.76) return { id: a.id, state: 'COMPLETED', scheduled: true };
      if (s2 < 0.86) return { id: a.id, state: 'INTENTIONALLY_SKIPPED', scheduled: true };
      if (s2 < 0.97) return { id: a.id, state: 'MISSED', scheduled: true };
      return { id: a.id, state: 'PENDING', scheduled: true };
    });
    days.push({ iso, date, cells });
  }
  return days;
}

/* --------------------------------------------------------------------------
   Domain rules — mirrors ExecutionStatsCalculator.summarizeDay():
     COMPLETED          -> scheduled++, completed++
     PARTIALLY_COMPLETED-> scheduled++, earned += progress (clamped 0.1..0.99)
     MISSED             -> scheduled++
     PENDING            -> scheduled++  (pending counts as scheduled)
     INTENTIONALLY_SKIPPED -> skipped++, NOT scheduled
     NOT_SCHEDULED      -> ignored
   This is why the CLASSIC "2 of 6" is correct and a "2 of 7" is wrong:
   the skipped activity is excluded from the denominator.
   -------------------------------------------------------------------------- */
function computeDay(activities) {
  let scheduled = 0, completed = 0, skipped = 0, earned = 0;
  for (const a of activities) {
    switch (a.state) {
      case 'COMPLETED':
        scheduled++; completed++; earned += 1;
        break;
      case 'PARTIALLY_COMPLETED': {
        scheduled++;
        const p = a.target > 0 ? a.logged / a.target : 0;
        earned += Math.min(0.99, Math.max(0.1, p));
        break;
      }
      case 'MISSED':
        scheduled++;
        break;
      case 'PENDING':
        scheduled++;
        break;
      case 'INTENTIONALLY_SKIPPED':
        skipped++;
        break;
      default:
        break;
    }
  }
  const pct = scheduled === 0 ? null : Math.round((earned * 100) / scheduled);
  return { scheduled, completed, skipped, earned, pct };
}

function weekRate(history) {
  let sched = 0, earned = 0;
  for (const d of history) {
    for (const c of d.cells) {
      if (c.state === 'COMPLETED') { sched++; earned++; }
      else if (c.state === 'PARTIALLY_COMPLETED') { sched++; earned += 0.6; }
      else if (c.state === 'MISSED' || c.state === 'PENDING') { sched++; }
      // INTENTIONALLY_SKIPPED and NOT_SCHEDULED are not scheduled
    }
  }
  return { scheduled: sched, rate: sched === 0 ? null : Math.round((earned * 100) / sched) };
}

function longestStreak(activities) {
  return activities.reduce((m, a) => Math.max(m, a.streak || 0), 0);
}

/* Longest active streak over the whole fixture *is* real data, so a streak
   figure is legitimate; a "rate vs last week" is not available, so the
   prototypes show the week rate derived from the history instead. */

function formatMinutes(m) {
  const h = Math.floor(m / 60), mm = m % 60;
  if (h === 0) return `${mm} min`;
  return mm === 0 ? `${h} h` : `${h} h ${mm} min`;
}

function timeToMinutes(t) {
  const [h, m] = t.split(':').map(Number);
  return h * 60 + m;
}

function minutesToTime(m) {
  const h = Math.floor(m / 60) % 24, mm = m % 60;
  return `${String(h).padStart(2, '0')}:${String(mm).padStart(2, '0')}`;
}

function fmt12(t) {
  const [h, m] = t.split(':').map(Number);
  const suffix = h >= 12 ? 'PM' : 'AM';
  const hh = h % 12 === 0 ? 12 : h % 12;
  return `${hh}:${String(m).padStart(2, '0')} ${suffix}`;
}

const WEEKDAY_NAMES = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const MONTH_NAMES = ['January', 'February', 'March', 'April', 'May', 'June', 'July',
  'August', 'September', 'October', 'November', 'December'];

function refDateObj() { return new Date(REF_DATE + 'T00:00:00'); }
