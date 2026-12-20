# PHASE P1-B10.0.5 — Progress Checklist (Batches A–G)

Branch: `arena/bce92a81-executing` (`versionName = "1.0.0.3"`, `versionCode = 19`).

- [x] **Pre-Edit Safety**: Recoverable checkpoint `/tmp/pre-p1-b10-0-5-checkpoint.tar.gz` verified
- [x] **BATCH A — Architecture Audit, Data Models, Room v5 Migration, Encryption & Backup**
  - [x] Audit Room entities, DAOs, migrations, Repository, ViewModel, Preferences, BackupManager, SelectiveFieldProtector, SmartPaste, Widgets, FocusTileService, Manifest, 6 Editions
  - [x] Add `InboxItemEntity`, `TimetableBatchEntity`, `TimetableEntryEntity`, `TimetableOccurrenceOverrideEntity`, TypeConverters, `InboxDao`, `TimetableDao`, `MIGRATION_4_5` (`CURRENT_VERSION = 5`)
  - [x] Add PreferencesDataStore settings (opt-in Evening Inbox Review, quiet-hours awareness, Share/Quick Capture default destinations)
  - [x] Extend `SelectiveFieldProtector`, `SelectiveEncryptionMigrationCoordinator` (including `rollbackToPlaintextIfReadable`), and `BackupManager` (round-trip + backward compatibility + orphan timetable warnings + `timetable_tmp` cleanup)
  - [x] Add `ExecutingRepository` & `ExecutingViewModel` Inbox + Evening Review + Transactional Conversion + Undo + Timetable Import/Edit/Skip/Pause/Archive/Rollback methods
- [x] **BATCH B — Brain Dump Inbox UI, Evening Inbox Review & Conversions**
  - [x] Pure `InboxEngine` (sanitization, safe `http`/`https` URL extraction, duplicate detection, pin-sorted search/filtering, Evening Review & quiet-hours gating)
  - [x] Dedicated `InboxScreen` + `EveningInboxReviewPromptCard` accessible across all 6 editions (`SmartProductivityActionStrip` + `LocalPhase4Actions`)
  - [x] Pin/unpin, edit, delete + Undo, multi-select bulk actions, Today/Tomorrow/Pick Date Task conversion, Habit conversion (zero fake completions), dedicated Journal entry creation, full Undo reversal
  - [x] `ReminderScheduler` `TYPE_EVENING_INBOX` opt-in reminder respecting Quiet Hours and notification privacy
- [x] **BATCH C — Reusable Quick Capture, Android Share to Executing, Smart Multiline Upgrade, Widget, QS Tile & Shortcuts**
  - [x] Reusable `QuickCaptureSheet` (auto-classification, multiline split toggle, optional note, Save to Inbox vs Schedule Today)
  - [x] Exported `ShareReceiverActivity` (`ACTION_SEND` + `ACTION_SEND_MULTIPLE` for `text/plain`, sanitized payload, `FLAG_SECURE` + App Lock enforcement, destination selector)
  - [x] `SmartPasteSheet` upgraded with `SmartPasteImportAction.SAVE_TO_INBOX`
  - [x] `QuickInboxWidget` + `QuickInboxWidgetReceiver` (Glance home-screen widget with privacy/App Lock masking + `PlatformRefreshPolicy` integration)
  - [x] `InboxTileService` Quick Settings tile (`QUICK CAPTURE`) + static App Shortcuts (`res/xml/shortcuts.xml`)
- [x] **BATCH D — Offline Timetable Scanner, OCR Audit, Preprocessing & Spatial Parsing Engine**
  - [x] Document offline OCR dependency audit (`OfflineOcrFallbackProvider` returns honest `OCR_ENGINE_NOT_BUNDLED`, zero `INTERNET`, zero telemetry)
  - [x] `TimetableImageProcessor` (Photo Picker/SAF + zero-`CAMERA`-permission `TakePicture` via `FileProvider` `timetable_tmp/`, bounded downsampling, crop/rotation, auto-cleanup)
  - [x] Pure `TimetableParsingEngine` (`parseSpatialBlocks` for Days×Times & Times×Days grids + `parseTimetableText`, English/Hindi weekdays, 12h/24h without inventing AM/PM, break/lunch exclusion with manual restore metadata, uncertainty states)
- [x] **BATCH E — Timetable Review UI & Semester Recurring Schedule Integration**
  - [x] 2-view `TimetableImportScreen` (Source/Crop/Paste -> Editable Class Review with batch date bounds, conflict detection, excluded slot restore)
  - [x] `CalendarScreen` Timetable integration + `TimetableScheduleResolver` (skip date, edit single vs future split, pause/archive/delete batch, `TYPE_TIMETABLE_CLASS` notifications, zero score/rank/streak/Top-3 pollution)
- [x] **BATCH F — 6-Edition Parity, Accessibility & Free-For-All Audit**
  - [x] `SmartProductivityActionStrip` wired across Classic, Aura, Mochi, Lumina, Neon, and Vertex; zero paid/premium restrictions
- [ ] **BATCH G — Comprehensive Tests, CI Verification & Final Report**
  - [x] Added `P1b1005SmartProductivityTest.kt` & `P1b1005TimetableAndSecurityTest.kt` + updated Room v5 baseline assertions
  - [ ] Verify GitHub Actions CI (`H3-Combined-Report` & `Offline-Release-Validation`) green across unit/Robolectric/security/lint/APK checks
  - [ ] Deliver final classified report
