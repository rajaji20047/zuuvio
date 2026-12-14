package com.zuuvio.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zuuvio.app.model.AddonCatalogDef
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CustomCollection
import com.zuuvio.app.model.DownloadEntry
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.InstalledCsRepo
import com.zuuvio.app.model.InstalledNuvioRepo
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.NuvioBackupPayload
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.StremioManifest
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zuuvio_prefs")

class AppPreferencesRepository(
    private val context: Context,
    private val json: Json
) {
    private object Keys {
        val PROFILES = stringPreferencesKey("profiles_json")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ADDONS = stringPreferencesKey("addons_json")
        val SETTINGS = stringPreferencesKey("settings_json")
        val LIBRARIES_BY_PROFILE = stringPreferencesKey("libraries_by_profile_json")
        val CS_REPOS = stringPreferencesKey("cs_repos_json")
        val NUVIO_REPOS = stringPreferencesKey("nuvio_repos_json")
    }

    val profilesFlow: Flow<List<UserProfile>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PROFILES]
        if (raw.isNullOrBlank()) defaultProfiles()
        else runCatching { json.decodeFromString<List<UserProfile>>(raw) }.getOrElse { defaultProfiles() }
    }

    val activeProfileIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_PROFILE_ID] ?: defaultProfiles().first().id
    }

    val addonsFlow: Flow<List<InstalledAddon>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.ADDONS]
        if (raw.isNullOrBlank()) defaultAddons()
        else runCatching { json.decodeFromString<List<InstalledAddon>>(raw) }.getOrElse { defaultAddons() }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SETTINGS]
        if (raw.isNullOrBlank()) AppSettings()
        else runCatching { json.decodeFromString<AppSettings>(raw) }.getOrElse { AppSettings() }
    }

    val librariesMapFlow: Flow<Map<String, ProfileLibraryState>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.LIBRARIES_BY_PROFILE]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<String, ProfileLibraryState>>(raw) }.getOrDefault(emptyMap())
    }

    val csReposFlow: Flow<List<InstalledCsRepo>> = context.dataStore.data.map { prefs ->
        decodeCsRepos(prefs[Keys.CS_REPOS])
    }

    val nuvioReposFlow: Flow<List<InstalledNuvioRepo>> = context.dataStore.data.map { prefs ->
        decodeNuvioRepos(prefs[Keys.NUVIO_REPOS])
    }

    suspend fun setActiveProfile(profileId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun addProfile(name: String, emoji: String, accentColorHex: Long, isKids: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES])
            val created = UserProfile(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifBlank { "Profile ${current.size + 1}" },
                avatarEmoji = emoji,
                accentColorHex = accentColorHex,
                isKids = isKids
            )
            prefs[Keys.PROFILES] = json.encodeToString(current + created)
            prefs[Keys.ACTIVE_PROFILE_ID] = created.id
        }
    }

    suspend fun deleteProfile(profileId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES])
            if (current.size <= 1) return@edit
            val remaining = current.filterNot { it.id == profileId }
            prefs[Keys.PROFILES] = json.encodeToString(remaining)
            if (prefs[Keys.ACTIVE_PROFILE_ID] == profileId) {
                prefs[Keys.ACTIVE_PROFILE_ID] = remaining.first().id
            }
        }
    }

    suspend fun updateProfilePin(profileId: String, pinHash: String, pinSalt: String) {
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES])
            val updated = current.map { p ->
                if (p.id == profileId) p.copy(pinHash = pinHash, pinSalt = pinSalt) else p
            }
            prefs[Keys.PROFILES] = json.encodeToString(updated)
        }
    }

    suspend fun upsertCsRepo(repo: InstalledCsRepo) {
        context.dataStore.edit { prefs ->
            val current = decodeCsRepos(prefs[Keys.CS_REPOS])
            val updated = current.filterNot { it.url.equals(repo.url, ignoreCase = true) } + repo
            prefs[Keys.CS_REPOS] = json.encodeToString(updated)
        }
    }

    suspend fun removeCsRepo(url: String) {
        context.dataStore.edit { prefs ->
            val current = decodeCsRepos(prefs[Keys.CS_REPOS])
            prefs[Keys.CS_REPOS] = json.encodeToString(current.filterNot { it.url.equals(url, ignoreCase = true) })
        }
    }

    suspend fun upsertNuvioRepo(repo: InstalledNuvioRepo) {
        context.dataStore.edit { prefs ->
            val current = decodeNuvioRepos(prefs[Keys.NUVIO_REPOS])
            val updated = current.filterNot { it.url.equals(repo.url, ignoreCase = true) } + repo
            prefs[Keys.NUVIO_REPOS] = json.encodeToString(updated)
        }
    }

    suspend fun removeNuvioRepo(url: String) {
        context.dataStore.edit { prefs ->
            val current = decodeNuvioRepos(prefs[Keys.NUVIO_REPOS])
            prefs[Keys.NUVIO_REPOS] = json.encodeToString(current.filterNot { it.url.equals(url, ignoreCase = true) })
        }
    }

    suspend fun saveAddons(addons: List<InstalledAddon>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADDONS] = json.encodeToString(addons)
        }
    }

    suspend fun upsertAddon(addon: InstalledAddon) {
        context.dataStore.edit { prefs ->
            val current = decodeAddons(prefs[Keys.ADDONS])
            val updated = current.filterNot {
                it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true) ||
                    it.manifest.id == addon.manifest.id
            } + addon
            prefs[Keys.ADDONS] = json.encodeToString(updated)
        }
    }

    suspend fun toggleAddon(manifestUrl: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeAddons(prefs[Keys.ADDONS])
            val updated = current.map {
                if (it.manifestUrl == manifestUrl) it.copy(enabled = enabled) else it
            }
            prefs[Keys.ADDONS] = json.encodeToString(updated)
        }
    }

    suspend fun removeAddon(manifestUrl: String) {
        context.dataStore.edit { prefs ->
            val current = decodeAddons(prefs[Keys.ADDONS])
            prefs[Keys.ADDONS] = json.encodeToString(current.filterNot { it.manifestUrl == manifestUrl })
        }
    }

    suspend fun updateSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SETTINGS] = json.encodeToString(settings)
        }
    }

    suspend fun toggleWatchlist(profileId: String, item: MediaItem) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            val exists = lib.watchlist.any { it.id == item.id }
            val nextWatchlist = if (exists) {
                lib.watchlist.filterNot { it.id == item.id }
            } else {
                listOf(item) + lib.watchlist
            }
            map[profileId] = lib.copy(watchlist = nextWatchlist)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun saveWatchProgress(profileId: String, progress: WatchProgress) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            val filtered = lib.continueWatching.filterNot {
                it.mediaId == progress.mediaId && it.season == progress.season && it.episode == progress.episode
            }
            val nextList = (listOf(progress) + filtered).take(30)
            map[profileId] = lib.copy(continueWatching = nextList)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun removeWatchProgress(profileId: String, mediaId: String) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            map[profileId] = lib.copy(continueWatching = lib.continueWatching.filterNot { it.mediaId == mediaId })
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun clearWatchHistory(profileId: String) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            map[profileId] = lib.copy(continueWatching = emptyList())
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun toggleWatched(profileId: String, itemId: String, markWatched: Boolean? = null) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            val shouldMark = markWatched ?: (itemId !in lib.watchedIds)
            val nextSet = if (shouldMark) lib.watchedIds + itemId else lib.watchedIds - itemId
            map[profileId] = lib.copy(watchedIds = nextSet)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun createCollection(profileId: String, name: String, emoji: String): CustomCollection {
        val created = CustomCollection(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "My Collection" },
            emoji = emoji.ifBlank { "📁" }
        )
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            map[profileId] = lib.copy(collections = lib.collections + created)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
        return created
    }

    suspend fun deleteCollection(profileId: String, collectionId: String) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            map[profileId] = lib.copy(collections = lib.collections.filterNot { it.id == collectionId })
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun toggleItemInCollection(profileId: String, collectionId: String, item: MediaItem) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            val nextCols = lib.collections.map { col ->
                if (col.id != collectionId) col
                else {
                    val exists = col.items.any { it.id == item.id }
                    col.copy(items = if (exists) col.items.filterNot { it.id == item.id } else listOf(item) + col.items)
                }
            }
            map[profileId] = lib.copy(collections = nextCols)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun addDownloadEntry(profileId: String, entry: DownloadEntry) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            val filtered = lib.downloads.filterNot { it.downloadId == entry.downloadId }
            map[profileId] = lib.copy(downloads = listOf(entry) + filtered)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun removeDownloadEntry(profileId: String, downloadId: Long) {
        context.dataStore.edit { prefs ->
            val map = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]).toMutableMap()
            val lib = map[profileId] ?: ProfileLibraryState()
            map[profileId] = lib.copy(downloads = lib.downloads.filterNot { it.downloadId == downloadId })
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(map)
        }
    }

    suspend fun exportBackupJson(): String {
        val prefs = context.dataStore.data.first()
        val payload = NuvioBackupPayload(
            version = 1,
            profiles = decodeProfiles(prefs[Keys.PROFILES]),
            addons = decodeAddons(prefs[Keys.ADDONS]),
            settings = prefs[Keys.SETTINGS]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrElse { AppSettings() }
            } ?: AppSettings(),
            librariesByProfile = decodeLibraries(prefs[Keys.LIBRARIES_BY_PROFILE]),
            csRepos = decodeCsRepos(prefs[Keys.CS_REPOS]),
            nuvioRepos = decodeNuvioRepos(prefs[Keys.NUVIO_REPOS])
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<NuvioBackupPayload> = runCatching {
        val payload = json.decodeFromString<NuvioBackupPayload>(rawJson.trim())
        context.dataStore.edit { prefs ->
            if (payload.profiles.isNotEmpty()) {
                prefs[Keys.PROFILES] = json.encodeToString(payload.profiles)
                prefs[Keys.ACTIVE_PROFILE_ID] = payload.profiles.first().id
            }
            if (payload.addons.isNotEmpty()) {
                prefs[Keys.ADDONS] = json.encodeToString(payload.addons)
            }
            if (payload.csRepos.isNotEmpty()) {
                prefs[Keys.CS_REPOS] = json.encodeToString(payload.csRepos)
            }
            if (payload.nuvioRepos.isNotEmpty()) {
                prefs[Keys.NUVIO_REPOS] = json.encodeToString(payload.nuvioRepos)
            }
            prefs[Keys.SETTINGS] = json.encodeToString(payload.settings)
            prefs[Keys.LIBRARIES_BY_PROFILE] = json.encodeToString(payload.librariesByProfile)
        }
        payload
    }

    private fun decodeCsRepos(raw: String?): List<InstalledCsRepo> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<InstalledCsRepo>>(raw) }.getOrDefault(emptyList())

    private fun decodeNuvioRepos(raw: String?): List<InstalledNuvioRepo> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<InstalledNuvioRepo>>(raw) }.getOrDefault(emptyList())

    private fun decodeProfiles(raw: String?): List<UserProfile> =
        if (raw.isNullOrBlank()) defaultProfiles()
        else runCatching { json.decodeFromString<List<UserProfile>>(raw) }.getOrElse { defaultProfiles() }

    private fun decodeAddons(raw: String?): List<InstalledAddon> =
        if (raw.isNullOrBlank()) defaultAddons()
        else runCatching { json.decodeFromString<List<InstalledAddon>>(raw) }.getOrElse { defaultAddons() }

    private fun decodeLibraries(raw: String?): Map<String, ProfileLibraryState> =
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<String, ProfileLibraryState>>(raw) }.getOrDefault(emptyMap())

    companion object {
        fun defaultProfiles(): List<UserProfile> = listOf(
            UserProfile(id = "default_main", name = "Main", avatarEmoji = "🎬", accentColorHex = 0xFF7C4DFF),
            UserProfile(id = "default_kids", name = "Kids", avatarEmoji = "🧸", accentColorHex = 0xFF00BFA5, isKids = true)
        )

        fun defaultAddons(): List<InstalledAddon> = listOf(
            InstalledAddon(
                manifestUrl = "https://v3-cinemeta.strem.io/manifest.json",
                enabled = true,
                manifest = StremioManifest(
                    id = "com.linvo.cinemeta",
                    name = "Cinemeta",
                    version = "3.0.0",
                    description = "Official catalog & metadata addon (Movies & Series).",
                    resources = listOf(JsonPrimitive("catalog"), JsonPrimitive("meta")),
                    types = listOf("movie", "series"),
                    catalogs = listOf(
                        AddonCatalogDef(type = "movie", id = "top", name = "Popular Movies"),
                        AddonCatalogDef(type = "series", id = "top", name = "Popular Series"),
                        AddonCatalogDef(type = "movie", id = "year", name = "New Movies")
                    ),
                    idPrefixes = listOf("tt")
                )
            )
        )
    }
}
