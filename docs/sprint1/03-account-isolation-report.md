# Row-level account isolation — status, migration plan, blast radius

Branch `arena/cf5b18be-executing` · tip `768dbfb` · version **1.0.0.3 / 19** · Room **v10**.

---

## 0. Read this first — what is and is not done

| Change | Status |
| --- | --- |
| **1** Room v9 → v10, `accountId` on all 36 tables, index, non-destructive migration | **Done** (schema half) |
| **1** "every query strictly filters by the current accountId" | **NOT done** — see §3 for measured cost |
| **2** First-login import prompt for `UNCLAIMED_LOCAL` rows | **Not done** (decision store exists in `AccountWorkspace`, no UI yet) |
| **3** Backup/restore mapping restored rows to the current account | **Not done** (blocked on §3; restore currently writes rows with the sentinel) |
| **4** Logout verification | **Partly done** (previous commit: full teardown + hard navigation gate); widget/worker privacy state not verified on device |
| **5** Compile + debug APK | **Done** — debug APK workflow, see §5 |

I am not going to describe this as "account isolation complete". The column exists and every existing
record is preserved and clearly marked as unclaimed; **no query filters on it yet**, so isolation is
*not* enforced by this change.

---

## 1. Migration plan (implemented)

**Version:** `CURRENT_VERSION = 9 → 10`. No `fallbackToDestructiveMigration()`.

**Per table (36 tables, list in `DatabaseMigrations.ACCOUNT_SCOPED_TABLES`):**

```sql
ALTER TABLE `<table>` ADD COLUMN `accountId` TEXT NOT NULL DEFAULT 'UNCLAIMED_LOCAL';
CREATE INDEX IF NOT EXISTS `index_<table>_accountId` ON `<table>` (`accountId`);
```

**Properties**

| Property | How |
| --- | --- |
| No rows lost | `ALTER TABLE ADD COLUMN` only; no table is dropped, renamed or recreated |
| No silent ownership assignment | every legacy row keeps `UNCLAIMED_LOCAL`, never the first account to sign in |
| Re-runnable / crash-safe | column added only when `PRAGMA table_info` does not already list it; `CREATE INDEX IF NOT EXISTS` |
| Surveyable | `ACCOUNT_SCOPED_TABLES` is the single list that both the migration and (later) the DAO tests use |
| Recoverable | before Room opens an older database file, `<db>.pre_v10_snapshot` (+ `-wal`) is written once, so a failed migration never costs records |
| Entity model | all 36 entities carry `@ColumnInfo(defaultValue = "UNCLAIMED_LOCAL") val accountId: String = UNCLAIMED_ACCOUNT_ID` and `Index(value = ["accountId"])` |

**Rollback:** an app downgrade cannot reverse a Room upgrade (Room refuses to open a newer schema).
Rollback therefore means: keep the snapshot file, or install the previous APK with data cleared.
This is why the migration is additive and why `.debug` (separate package + storage) is the right
place to test it first.

---

## 2. Files modified

```
app/src/main/java/in/evorez/executing/data/db/Entities.kt            (36 entities: accountId + index, sentinel constant)
app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt  (MIGRATION_9_10 + ACCOUNT_SCOPED_TABLES)
app/src/main/java/in/evorez/executing/data/db/ExecutingDatabase.kt   (CURRENT_VERSION = 10, pre-upgrade snapshot)
.github/workflows/build-debug-apk.yml                                (new, additive)
docs/sprint1/03-account-isolation-report.md                          (this file)
```

Not touched: DAOs, repositories, backup/restore, UI, theme, Premium.

---

## 3. Why query filtering is not in this commit (measured)

| Metric | Count |
| --- | --- |
| Room tables | 36 |
| `@Query` methods | **178** |
| `@Insert/@Update/@Delete/@Upsert` methods | 75 |
| DAO call sites across the app | **361** |

Making the column *load-bearing* means, for every one of the 178 queries: add an `accountId`
parameter and a `WHERE accountId = :accountId` clause; for every insert/update: stamp the row; and at
all 361 call sites: thread the active account through repositories, workers, widget providers,
notification handlers and `ExecutingViewModel`. Every one of those edits is data-path code that can
silently leak or hide records if a single clause is missed — and this environment has **no device and
no emulator**, so nothing beyond compilation could be proven.

