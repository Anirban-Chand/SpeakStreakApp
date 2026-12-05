/*
 * Feature: Duolingo Path, XP, Domain & Theme Local Persistence Store (ProgressStore)
 *
 * Detailed Overview:
 * Persists SpeakStreak's gamified progression and UI preferences on-device in SharedPreferences
 * using keys centralized in AppConfig (PROGRESS_PREFS_NAME):
 * 1. Completed Lesson IDs (Set<String>): Tracks completion across all 24 lessons (6 domains × 4)
 *    so domain switcher sheets show X/4 progress and Unit Crowns stay unlocked across restarts.
 * 2. Cumulative XP (Int): Awards full lesson XP (+15/+20/+35/+50) on first completion and a fair
 *    practice bonus (+5 XP) on repeat reps so practicing never feels unrewarded.
 * 3. Active Domain (CareerTrack): Remembers the user's last selected domain in the top-bar switcher.
 * 4. Theme Preference (Boolean): Persists Dark (#131F24, default true) vs. Light (#FFFFFF) mode
 *    for instant reactive restoration without Activity recreation.
 *
 * Primary Use Cases:
 * 1. Startup State Hydration: Hydrates SpeakStreakViewModel's StateFlow at launch.
 * 2. Lesson Completion & XP Award: Persists completed lesson IDs and updated XP totals atomically.
 * 3. Pure JVM Verification: Exposes companion helper methods for deterministic unit tests.
 */
package com.speakstreak.app.data

import android.content.Context
import android.content.SharedPreferences
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.SessionMetricPoint
import com.speakstreak.app.model.SpeakingScreenMode
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reactive theme preference persisted in ProgressStore.
 */
enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

/**
 * Snapshot returned after recording a completed lesson in ProgressStore.
 *
 * @property completedLessonIds Updated immutable set of all completed lesson IDs.
 * @property totalXp Updated cumulative XP balance.
 * @property xpEarnedThisRep XP awarded for this completion (+full XP first time, +5 practice XP on repeat).
 * @property unlockedCrownNow True when this completion newly unlocked the domain's Lesson 4 Unit Crown.
 */
data class LessonCompletionUpdate(
    val completedLessonIds: Set<String>,
    val totalXp: Int,
    val xpEarnedThisRep: Int,
    val unlockedCrownNow: Boolean,
)

/**
 * SharedPreferences store persisting completed lessons, XP, selected CareerTrack, and Dark/Light theme.
 *
 * @property context Application context used to open SharedPreferences without leaking Activities.
 */
class ProgressStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        AppConfig.PROGRESS_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    /**
     * Reads the persisted set of completed lesson IDs.
     *
     * @return Immutable set of completed lesson ID strings.
     */
    fun getCompletedLessonIds(): Set<String> {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getCompletedLessonIds")
        return prefs.getStringSet(AppConfig.PREF_KEY_COMPLETED_LESSONS, emptySet())
            ?.toSet()
            .orEmpty()
    }

    /**
     * Reads the user's cumulative earned XP balance.
     *
     * @return Non-negative XP integer total.
     */
    fun getTotalXp(): Int {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getTotalXp")
        return prefs.getInt(AppConfig.PREF_KEY_TOTAL_XP, 0).coerceAtLeast(0)
    }

    /**
     * Reads the persisted active CareerTrack, defaulting to CareerTrack.SALES.
     *
     * @return Persisted CareerTrack enum value.
     */
    fun getActiveDomain(): CareerTrack {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getActiveDomain")
        val rawName = prefs.getString(AppConfig.PREF_KEY_ACTIVE_DOMAIN, CareerTrack.SALES.name)
        return CareerTrack.entries.firstOrNull { it.name == rawName } ?: CareerTrack.SALES
    }

    /**
     * Persists the user's selected CareerTrack from the top-bar Domain Switcher.
     *
     * @param track Newly selected CareerTrack.
     */
    fun setActiveDomain(track: CareerTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "ProgressStore.setActiveDomain",
            params = mapOf("track" to track.name),
        )
        prefs.edit()
            .putString(AppConfig.PREF_KEY_ACTIVE_DOMAIN, track.name)
            .apply()
    }

    /**
     * Reads the persisted Dark/Light theme preference (defaults to true = Duolingo Dark #131F24).
     *
     * @return True for Dark theme; false for Light theme.
     */
    fun isDarkTheme(): Boolean {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.isDarkTheme")
        return prefs.getBoolean(AppConfig.PREF_KEY_IS_DARK_THEME, true)
    }

    /**
     * Persists the user's Dark/Light theme preference toggled from the top bar.
     *
     * @param isDark True for Dark theme; false for Light theme.
     */
    fun setDarkTheme(isDark: Boolean) {
        SpeakStreakLogger.logFunctionCall(
            fn = "ProgressStore.setDarkTheme",
            params = mapOf("isDark" to isDark),
        )
        val pref = if (isDark) ThemePreference.DARK else ThemePreference.LIGHT
        prefs.edit()
            .putBoolean(AppConfig.PREF_KEY_IS_DARK_THEME, isDark)
            .putString(AppConfig.PREF_KEY_THEME_PREFERENCE, pref.name)
            .apply()
    }

    /**
     * Reads the persisted ThemePreference (migrating cleanly from legacy PREF_KEY_IS_DARK_THEME).
     */
    fun getThemePreference(): ThemePreference {
        val raw = prefs.getString(AppConfig.PREF_KEY_THEME_PREFERENCE, null)
        if (raw != null) {
            return ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.DARK
        }
        return if (isDarkTheme()) ThemePreference.DARK else ThemePreference.LIGHT
    }

    /**
     * Persists ThemePreference (`SYSTEM`, `DARK`, `LIGHT`) alongside legacy boolean compatibility.
     */
    fun setThemePreference(preference: ThemePreference) {
        val editor = prefs.edit().putString(AppConfig.PREF_KEY_THEME_PREFERENCE, preference.name)
        if (preference != ThemePreference.SYSTEM) {
            editor.putBoolean(AppConfig.PREF_KEY_IS_DARK_THEME, preference == ThemePreference.DARK)
        }
        editor.apply()
    }

    /**
     * Reads the persisted operator display name (`speaker_id`), defaulting to `android_demo`.
     */
    fun getSpeakerId(): String =
        prefs.getString(AppConfig.PREF_KEY_SPEAKER_ID, "android_demo")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "android_demo"

    /**
     * Persists the operator display name (`speaker_id`) sent to Action Ops `/ops/propose`.
     */
    fun setSpeakerId(speakerId: String) {
        val cleaned = speakerId.trim().ifEmpty { "android_demo" }
        prefs.edit().putString(AppConfig.PREF_KEY_SPEAKER_ID, cleaned).apply()
    }

    /**
     * Reads the persisted default Action Ops role track (`LOGISTICS`, `SALES`, `SRE_OPS`).
     */
    fun getDefaultOpsTrack(): OpsTrack {
        val raw = prefs.getString(AppConfig.PREF_KEY_DEFAULT_OPS_TRACK, OpsTrack.LOGISTICS.name)
        return OpsTrack.entries.firstOrNull { it.name == raw } ?: OpsTrack.LOGISTICS
    }

    /**
     * Persists the default Action Ops role track.
     */
    fun setDefaultOpsTrack(track: OpsTrack) {
        prefs.edit().putString(AppConfig.PREF_KEY_DEFAULT_OPS_TRACK, track.name).apply()
    }

    /**
     * Reads the persisted default landing mode (`PRACTICE` vs `ACTION_OPS`).
     */
    fun getDefaultLandingMode(): SpeakingScreenMode {
        val raw = prefs.getString(AppConfig.PREF_KEY_DEFAULT_LANDING_MODE, SpeakingScreenMode.PRACTICE.name)
        return SpeakingScreenMode.entries.firstOrNull { it.name == raw } ?: SpeakingScreenMode.PRACTICE
    }

    /**
     * Persists the default landing mode (`PRACTICE` vs `ACTION_OPS`).
     */
    fun setDefaultLandingMode(mode: SpeakingScreenMode) {
        prefs.edit().putString(AppConfig.PREF_KEY_DEFAULT_LANDING_MODE, mode.name).apply()
    }

    /**
     * Reads up to the last 10 persisted coaching session metric snapshots in chronological order.
     */
    fun getSessionHistory(): List<SessionMetricPoint> {
        val raw = prefs.getString(AppConfig.PREF_KEY_SESSION_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val points = ArrayList<SessionMetricPoint>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                points.add(
                    SessionMetricPoint(
                        timestampMs = obj.optLong("timestampMs", 0L),
                        track = obj.optString("track", ""),
                        wpm = obj.optInt("wpm", 0),
                        fillerCount = obj.optInt("fillerCount", 0),
                        longestPauseSeconds = obj.optDouble("longestPauseSeconds", 0.0),
                        clarityScore = obj.optInt("clarityScore", 0),
                    ),
                )
            }
            points.takeLast(AppConfig.MAX_SESSION_HISTORY_REPS)
        }.getOrDefault(emptyList())
    }

    /**
     * Appends a completed coaching rep's telemetry/clarity point, retaining the last 10 reps.
     */
    fun recordSessionMetric(point: SessionMetricPoint): List<SessionMetricPoint> {
        val updated = (getSessionHistory() + point).takeLast(AppConfig.MAX_SESSION_HISTORY_REPS)
        val array = JSONArray()
        updated.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("timestampMs", item.timestampMs)
                    put("track", item.track)
                    put("wpm", item.wpm)
                    put("fillerCount", item.fillerCount)
                    put("longestPauseSeconds", item.longestPauseSeconds)
                    put("clarityScore", item.clarityScore)
                },
            )
        }
        prefs.edit().putString(AppConfig.PREF_KEY_SESSION_HISTORY, array.toString()).apply()
        return updated
    }

    /**
     * Records completion of a Lesson, awarding full XP on first completion (or +5 practice XP on
     * repeat completion) and persisting updated lesson IDs and XP.
     *
     * @param lesson Completed Lesson model.
     * @return LessonCompletionUpdate summarizing updated set, total XP, earned XP, and crown status.
     */
    fun recordLessonCompleted(lesson: Lesson): LessonCompletionUpdate {
        val currentCompleted = getCompletedLessonIds()
        val currentXp = getTotalXp()
        SpeakStreakLogger.logFunctionCall(
            fn = "ProgressStore.recordLessonCompleted",
            params = mapOf(
                "lessonId" to lesson.id,
                "track" to lesson.track.name,
                "alreadyCompleted" to (lesson.id in currentCompleted),
            ),
        )

        val update = computeCompletionUpdate(
            existingCompletedIds = currentCompleted,
            existingTotalXp = currentXp,
            lesson = lesson,
        )

        prefs.edit()
            .putStringSet(AppConfig.PREF_KEY_COMPLETED_LESSONS, update.completedLessonIds)
            .putInt(AppConfig.PREF_KEY_TOTAL_XP, update.totalXp)
            .apply()

        return update
    }

    companion object {
        private const val REPEAT_PRACTICE_XP: Int = 5

        /**
         * Pure state-transition helper computing updated completed IDs, XP reward, and Unit Crown
         * unlock status for a completed Lesson.
         *
         * @param existingCompletedIds Previously completed lesson IDs.
         * @param existingTotalXp Current cumulative XP before this completion.
         * @param lesson Completed Lesson definition.
         * @return Computed LessonCompletionUpdate.
         */
        fun computeCompletionUpdate(
            existingCompletedIds: Set<String>,
            existingTotalXp: Int,
            lesson: Lesson,
        ): LessonCompletionUpdate {
            SpeakStreakLogger.logFunctionCall(
                fn = "ProgressStore.computeCompletionUpdate",
                params = mapOf(
                    "lessonId" to lesson.id,
                    "existingCount" to existingCompletedIds.size,
                    "existingTotalXp" to existingTotalXp,
                ),
            )
            val isFirstTime = lesson.id !in existingCompletedIds
            val earnedXp = if (isFirstTime) lesson.xpReward else REPEAT_PRACTICE_XP
            val updatedIds = existingCompletedIds + lesson.id
            val updatedTotal = existingTotalXp.coerceAtLeast(0) + earnedXp
            return LessonCompletionUpdate(
                completedLessonIds = updatedIds,
                totalXp = updatedTotal,
                xpEarnedThisRep = earnedXp,
                unlockedCrownNow = isFirstTime && lesson.awardsCrown,
            )
        }

        /**
         * Counts how many of the 4 lessons in a CareerTrack have been completed.
         *
         * @param track Target CareerTrack.
         * @param completedIds Set of completed lesson IDs.
         * @return Count in 0..4.
         */
        fun completedCountForTrack(track: CareerTrack, completedIds: Set<String>): Int {
            SpeakStreakLogger.logFunctionCall(
                fn = "ProgressStore.completedCountForTrack",
                params = mapOf("track" to track.name),
            )
            return LessonCatalog.getLessonsForTrack(track).count { it.id in completedIds }
        }

        /**
         * Determines whether the Unit Crown (Lesson 4 Boss Roleplay) is unlocked for a CareerTrack.
         *
         * @param track Target CareerTrack.
         * @param completedIds Set of completed lesson IDs.
         * @return True when the track's crown-awarding boss lesson is in completedIds.
         */
        fun isUnitCrownUnlocked(track: CareerTrack, completedIds: Set<String>): Boolean {
            SpeakStreakLogger.logFunctionCall(
                fn = "ProgressStore.isUnitCrownUnlocked",
                params = mapOf("track" to track.name),
            )
            return LessonCatalog.getLessonsForTrack(track)
                .any { it.awardsCrown && it.id in completedIds }
        }
    }
}
