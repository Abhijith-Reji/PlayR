package io.github.abhijithreji.playr.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

class PreferenceStore(context: Context) {
    private val prefs = context.getSharedPreferences("playr_local_store", Context.MODE_PRIVATE)

    fun getRootUri(): Uri? =
        prefs.getString(KEY_ROOT_URI, null)?.let(Uri::parse)

    fun setRootUri(uri: Uri?) {
        prefs.edit().apply {
            if (uri == null) remove(KEY_ROOT_URI) else putString(KEY_ROOT_URI, uri.toString())
        }.apply()
    }

    fun getCategory(titleId: String): LibraryCategory? =
        LibraryCategory.fromStored(prefs.getString(categoryKey(titleId), null))

    fun setCategory(titleId: String, category: LibraryCategory) {
        prefs.edit().putString(categoryKey(titleId), category.name).apply()
    }

    fun removeCategory(titleId: String) {
        prefs.edit().remove(categoryKey(titleId)).remove(categoryLabelKey(titleId)).apply()
    }

    fun getCategoryLabel(titleId: String, fallback: String): String =
        prefs.getString(categoryLabelKey(titleId), null)?.takeIf { it.isNotBlank() } ?: fallback

    fun setCategoryLabel(titleId: String, label: String) {
        prefs.edit().putString(categoryLabelKey(titleId), label.trim()).apply()
    }

    fun getTitleOverride(titleId: String): String? =
        prefs.getString(titleOverrideKey(titleId), null)?.takeIf { it.isNotBlank() }

    fun setTitleOverride(titleId: String, title: String) {
        prefs.edit().putString(titleOverrideKey(titleId), title.trim()).apply()
    }

    fun isHidden(titleId: String): Boolean =
        prefs.getBoolean(hiddenKey(titleId), false)

    fun setHidden(titleId: String, hidden: Boolean) {
        prefs.edit().putBoolean(hiddenKey(titleId), hidden).apply()
    }

    fun clearAllHidden() {
        val editor = prefs.edit()
        prefs.all.keys.forEach { key ->
            if (key.startsWith(KEY_HIDDEN_PREFIX)) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun isFavorite(titleId: String): Boolean =
        prefs.getBoolean(favoriteKey(titleId), false)

    fun setFavorite(titleId: String, favorite: Boolean) {
        prefs.edit().putBoolean(favoriteKey(titleId), favorite).apply()
    }

    fun getProgress(videoId: String): WatchProgress {
        val value = prefs.getString(progressKey(videoId), null) ?: return WatchProgress()
        val parts = value.split('|')
        return WatchProgress(
            positionMs = parts.getOrNull(0)?.toLongOrNull() ?: 0L,
            durationMs = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
            updatedAtMs = parts.getOrNull(2)?.toLongOrNull() ?: 0L
        )
    }

    fun setProgress(videoId: String, positionMs: Long, durationMs: Long) {
        val safePosition = positionMs.coerceAtLeast(0L)
        val safeDuration = durationMs.coerceAtLeast(0L)
        val payload = listOf(safePosition, safeDuration, System.currentTimeMillis()).joinToString("|")
        prefs.edit().putString(progressKey(videoId), payload).apply()
    }

    fun clearProgress(videoId: String) {
        prefs.edit().remove(progressKey(videoId)).apply()
    }

    fun getAllProgress(): Map<String, WatchProgress> {
        val all = prefs.all
        val result = mutableMapOf<String, WatchProgress>()
        for ((key, value) in all) {
            if (key.startsWith(KEY_PROGRESS_PREFIX) && value is String) {
                val videoId = key.removePrefix(KEY_PROGRESS_PREFIX)
                val parts = value.split('|')
                val progress = WatchProgress(
                    positionMs = parts.getOrNull(0)?.toLongOrNull() ?: 0L,
                    durationMs = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
                    updatedAtMs = parts.getOrNull(2)?.toLongOrNull() ?: 0L
                )
                if (progress.updatedAtMs > 0 && progress.positionMs > 0) {
                    result[videoId] = progress
                }
            }
        }
        return result
    }

    fun clearAllProgress() {
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith(KEY_PROGRESS_PREFIX)) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun getSeekIncrementMs(): Long =
        prefs.getLong(KEY_SEEK_INCREMENT_MS, DEFAULT_SEEK_INCREMENT_MS)

    fun setSeekIncrementMs(value: Long) {
        prefs.edit().putLong(KEY_SEEK_INCREMENT_MS, value.coerceIn(5_000L, 60_000L)).apply()
    }

    fun getAutoPlayOnOpen(): Boolean =
        prefs.getBoolean(KEY_AUTO_PLAY_ON_OPEN, true)

    fun setAutoPlayOnOpen(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PLAY_ON_OPEN, enabled).apply()
    }

    fun getAutoPlayNext(): Boolean =
        prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true)

