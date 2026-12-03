package com.example.data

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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_blast_prefs")

data class PlayerProfile(
  val bestScore: Int = 0,
  val fallingBestScore: Int = 0,
  val playerLevel: Int = 1,
  val journeyUnlockedStage: Int = 1,
  val totalLinesCleared: Int = 0,
  val maxComboReached: Int = 1,
  val dailyCompletedDate: String = "",
  val soundEnabled: Boolean = true,
  val facetSymbolsEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val zenMovesPlayed: Int = 0,
)

class GamePreferences(private val context: Context) {

  private object Keys {
    val BEST_SCORE = intPreferencesKey("best_score")
    val FALLING_BEST = intPreferencesKey("falling_best_score")
    val PLAYER_LEVEL = intPreferencesKey("player_level")
    val JOURNEY_STAGE = intPreferencesKey("journey_unlocked_stage")
    val TOTAL_LINES = intPreferencesKey("total_lines_cleared")
    val MAX_COMBO = intPreferencesKey("max_combo_reached")
    val DAILY_DATE = stringPreferencesKey("daily_completed_date")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val FACETS_ENABLED = booleanPreferencesKey("facet_symbols_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val ZEN_MOVES = intPreferencesKey("zen_moves_played")
  }

  val profileFlow: Flow<PlayerProfile> = context.dataStore.data.map { prefs ->
    PlayerProfile(
      bestScore = prefs[Keys.BEST_SCORE] ?: 0,
      fallingBestScore = prefs[Keys.FALLING_BEST] ?: 0,
      playerLevel = prefs[Keys.PLAYER_LEVEL] ?: 1,
      journeyUnlockedStage = prefs[Keys.JOURNEY_STAGE] ?: 1,
      totalLinesCleared = prefs[Keys.TOTAL_LINES] ?: 0,
      maxComboReached = prefs[Keys.MAX_COMBO] ?: 1,
      dailyCompletedDate = prefs[Keys.DAILY_DATE] ?: "",
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      facetSymbolsEnabled = prefs[Keys.FACETS_ENABLED] ?: true,
      hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
      zenMovesPlayed = prefs[Keys.ZEN_MOVES] ?: 0,
    )
  }

  suspend fun recordScore(score: Int, linesClearedDelta: Int, combo: Int) {
    context.dataStore.edit { prefs ->
      val currentBest = prefs[Keys.BEST_SCORE] ?: 0
      if (score > currentBest) {
        prefs[Keys.BEST_SCORE] = score
      }
      val newLines = (prefs[Keys.TOTAL_LINES] ?: 0) + linesClearedDelta
      prefs[Keys.TOTAL_LINES] = newLines
      val currentMaxCombo = prefs[Keys.MAX_COMBO] ?: 1
      if (combo > currentMaxCombo) {
        prefs[Keys.MAX_COMBO] = combo
      }
      val computedLevel = (1 + newLines / 8).coerceAtLeast(prefs[Keys.PLAYER_LEVEL] ?: 1)
      prefs[Keys.PLAYER_LEVEL] = computedLevel
    }
  }

  suspend fun recordFallingScore(score: Int, linesDelta: Int) {
    context.dataStore.edit { prefs ->
      val currentBest = prefs[Keys.FALLING_BEST] ?: 0
      if (score > currentBest) {
        prefs[Keys.FALLING_BEST] = score
      }
      val newLines = (prefs[Keys.TOTAL_LINES] ?: 0) + linesDelta
      prefs[Keys.TOTAL_LINES] = newLines
      prefs[Keys.PLAYER_LEVEL] = (1 + newLines / 8).coerceAtLeast(prefs[Keys.PLAYER_LEVEL] ?: 1)
    }
  }

  suspend fun unlockJourneyStage(stage: Int) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.JOURNEY_STAGE] ?: 1
      if (stage > current) {
        prefs[Keys.JOURNEY_STAGE] = stage
      }
    }
  }

  suspend fun markDailyCompleted(dateKey: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.DAILY_DATE] = dateKey
    }
  }

  suspend fun incrementZenMoves() {
    context.dataStore.edit { prefs ->
      prefs[Keys.ZEN_MOVES] = (prefs[Keys.ZEN_MOVES] ?: 0) + 1
    }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
  }

  suspend fun setFacetSymbolsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.FACETS_ENABLED] = enabled }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun resetProgress() {
    context.dataStore.edit { prefs ->
      prefs[Keys.BEST_SCORE] = 0
      prefs[Keys.FALLING_BEST] = 0
      prefs[Keys.PLAYER_LEVEL] = 1
      prefs[Keys.JOURNEY_STAGE] = 1
      prefs[Keys.TOTAL_LINES] = 0
      prefs[Keys.MAX_COMBO] = 1
      prefs[Keys.DAILY_DATE] = ""
      prefs[Keys.ZEN_MOVES] = 0
    }
  }
}
