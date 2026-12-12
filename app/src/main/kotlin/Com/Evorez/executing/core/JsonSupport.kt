package Com.Evorez.executing.core

import kotlinx.serialization.json.Json

/** One deterministic JSON configuration for preferences blobs and full backups. */
val LedgerJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}