    fun setAutoPlayNext(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
    }

    fun getKeepScreenAwake(): Boolean =
        prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, true)

    fun setKeepScreenAwake(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, enabled).apply()
    }

    fun getPictureInPictureEnabled(): Boolean =
        prefs.getBoolean(KEY_PIP_ENABLED, true)

    fun setPictureInPictureEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PIP_ENABLED, enabled).apply()
    }

    fun getSleepTimerMinutes(): Int =
        prefs.getInt(KEY_SLEEP_TIMER_MINUTES, 0)

    fun setSleepTimerMinutes(value: Int) {
        prefs.edit().putInt(KEY_SLEEP_TIMER_MINUTES, value.coerceIn(0, 180)).apply()
    }

    fun getPlaybackMethod(): PlaybackMethod =
        PlaybackMethod.fromStored(prefs.getString(KEY_PLAYBACK_METHOD, null))

    fun setPlaybackMethod(method: PlaybackMethod) {
        prefs.edit().putString(KEY_PLAYBACK_METHOD, method.name).apply()
    }

    fun getSpecificPlayerPackage(): String? =
        prefs.getString(KEY_SPECIFIC_PLAYER_PACKAGE, null)

    fun setSpecificPlayerPackage(packageName: String?) {
        prefs.edit().apply {
            if (packageName == null) remove(KEY_SPECIFIC_PLAYER_PACKAGE) else putString(KEY_SPECIFIC_PLAYER_PACKAGE, packageName)
        }.apply()
    }

    fun isRoomMigrated(): Boolean =
        prefs.getBoolean(KEY_ROOM_MIGRATED_V1, false)

    fun setRoomMigrated(migrated: Boolean) {
        prefs.edit().putBoolean(KEY_ROOM_MIGRATED_V1, migrated).apply()
    }

    data class BackupSnapshot(
        val progress: Map<String, WatchProgress>,
        val metadata: Map<String, TitleMetadata>,
        val overrides: Map<String, io.github.abhijithreji.playr.data.db.TitleOverrideEntity>
    )

    fun readLegacySnapshot(): BackupSnapshot {
        val progress = getAllProgress()
        val metadata = mutableMapOf<String, TitleMetadata>()
        val overrides = mutableMapOf<String, io.github.abhijithreji.playr.data.db.TitleOverrideEntity>()

        fun updateOverride(
            titleId: String,
            transform: (io.github.abhijithreji.playr.data.db.TitleOverrideEntity) -> io.github.abhijithreji.playr.data.db.TitleOverrideEntity
        ) {
            val current = overrides[titleId] ?: io.github.abhijithreji.playr.data.db.TitleOverrideEntity(titleId = titleId)
            overrides[titleId] = transform(current)
        }

        prefs.all.forEach { (key, value) ->
            when {
                key.startsWith(KEY_METADATA_PREFIX) -> {
                    val id = key.removePrefix(KEY_METADATA_PREFIX)
                    getMetadata(id)?.let { metadata[id] = it }
                }
                key.startsWith(KEY_TITLE_OVERRIDE_PREFIX) && value is String && value.isNotBlank() -> {
                    updateOverride(key.removePrefix(KEY_TITLE_OVERRIDE_PREFIX)) { it.copy(customTitle = value) }
                }
                key.startsWith(KEY_CATEGORY_PREFIX) && value is String -> {
                    updateOverride(key.removePrefix(KEY_CATEGORY_PREFIX)) { it.copy(categoryName = value) }
                }
                key.startsWith(KEY_CATEGORY_LABEL_PREFIX) && value is String && value.isNotBlank() -> {
                    updateOverride(key.removePrefix(KEY_CATEGORY_LABEL_PREFIX)) { it.copy(categoryLabel = value) }
                }
                key.startsWith(KEY_FAVORITE_PREFIX) && value is Boolean && value -> {
                    updateOverride(key.removePrefix(KEY_FAVORITE_PREFIX)) { it.copy(isFavorite = true) }
                }
                key.startsWith(KEY_HIDDEN_PREFIX) && value is Boolean && value -> {
                    updateOverride(key.removePrefix(KEY_HIDDEN_PREFIX)) { it.copy(isHidden = true) }
                }
            }
        }
        return BackupSnapshot(progress = progress, metadata = metadata, overrides = overrides)
    }

    fun exportBackupJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        val progress = JSONObject()
        val categories = JSONObject()
        val categoryLabels = JSONObject()
        val titleOverrides = JSONObject()
        val metadata = JSONObject()
        val favorites = JSONObject()
        val hidden = JSONObject()

        snapshot.progress.forEach { (id, prog) ->
            progress.put(id, listOf(prog.positionMs, prog.durationMs, prog.updatedAtMs).joinToString("|"))
        }
        snapshot.metadata.forEach { (id, meta) ->
            metadata.put(id, encodeMetadataJson(meta).toString())
        }
        snapshot.overrides.forEach { (id, entity) ->
            entity.categoryName?.takeIf(String::isNotBlank)?.let { categories.put(id, it) }
            entity.categoryLabel?.takeIf(String::isNotBlank)?.let { categoryLabels.put(id, it) }
            entity.customTitle?.takeIf(String::isNotBlank)?.let { titleOverrides.put(id, it) }
            if (entity.isFavorite) favorites.put(id, true)
            if (entity.isHidden) hidden.put(id, true)
        }

        root.put("version", 1)
        root.put("progress", progress)
        root.put("categories", categories)
        root.put("categoryLabels", categoryLabels)
        root.put("titleOverrides", titleOverrides)
        root.put("metadata", metadata)
        root.put("favorites", favorites)
        root.put("hidden", hidden)
        return root.toString(2)
    }

    fun parseBackupJson(payload: String): BackupSnapshot {
        val root = JSONObject(payload)
        val progress = mutableMapOf<String, WatchProgress>()
        val metadata = mutableMapOf<String, TitleMetadata>()
        val overrides = mutableMapOf<String, io.github.abhijithreji.playr.data.db.TitleOverrideEntity>()

        fun updateOverride(
            titleId: String,
            transform: (io.github.abhijithreji.playr.data.db.TitleOverrideEntity) -> io.github.abhijithreji.playr.data.db.TitleOverrideEntity
        ) {
            val current = overrides[titleId] ?: io.github.abhijithreji.playr.data.db.TitleOverrideEntity(titleId = titleId)
            overrides[titleId] = transform(current)
        }

        root.optJSONObject("progress")?.let { obj ->
            obj.keys().forEach { id ->
                val parts = obj.optString(id).split('|')
                val prog = WatchProgress(
                    positionMs = parts.getOrNull(0)?.toLongOrNull() ?: 0L,
                    durationMs = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
                    updatedAtMs = parts.getOrNull(2)?.toLongOrNull() ?: 0L
                )
                if (prog.updatedAtMs > 0L || prog.positionMs > 0L) {
                    progress[id] = prog
                }
            }
        }
        root.optJSONObject("metadata")?.let { obj ->
            obj.keys().forEach { id ->
                decodeMetadataJson(obj.optString(id))?.let { metadata[id] = it }
            }
        }
        root.optJSONObject("categories")?.let { obj ->
            obj.keys().forEach { id ->
                obj.optString(id).takeIf(String::isNotBlank)?.let { cat ->
                    updateOverride(id) { it.copy(categoryName = cat) }
                }
            }
        }
        root.optJSONObject("categoryLabels")?.let { obj ->
            obj.keys().forEach { id ->
                obj.optString(id).takeIf(String::isNotBlank)?.let { lbl ->
                    updateOverride(id) { it.copy(categoryLabel = lbl) }
                }
            }
        }
        root.optJSONObject("titleOverrides")?.let { obj ->
            obj.keys().forEach { id ->
                obj.optString(id).takeIf(String::isNotBlank)?.let { name ->
                    updateOverride(id) { it.copy(customTitle = name) }
                }
            }
        }
        root.optJSONObject("favorites")?.let { obj ->
            obj.keys().forEach { id ->
                if (obj.optBoolean(id, false)) {
                    updateOverride(id) { it.copy(isFavorite = true) }
                }
            }
        }
        root.optJSONObject("hidden")?.let { obj ->
            obj.keys().forEach { id ->
                if (obj.optBoolean(id, false)) {
                    updateOverride(id) { it.copy(isHidden = true) }
                }
            }
        }

        return BackupSnapshot(progress = progress, metadata = metadata, overrides = overrides)
    }

    fun getMetadata(titleId: String): TitleMetadata? {
        val payload = prefs.getString(metadataKey(titleId), null) ?: return null
        return decodeMetadataJson(payload)
    }

    private fun decodeMetadataJson(payload: String): TitleMetadata? =
        runCatching {
            val obj = JSONObject(payload)
            val castList = obj.optJSONArray("cast")?.let { array ->
                (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val name = item.optString("name").takeIf(String::isNotBlank) ?: return@mapNotNull null
                    CastMember(
                        name = name,
                        role = item.optString("role").ifBlank { "Cast" },
                        profileUrl = item.optString("profileUrl").takeIf(String::isNotBlank)
                    )
                }
            }.orEmpty()
            TitleMetadata(
                title = obj.optString("title"),
                overview = obj.optString("overview"),
                year = obj.optString("year").takeIf { it.isNotBlank() },
                rating = obj.optDouble("rating").takeIf { !it.isNaN() && it > 0.0 },
                genres = obj.optJSONArray("genres")?.let { array ->
                    (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
                }.orEmpty(),
                posterUrl = obj.optString("posterUrl").takeIf { it.isNotBlank() },
                backdropUrl = obj.optString("backdropUrl").takeIf { it.isNotBlank() },
                fetchedAtMs = obj.optLong("fetchedAtMs"),
                tmdbId = obj.optInt("tmdbId").takeIf { it > 0 },
                mediaType = obj.optString("mediaType").takeIf { it.isNotBlank() },
                originCountry = obj.optString("originCountry").takeIf { it.isNotBlank() },
                runtimeMinutes = obj.optInt("runtimeMinutes").takeIf { it > 0 },
                seasonCount = obj.optInt("seasonCount").takeIf { it > 0 },
                episodeCount = obj.optInt("episodeCount").takeIf { it > 0 },
                tagline = obj.optString("tagline").takeIf { it.isNotBlank() },
                status = obj.optString("status").takeIf { it.isNotBlank() },
                originalLanguage = obj.optString("originalLanguage").takeIf { it.isNotBlank() },
                cast = castList
            )
        }.getOrNull()

    fun setMetadata(titleId: String, metadata: TitleMetadata) {
        prefs.edit().putString(metadataKey(titleId), encodeMetadataJson(metadata).toString()).apply()
    }

    private fun encodeMetadataJson(metadata: TitleMetadata): JSONObject {
        val castArray = JSONArray().apply {
            metadata.cast.forEach { member ->
                put(
                    JSONObject()
                        .put("name", member.name)
                        .put("role", member.role)
                        .put("profileUrl", member.profileUrl.orEmpty())
                )
            }
        }
        return JSONObject()
            .put("title", metadata.title)
            .put("overview", metadata.overview)
            .put("year", metadata.year.orEmpty())
            .put("rating", metadata.rating ?: 0.0)
            .put("genres", JSONArray(metadata.genres))
            .put("posterUrl", metadata.posterUrl.orEmpty())
            .put("backdropUrl", metadata.backdropUrl.orEmpty())
            .put("fetchedAtMs", metadata.fetchedAtMs)
            .put("tmdbId", metadata.tmdbId ?: 0)
            .put("mediaType", metadata.mediaType.orEmpty())
            .put("originCountry", metadata.originCountry.orEmpty())
            .put("runtimeMinutes", metadata.runtimeMinutes ?: 0)
            .put("seasonCount", metadata.seasonCount ?: 0)
            .put("episodeCount", metadata.episodeCount ?: 0)
            .put("tagline", metadata.tagline.orEmpty())
            .put("status", metadata.status.orEmpty())
            .put("originalLanguage", metadata.originalLanguage.orEmpty())
            .put("cast", castArray)
    }

    private fun categoryKey(titleId: String): String = "$KEY_CATEGORY_PREFIX$titleId"

    private fun categoryLabelKey(titleId: String): String = "$KEY_CATEGORY_LABEL_PREFIX$titleId"

    private fun titleOverrideKey(titleId: String): String = "$KEY_TITLE_OVERRIDE_PREFIX$titleId"

    private fun hiddenKey(titleId: String): String = "$KEY_HIDDEN_PREFIX$titleId"

    private fun favoriteKey(titleId: String): String = "$KEY_FAVORITE_PREFIX$titleId"

    private fun progressKey(videoId: String): String = "$KEY_PROGRESS_PREFIX$videoId"

    private fun metadataKey(titleId: String): String = "$KEY_METADATA_PREFIX$titleId"

    private companion object {
        const val KEY_ROOT_URI = "root_uri"
        const val KEY_CATEGORY_PREFIX = "category:"
        const val KEY_CATEGORY_LABEL_PREFIX = "category_label:"
        const val KEY_TITLE_OVERRIDE_PREFIX = "title_override:"
        const val KEY_HIDDEN_PREFIX = "hidden:"
        const val KEY_FAVORITE_PREFIX = "favorite:"
        const val KEY_PROGRESS_PREFIX = "progress:"
        const val KEY_METADATA_PREFIX = "metadata:"
        const val KEY_SEEK_INCREMENT_MS = "seek_increment_ms"
        const val KEY_AUTO_PLAY_ON_OPEN = "auto_play_on_open"
        const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
        const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        const val KEY_PIP_ENABLED = "pip_enabled"
        const val KEY_SLEEP_TIMER_MINUTES = "sleep_timer_minutes"
        const val KEY_PLAYBACK_METHOD = "playback_method"
        const val KEY_SPECIFIC_PLAYER_PACKAGE = "specific_player_package"
        const val KEY_ROOM_MIGRATED_V1 = "room_migrated_v1"
        const val DEFAULT_SEEK_INCREMENT_MS = 10_000L
    }
}
