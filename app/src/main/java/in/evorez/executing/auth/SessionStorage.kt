package `in`.evorez.executing.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.executingSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "executing_session"
)

/**
 * Persisted, non-secret session record. Contains identity metadata only — never tokens.
 * Kept in its own DataStore file so that clearing a session can never touch user content.
 */
interface SessionStorage {
    suspend fun read(): AccountSession?
    suspend fun write(session: AccountSession)
    suspend fun clear()

    /** Legacy-workspace adoption decision recorded per account. */
    suspend fun readLegacyAdoptionChoice(accountId: String): LegacyAdoptionChoice?
    suspend fun writeLegacyAdoptionChoice(accountId: String, choice: LegacyAdoptionChoice)
}

/** User decision about pre-account ("guest era") local data. */
enum class LegacyAdoptionChoice {
    /** Copy the legacy workspace into this account, keeping the original file as a snapshot. */
    ADOPT,

    /** Leave the legacy workspace untouched and start this account with an empty workspace. */
    KEEP_SEPARATE;

    companion object {
        fun fromStored(value: String?): LegacyAdoptionChoice? = entries.firstOrNull { it.name == value }
    }
}

class DataStoreSessionStorage(context: Context) : SessionStorage {

    private val dataStore = context.applicationContext.executingSessionDataStore

    override suspend fun read(): AccountSession? {
        val preferences = dataStore.data.first()
        val accountId = preferences[KEY_ACCOUNT_ID]?.takeIf { it.isNotBlank() } ?: return null
        return AccountSession(
            accountId = accountId,
            email = preferences[KEY_EMAIL].orEmpty(),
            displayName = preferences[KEY_DISPLAY_NAME].orEmpty(),
            avatarUrl = preferences[KEY_AVATAR]?.takeIf { it.isNotBlank() },
            signedInAtMillis = preferences[KEY_SIGNED_IN_AT] ?: 0L,
            lastValidatedAtMillis = preferences[KEY_LAST_VALIDATED] ?: 0L
        )
    }

    override suspend fun write(session: AccountSession) {
        dataStore.edit { preferences ->
            preferences[KEY_ACCOUNT_ID] = session.accountId
            preferences[KEY_EMAIL] = session.email
            preferences[KEY_DISPLAY_NAME] = session.displayName
            preferences[KEY_SIGNED_IN_AT] = session.signedInAtMillis
            preferences[KEY_LAST_VALIDATED] = session.lastValidatedAtMillis
            val avatar = session.avatarUrl
            if (avatar.isNullOrBlank()) {
                preferences.remove(KEY_AVATAR)
            } else {
                preferences[KEY_AVATAR] = avatar
            }
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    override suspend fun readLegacyAdoptionChoice(accountId: String): LegacyAdoptionChoice? {
        val preferences = dataStore.data.first()
        return LegacyAdoptionChoice.fromStored(preferences[legacyAdoptionKey(accountId)])
    }

    override suspend fun writeLegacyAdoptionChoice(accountId: String, choice: LegacyAdoptionChoice) {
        dataStore.edit { preferences ->
            preferences[legacyAdoptionKey(accountId)] = choice.name
        }
    }

    private fun legacyAdoptionKey(accountId: String) = stringPreferencesKey("legacy_adoption_$accountId")

    private companion object {
        val KEY_ACCOUNT_ID = stringPreferencesKey("session_account_id")
        val KEY_EMAIL = stringPreferencesKey("session_email")
        val KEY_DISPLAY_NAME = stringPreferencesKey("session_display_name")
        val KEY_AVATAR = stringPreferencesKey("session_avatar_url")
        val KEY_SIGNED_IN_AT = longPreferencesKey("session_signed_in_at")
        val KEY_LAST_VALIDATED = longPreferencesKey("session_last_validated_at")
    }
}
