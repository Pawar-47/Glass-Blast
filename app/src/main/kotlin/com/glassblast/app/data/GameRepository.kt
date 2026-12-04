package com.glassblast.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Everything durable that is not the live game position. */
data class StoredState(
    val bestScore: Int = 0,
    val highestLevelCompleted: Int = 0,
    val levelStars: Map<Int, Int> = emptyMap(),
    val gamesPlayed: Int = 0,
    val totalLines: Int = 0,
    val totalShattered: Int = 0,
    val dailyScores: Map<String, Int> = emptyMap(),
    val dailyStreak: Int = 0,
    val tutorialSeen: Boolean = false,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    /** 0 light, 1 medium, 2 strong, 3 very strong — the four levels, as an index. */
    val hapticStrength: Int = 1,
    val reducedMotion: Boolean = false,
    val facetSymbols: Boolean = true,
    val leftHanded: Boolean = false,
    /** -1 follows the system, 0 is light, 1 is dark. The design's canvas is dark by default. */
    val themeChoice: Int = 1,
    val savedSession: String? = null,
    /** The falling mode's own progress, kept apart from the placement records. */
    val cascadeBest: Int = 0,
    val cascadeHighestLevel: Int = 0,
    val cascadeStars: Map<Int, Int> = emptyMap(),
    val savedCascade: String? = null,
)

/**
 * Local, offline storage.
 *
 * DataStore is used rather than Room deliberately: every record here is a single scalar or a
 * small map read and written as a whole. A relational database would add a schema, a
 * migration story and query overhead for no benefit. The live game position is one opaque
 * string produced by the engine's own codec, so restoring a game never depends on how this
 * layer chooses to store it.
 */
class GameRepository(private val context: Context) {

    private val store: DataStore<Preferences> = context.glassBlastStore

    val state: Flow<StoredState> = store.data.map { prefs ->
        StoredState(
            bestScore = prefs[KEY_BEST_SCORE] ?: 0,
            highestLevelCompleted = prefs[KEY_HIGHEST_LEVEL] ?: 0,
            levelStars = decodePairs(prefs[KEY_LEVEL_STARS])
                .mapNotNull { (key, value) ->
                    val id = key.toIntOrNull() ?: return@mapNotNull null
                    id to (value.toIntOrNull() ?: 0)
                }
                .toMap(),
            gamesPlayed = prefs[KEY_GAMES] ?: 0,
            totalLines = prefs[KEY_LINES] ?: 0,
            totalShattered = prefs[KEY_SHATTERED] ?: 0,
            dailyScores = decodePairs(prefs[KEY_DAILY]).mapValues { it.value.toIntOrNull() ?: 0 },
            dailyStreak = prefs[KEY_DAILY_STREAK] ?: 0,
            tutorialSeen = prefs[KEY_TUTORIAL] ?: false,
            soundEnabled = prefs[KEY_SOUND] ?: true,
            musicEnabled = prefs[KEY_MUSIC] ?: true,
            hapticsEnabled = prefs[KEY_HAPTICS] ?: true,
            hapticStrength = (prefs[KEY_HAPTIC_STRENGTH] ?: 1).coerceIn(0, 3),
            reducedMotion = prefs[KEY_REDUCED_MOTION] ?: false,
            facetSymbols = prefs[KEY_FACETS] ?: true,
            leftHanded = prefs[KEY_LEFT_HANDED] ?: false,
            themeChoice = prefs[KEY_THEME] ?: 1,
            savedSession = prefs[KEY_SESSION],
            cascadeBest = prefs[KEY_CASCADE_BEST] ?: 0,
            cascadeHighestLevel = prefs[KEY_CASCADE_HIGHEST] ?: 0,
            cascadeStars = decodePairs(prefs[KEY_CASCADE_STARS])
                .mapNotNull { (key, value) ->
                    val id = key.toIntOrNull() ?: return@mapNotNull null
                    id to (value.toIntOrNull() ?: 0)
                }
                .toMap(),
            savedCascade = prefs[KEY_CASCADE_SESSION],
        )
    }

    suspend fun setSound(enabled: Boolean) = store.edit { it[KEY_SOUND] = enabled }

    suspend fun setMusic(enabled: Boolean) = store.edit { it[KEY_MUSIC] = enabled }

    suspend fun setHaptics(enabled: Boolean) = store.edit { it[KEY_HAPTICS] = enabled }

    suspend fun setHapticStrength(strength: Int) =
        store.edit { it[KEY_HAPTIC_STRENGTH] = strength.coerceIn(0, 3) }

    suspend fun setReducedMotion(enabled: Boolean) = store.edit { it[KEY_REDUCED_MOTION] = enabled }

    suspend fun setFacetSymbols(enabled: Boolean) = store.edit { it[KEY_FACETS] = enabled }

    suspend fun setLeftHanded(enabled: Boolean) = store.edit { it[KEY_LEFT_HANDED] = enabled }

    suspend fun setTheme(choice: Int) = store.edit { it[KEY_THEME] = choice }

    suspend fun markTutorialSeen() = store.edit { it[KEY_TUTORIAL] = true }

    /** Saves the live position after every move, so a kill -9 loses nothing. */
    suspend fun saveSession(encoded: String?) = store.edit { prefs ->
        if (encoded == null) prefs.remove(KEY_SESSION) else prefs[KEY_SESSION] = encoded
    }

