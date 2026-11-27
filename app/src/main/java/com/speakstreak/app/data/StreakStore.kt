/*
 * Feature: Calendar-Day SharedPreferences Streak Store (StreakStore)
 *
 * Detailed Overview:
 * Persists SpeakStreak's daily speaking streak count and lastCompletedDate (ISO-8601 YYYY-MM-DD
 * via java.time.LocalDate) strictly on-device in SharedPreferences using keys centralized in
 * AppConfig. Enforces honest calendar-day streak rules with zero cloud database burn:
 * 1. Same Calendar Day (lastCompletedDate == today): Preserves current streak count without
 *    double-incrementing (incrementedToday = false).
 * 2. Consecutive Calendar Day (lastCompletedDate == today.minusDays(1)): Increments streak count
 *    by +1 (incrementedToday = true).
 * 3. First Completion or Missed > 1 Calendar Day: Resets streak count cleanly to 1
 *    (incrementedToday = true).
 *
 * Primary Use Cases:
 * 1. Startup Hydration: Loads the persisted streak count into SpeakStreakViewModel's StateFlow.
 * 2. Post-Coaching Celebration: Invoked by SpeakStreakViewModel only after GeminiCoachClient.coach(...)
 *    succeeds, returning a StreakUpdate indicating the new streak and whether today incremented it.
 * 3. Pure JVM Verification: Exposes computeNextStreak(...) so same-day, consecutive-day, and
 *    gap-reset edge cases can be verified deterministically without an emulator.
 */
package com.speakstreak.app.data

import android.content.Context
import android.content.SharedPreferences
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Result returned by StreakStore.recordCompletion(...) describing the persisted streak state.
 *
 * @property streakDays Updated persisted streak count.
 * @property lastCompletedDate ISO-8601 date string (YYYY-MM-DD) recorded for the latest completion.
 * @property incrementedToday True when this drill incremented or started today's calendar streak.
 */
data class StreakUpdate(
    val streakDays: Int,
    val lastCompletedDate: String,
    val incrementedToday: Boolean,
)

/**
 * Local SharedPreferences store enforcing once-per-calendar-day streak increments and gap resets.
 *
 * @property context Application context used to open SharedPreferences cleanly without Activity leaks.
 */
class StreakStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        AppConfig.STREAK_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    /**
     * Reads the currently persisted daily streak count, returning 0 if no drill has been completed yet.
     *
     * @return Persisted daily streak count.
     */
    fun getStreakCount(): Int {
        SpeakStreakLogger.logFunctionCall(fn = "StreakStore.getStreakCount")
        return prefs.getInt(AppConfig.PREF_KEY_STREAK_COUNT, 0).coerceAtLeast(0)
    }

    /**
     * Reads the persisted ISO-8601 YYYY-MM-DD date string of the last completed coaching drill.
     *
     * @return Last completed date string, or null if no drill has ever completed.
     */
    fun getLastCompletedDate(): String? {
        SpeakStreakLogger.logFunctionCall(fn = "StreakStore.getLastCompletedDate")
        return prefs.getString(AppConfig.PREF_KEY_LAST_COMPLETED_DATE, null)
    }

    /**
     * Records a successful coaching completion for the given calendar date (defaults to LocalDate.now()).
     * Increments only once per calendar day and resets to 1 if more than 1 day was missed.
     *
     * @param today Calendar date to evaluate against lastCompletedDate (defaults to LocalDate.now()).
     * @return StreakUpdate with updated streakDays, ISO lastCompletedDate, and incrementedToday flag.
     */
    fun recordCompletion(today: LocalDate = LocalDate.now()): StreakUpdate {
        val currentCount = prefs.getInt(AppConfig.PREF_KEY_STREAK_COUNT, 0).coerceAtLeast(0)
        val previousDateIso = prefs.getString(AppConfig.PREF_KEY_LAST_COMPLETED_DATE, null)

        SpeakStreakLogger.logFunctionCall(
            fn = "StreakStore.recordCompletion",
            params = mapOf(
                "currentCount" to currentCount,
                "previousDateIso" to previousDateIso,
                "today" to today.toString(),
            ),
        )

        val update = computeNextStreak(
            currentStreak = currentCount,
            lastCompletedDateIso = previousDateIso,
            today = today,
        )

        prefs.edit()
            .putInt(AppConfig.PREF_KEY_STREAK_COUNT, update.streakDays)
            .putString(AppConfig.PREF_KEY_LAST_COMPLETED_DATE, update.lastCompletedDate)
            .apply()

        return update
    }

    companion object {
        /**
         * Pure calendar-day streak state transition function shared by StreakStore and JVM unit tests.
         *
         * Rules:
         * - lastCompletedDate == today -> preserve currentStreak (or 1 if 0), incrementedToday = false
         * - lastCompletedDate == today.minusDays(1) -> currentStreak + 1, incrementedToday = true
         * - null / malformed / missed > 1 day / future date -> reset to 1, incrementedToday = true
         *
         * @param currentStreak Existing persisted streak count.
         * @param lastCompletedDateIso Existing persisted ISO-8601 YYYY-MM-DD string, or null.
         * @param today Calendar date representing today.
         * @return Computed StreakUpdate ready for persistence.
         */
        fun computeNextStreak(
            currentStreak: Int,
            lastCompletedDateIso: String?,
            today: LocalDate = LocalDate.now(),
        ): StreakUpdate {
            SpeakStreakLogger.logFunctionCall(
                fn = "StreakStore.computeNextStreak",
                params = mapOf(
                    "currentStreak" to currentStreak,
                    "lastCompletedDateIso" to lastCompletedDateIso,
                    "today" to today.toString(),
                ),
            )
            val todayIso = today.toString()
            val previousDate = parseIsoDateOrNull(lastCompletedDateIso)
            val safeCurrent = currentStreak.coerceAtLeast(0)

            return when {
                previousDate == null -> StreakUpdate(
                    streakDays = 1,
                    lastCompletedDate = todayIso,
                    incrementedToday = true,
                )
                previousDate.isEqual(today) -> StreakUpdate(
                    streakDays = safeCurrent.coerceAtLeast(1),
                    lastCompletedDate = todayIso,
                    incrementedToday = false,
                )
                previousDate.isEqual(today.minusDays(1)) -> StreakUpdate(
                    streakDays = safeCurrent + 1,
                    lastCompletedDate = todayIso,
                    incrementedToday = true,
                )
                else -> StreakUpdate(
                    streakDays = 1,
                    lastCompletedDate = todayIso,
                    incrementedToday = true,
                )
            }
        }

        /**
         * Safely parses an ISO-8601 YYYY-MM-DD date string into a LocalDate, returning null if invalid.
         *
         * @param rawIso Raw stored date string.
         * @return Parsed LocalDate or null.
         */
        private fun parseIsoDateOrNull(rawIso: String?): LocalDate? {
            if (rawIso.isNullOrBlank()) return null
            return try {
                LocalDate.parse(rawIso)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
