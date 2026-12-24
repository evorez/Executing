# Sprint 1 — Account Architecture, Data Safety & Free/Premium Separation

By **Evorez Labs** · branch `arena/cf5b18be-executing` · package `in.evorez.executing`

| Doc | Contents |
| --- | --- |
| [01_SOURCE_AUDIT](01_SOURCE_AUDIT.md) | What the repository really contains, the 1.0.0.3 discrepancy, checkpoint |
| [02_AUTHENTICATION_ARCHITECTURE](02_AUTHENTICATION_ARCHITECTURE.md) | States, invariants, startup flow |
| [03_LOGOUT_AND_SESSION](03_LOGOUT_AND_SESSION.md) | Single sign-out, ordered teardown, guarantees |
| [04_DATA_ISOLATION](04_DATA_ISOLATION.md) | Per-account database strategy, entry points |
| [05_LEGACY_MIGRATION](05_LEGACY_MIGRATION.md) | Non-destructive adoption matrix, rollback |
| [06_BACKUP](06_BACKUP.md) | Backup audit, new single status machine |
| [07_FREE_PREMIUM_MATRIX](07_FREE_PREMIUM_MATRIX.md) | Membership states, bypasses removed, matrix, open questions |
| [08_TEST_RESULTS](08_TEST_RESULTS.md) | Tests written vs. executed (nothing faked) |
| [09_OWNER_SETUP](09_OWNER_SETUP.md) | OAuth client ids, build variants, smoke test |
| [10_LIMITATIONS_AND_ROLLBACK](10_LIMITATIONS_AND_ROLLBACK.md) | Limitations, next steps, rollback |
| [11_ROADMAP_STATUS](11_ROADMAP_STATUS.md) | Requirement-by-requirement status |

**Headline:** Executing is now an account-based, offline-first app: Google Sign-In is mandatory,
exactly one account is active, every account owns a physically separate workspace, sign-out is a
complete and ordered teardown, and membership starts Free for everyone — including the owner.