    suspend fun recordClassicRun(score: Int, lines: Int, shattered: Int) = store.edit { prefs ->
        prefs[KEY_BEST_SCORE] = maxOf(prefs[KEY_BEST_SCORE] ?: 0, score)
        prefs[KEY_GAMES] = (prefs[KEY_GAMES] ?: 0) + 1
        prefs[KEY_LINES] = (prefs[KEY_LINES] ?: 0) + lines
        prefs[KEY_SHATTERED] = (prefs[KEY_SHATTERED] ?: 0) + shattered
    }

    suspend fun recordLevelComplete(levelId: Int, stars: Int, score: Int) = store.edit { prefs ->
        val stars0 = decodePairs(prefs[KEY_LEVEL_STARS])
        val previous = stars0[levelId.toString()]?.toIntOrNull() ?: 0
        val updated = stars0 + (levelId.toString() to maxOf(previous, stars).toString())
        prefs[KEY_LEVEL_STARS] = encodePairs(updated)
        prefs[KEY_HIGHEST_LEVEL] = maxOf(prefs[KEY_HIGHEST_LEVEL] ?: 0, levelId)
        prefs[KEY_BEST_SCORE] = maxOf(prefs[KEY_BEST_SCORE] ?: 0, score)
    }

    suspend fun recordDaily(dateKey: String, score: Int, streak: Int) = store.edit { prefs ->
        val updated = decodePairs(prefs[KEY_DAILY]) + (dateKey to score.toString())
        prefs[KEY_DAILY] = encodePairs(updated)
        prefs[KEY_DAILY_STREAK] = streak
        prefs[KEY_BEST_SCORE] = maxOf(prefs[KEY_BEST_SCORE] ?: 0, score)
    }

    /** Saves the live falling position after every lock, so a kill -9 loses nothing. */
    suspend fun saveCascade(encoded: String?) = store.edit { prefs ->
        if (encoded == null) {
            prefs.remove(KEY_CASCADE_SESSION)
        } else {
            prefs[KEY_CASCADE_SESSION] = encoded
        }
    }

    suspend fun recordCascadeRun(score: Int, lines: Int, shattered: Int) = store.edit { prefs ->
        prefs[KEY_CASCADE_BEST] = maxOf(prefs[KEY_CASCADE_BEST] ?: 0, score)
        prefs[KEY_GAMES] = (prefs[KEY_GAMES] ?: 0) + 1
        prefs[KEY_LINES] = (prefs[KEY_LINES] ?: 0) + lines
        prefs[KEY_SHATTERED] = (prefs[KEY_SHATTERED] ?: 0) + shattered
    }

    suspend fun recordCascadeLevel(levelId: Int, stars: Int, score: Int) = store.edit { prefs ->
        val stars0 = decodePairs(prefs[KEY_CASCADE_STARS])
        val previous = stars0[levelId.toString()]?.toIntOrNull() ?: 0
        val updated = stars0 + (levelId.toString() to maxOf(previous, stars).toString())
        prefs[KEY_CASCADE_STARS] = encodePairs(updated)
        prefs[KEY_CASCADE_HIGHEST] = maxOf(prefs[KEY_CASCADE_HIGHEST] ?: 0, levelId)
        prefs[KEY_CASCADE_BEST] = maxOf(prefs[KEY_CASCADE_BEST] ?: 0, score)
    }

    private fun decodePairs(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (entry in raw.split(',')) {
            val bits = entry.split('=')
            if (bits.size == 2 && bits[0].isNotBlank()) result[bits[0]] = bits[1]
        }
        return result
    }

    private fun encodePairs(map: Map<String, String>): String =
        map.entries.joinToString(",") { "${it.key}=${it.value}" }

    private companion object {
        val KEY_BEST_SCORE = intPreferencesKey("best_score")
        val KEY_HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val KEY_LEVEL_STARS = stringPreferencesKey("level_stars")
        val KEY_GAMES = intPreferencesKey("games_played")
        val KEY_LINES = intPreferencesKey("total_lines")
        val KEY_SHATTERED = intPreferencesKey("total_shattered")
        val KEY_DAILY = stringPreferencesKey("daily_scores")
        val KEY_DAILY_STREAK = intPreferencesKey("daily_streak")
        val KEY_TUTORIAL = booleanPreferencesKey("tutorial_seen")
        val KEY_SOUND = booleanPreferencesKey("sound_enabled")
        val KEY_MUSIC = booleanPreferencesKey("music_enabled")
        val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEY_HAPTIC_STRENGTH = intPreferencesKey("haptic_strength")
        val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val KEY_FACETS = booleanPreferencesKey("facet_symbols")
        val KEY_LEFT_HANDED = booleanPreferencesKey("left_handed")
        val KEY_THEME = intPreferencesKey("theme_choice")
        val KEY_SESSION = stringPreferencesKey("saved_session")
        val KEY_CASCADE_BEST = intPreferencesKey("cascade_best")
        val KEY_CASCADE_HIGHEST = intPreferencesKey("cascade_highest_level")
        val KEY_CASCADE_STARS = stringPreferencesKey("cascade_stars")
        val KEY_CASCADE_SESSION = stringPreferencesKey("saved_cascade")
    }
}

private val Context.glassBlastStore: DataStore<Preferences> by preferencesDataStore(
    name = "glass_blast_prefs",
)