There is also a concrete correctness trap: with the column present but queries unfiltered, stamping
new rows with a real account id would make *nothing* change visually today and would quietly become a
cross-account leak the moment a second account touches the same database file.

Two viable paths, and I need your decision before writing 178 query rewrites:

- **A — finish row-level scoping** (what this prompt asks for): staged per domain (habits → tasks →
  journal → trackers → focus → rewards/library/diary…), each stage adding the parameter, the clause,
  a repository seam that supplies the active account, and a test that asserts a foreign-account row is
  never returned. Roughly a week of careful work with device testing between stages.
- **B — file-per-account isolation** (already 80% built as `AccountWorkspace`): one database file per
  Google account, so *no* query can ever see another account's rows regardless of SQL. Needs the
  workspace to be bound at sign-in and locked at sign-out, plus a startup discovery step so
  post-login restore is not skipped.

B is far smaller and stronger per line changed; A is what you specified. The column added today is
required by both (B keeps using it for the sentinel/import flow), so it is not wasted work.

---

## 4. Legacy import (design ready, not implemented)

`AccountWorkspace` already stores a per-account decision (`ADOPT` / `SEPARATE`) and refuses unknown
values. The remaining work for Change 2 is UI + the data operation:

1. On first successful login, if `SELECT 1 FROM <table> WHERE accountId = 'UNCLAIMED_LOCAL' LIMIT 1`
   matches in any of the 36 tables → show a one-time dialog.
2. Accept → `UPDATE <table> SET accountId = :current WHERE accountId = 'UNCLAIMED_LOCAL'` for all 36
   tables inside one `withTransaction`.
3. Decline → nothing is written; the sentinel rows stay hidden from every account and are never
   reachable again until an explicit import is offered.

Until §3 lands, this dialog would be cosmetic — the rows are visible regardless of the sentinel —
which is another reason not to ship it separately.

---

## 5. Build verification & debug APK

| Check | Result |
| --- | --- |
| CI run `51613235245` on `768dbfb` — KSP, compile debug+release+unitTest+androidTest sources, `lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest` | **success** |
| Debug APK `assemble_debug` | **success** — artifact `executing-debug-apk`, 35 MB, `in.evorez.executing.debug`, debug-signed, verified via `aapt2 badging` |

Download: **Actions → Debug APK (in.evorez.executing.debug) → run `51608785567` → artifact
`executing-debug-apk`**
→ https://github.com/evorez/Executing/actions/runs/51608785567/artifacts

Three tests pinned the previous schema contract and failed first (`P1b1004` version+count,
`Phase7` migration chain, `P1b101a` opened-database version). All three were updated to the v10
contract and now additionally assert that `ACCOUNT_SCOPED_TABLES` covers all 36 tables — so a future
table cannot silently escape scoping.

---

## 6. Physical-device checklist

Preparation: install the debug APK, keep the official app installed (they coexist).

1. **Migration (fresh install of debug):** open, sign in, create 2 habits + 1 task → kill and reopen →
   records still there.
2. **Migration (upgrade path):** on the *official* app create data first, then install the matching
   debug build sign-in with the same account **only if** you are comfortable; otherwise verify on the
   debug app by clearing data first and re-adding. Expect no crash on open; if the app fails to open,
   check `adb logcat | grep -i "Room\|Migration"` and look for `<db>.pre_v10_snapshot` in
   `adb shell run-as in.evorez.executing.debug ls databases/`.
3. **Logout wipe:** Sign Out → must land on Google sign-in; press Back repeatedly → must not reach any
   app screen; reopen the app → still signed out.
4. **Second account:** sign in with account B → confirm zero records from account A are visible
   (**expected to FAIL until §3 is finished — this is the honest current state; report what you see**).
5. **Backup/restore after migration:** manual “Backup now” → creates a snapshot; restore it on a clean
   debug install → all record counts match the pre-backup preview.

---

## 7. Unclear / decisions needed

1. **A or B** in §3 — this is the blocking question.
2. **Does `UNCLAIMED_LOCAL` data belong to the device or to the first account?** The brief says both
   "import into this account" and "never blindly assign". My reading: prompt on first login, default
   to *not* importing, never re-prompt after a decline. Confirm.
3. Backup payloads now include `accountId` (defaulted field, so old backups still decode). Restore
   will stamp the *current* account once §4 lands. Confirm you want `accountId` stripped from the
   export instead, so a backup can never carry foreign ownership.
