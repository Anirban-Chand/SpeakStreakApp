/*
 * Feature: Path, Per-Path XP, Enrollment & Theme Local Persistence Store (ProgressStore)
 *
 * Detailed Overview:
 * Persists SpeakStreak's progression and preferences on-device in SharedPreferences using keys
 * centralized in AppConfig (PROGRESS_PREFS_NAME):
 * 1. Completed Lesson IDs & Per-Path Indices: Tracks both flat lesson IDs and
 *    `Map<CareerTrack, Set<Int>>` (0-based indices) for sequential unlocking.
 * 2. Per-Path XP Map (`Map<CareerTrack, Int>`): Credits XP strictly to the active learning path,
 *    migrating any legacy global XP cleanly on first read.
 * 3. Enrolled Paths (`Set<CareerTrack>`): Tracks all paths enrolled by the learner (always at
 *    least the active path).
 * 4. Theme, Operator Identity & Metrics History: Persists Light/Dark preference, speaker_id,
 *    default role track, default landing mode, and last 10 coaching reps.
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
 * Reactive theme preference persisted in ProgressStore (`LIGHT` or `DARK`).
 */
enum class ThemePreference(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
}

/**
 * Snapshot returned after recording a completed lesson in ProgressStore.
 */
data class LessonCompletionUpdate(
    val completedLessonIds: Set<String>,
    val totalXp: Int,
    val xpEarnedThisRep: Int,
    val unlockedCrownNow: Boolean,
    val xpByPath: Map<CareerTrack, Int> = emptyMap(),
    val enrolledPaths: Set<CareerTrack> = emptySet(),
    val completedLessonsByPath: Map<CareerTrack, Set<Int>> = emptyMap(),
)

/**
 * SharedPreferences store persisting per-path XP, enrolled paths, sequential completions, and prefs.
 */
class ProgressStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        AppConfig.PROGRESS_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun getCompletedLessonIds(): Set<String> {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getCompletedLessonIds")
        return prefs.getStringSet(AppConfig.PREF_KEY_COMPLETED_LESSONS, emptySet())
            ?.toSet()
            .orEmpty()
    }

    /**
     * Reads the active learning path's XP total (migrating legacy global XP on first read).
     */
    fun getTotalXp(): Int {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getTotalXp")
        val active = getActiveDomain()
        return getXpByPath()[active] ?: 0
    }

    fun getXpForPath(track: CareerTrack): Int = getXpByPath()[track] ?: 0

    /**
     * Reads per-path XP (`Map<CareerTrack, Int>`). Gracefully migrates legacy `PREF_KEY_TOTAL_XP`
     * into the active path if `PREF_KEY_XP_BY_PATH` does not exist yet.
     */
    fun getXpByPath(): Map<CareerTrack, Int> {
        val raw = prefs.getString(AppConfig.PREF_KEY_XP_BY_PATH, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val obj = JSONObject(raw)
                val map = LinkedHashMap<CareerTrack, Int>()
                CareerTrack.entries.forEach { track ->
                    val xp = obj.optInt(track.name, 0).coerceAtLeast(0)
                    if (xp > 0) map[track] = xp
                }
                map
            }.getOrNull()
            if (parsed != null) return parsed
        }

        val legacyXp = prefs.getInt(AppConfig.PREF_KEY_TOTAL_XP, 0).coerceAtLeast(0)
        val migrated = LinkedHashMap<CareerTrack, Int>()
        if (legacyXp > 0) {
            migrated[getActiveDomain()] = legacyXp
            saveXpByPath(migrated)
        }
        return migrated
    }

    /**
     * Reads persisted enrolled paths, always ensuring at least `activePathId` is enrolled.
     */
    fun getEnrolledPaths(): Set<CareerTrack> {
        val active = getActiveDomain()
        val rawSet = prefs.getStringSet(AppConfig.PREF_KEY_ENROLLED_PATHS, null)
        val resolved = LinkedHashSet<CareerTrack>()
        rawSet?.forEach { name ->
            CareerTrack.entries.firstOrNull { it.name == name }?.let { resolved.add(it) }
        }
        getXpByPath().forEach { (track, xp) ->
            if (xp > 0) resolved.add(track)
        }
        resolved.add(active)
        if (rawSet == null || resolved.map { it.name }.toSet() != rawSet) {
            saveEnrolledPaths(resolved)
        }
        return resolved
    }

    /**
     * Enrolls a learning path if not already enrolled and returns the updated set.
     */
    fun enrollPath(track: CareerTrack): Set<CareerTrack> {
        val updated = LinkedHashSet(getEnrolledPaths())
        if (updated.add(track)) {
            saveEnrolledPaths(updated)
        }
        return updated
    }

    /**
     * Reads `Map<CareerTrack, Set<Int>>` of 0-based completed lesson indices per path.
     * Migrates legacy flat `completedLessonIds` cleanly on first read.
     */
    fun getCompletedLessonsByPath(): Map<CareerTrack, Set<Int>> {
        val raw = prefs.getString(AppConfig.PREF_KEY_COMPLETED_LESSONS_BY_PATH, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val obj = JSONObject(raw)
                val result = LinkedHashMap<CareerTrack, Set<Int>>()
                CareerTrack.entries.forEach { track ->
                    val arr = obj.optJSONArray(track.name)
                    if (arr != null) {
                        val indices = LinkedHashSet<Int>()
                        for (i in 0 until arr.length()) {
                            val idx = arr.optInt(i, -1)
                            if (idx >= 0) indices.add(idx)
                        }
                        if (indices.isNotEmpty()) result[track] = indices
                    }
                }
                result
            }.getOrNull()
            if (parsed != null) return parsed
        }

        val legacyIds = getCompletedLessonIds()
        val migrated = LinkedHashMap<CareerTrack, Set<Int>>()
        if (legacyIds.isNotEmpty()) {
            CareerTrack.entries.forEach { track ->
                val indices = LessonCatalog.getLessonsForTrack(track)
                    .mapIndexedNotNull { idx, lesson ->
                        if (lesson.id in legacyIds) idx else null
                    }
                    .toSet()
                if (indices.isNotEmpty()) migrated[track] = indices
            }
            saveCompletedLessonsByPath(migrated)
        }
        return migrated
    }

    /**
     * Returns true if the given 0-based `lessonIndex` in `pathId` is unlocked.
     * Respects `AppConfig.UNLOCK_ALL_LESSONS_FOR_DEMO`.
     */
    fun isLessonUnlocked(pathId: CareerTrack, lessonIndex: Int): Boolean =
        Companion.isLessonUnlocked(pathId, lessonIndex, getCompletedLessonsByPath())

    fun getActiveDomain(): CareerTrack {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.getActiveDomain")
        val rawName = prefs.getString(AppConfig.PREF_KEY_ACTIVE_DOMAIN, CareerTrack.SALES.name)
        return CareerTrack.entries.firstOrNull { it.name == rawName } ?: CareerTrack.SALES
    }

    fun setActiveDomain(track: CareerTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "ProgressStore.setActiveDomain",
            params = mapOf("track" to track.name),
        )
        prefs.edit()
            .putString(AppConfig.PREF_KEY_ACTIVE_DOMAIN, track.name)
            .apply()
        enrollPath(track)
    }

    fun isDarkTheme(): Boolean {
        SpeakStreakLogger.logFunctionCall(fn = "ProgressStore.isDarkTheme")
        return prefs.getBoolean(AppConfig.PREF_KEY_IS_DARK_THEME, false)
    }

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
     * Reads persisted ThemePreference, defaulting to LIGHT and migrating legacy TWO_ROOMS/SYSTEM.
     */
    fun getThemePreference(): ThemePreference {
        val raw = prefs.getString(AppConfig.PREF_KEY_THEME_PREFERENCE, null)
            ?: return ThemePreference.LIGHT
        return when (raw) {
            "DARK" -> ThemePreference.DARK
            "LIGHT", "TWO_ROOMS", "SYSTEM" -> ThemePreference.LIGHT
            else -> ThemePreference.LIGHT
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit()
            .putString(AppConfig.PREF_KEY_THEME_PREFERENCE, preference.name)
            .putBoolean(AppConfig.PREF_KEY_IS_DARK_THEME, preference == ThemePreference.DARK)
            .apply()
    }

    fun getSpeakerId(): String =
        prefs.getString(AppConfig.PREF_KEY_SPEAKER_ID, AppConfig.DEFAULT_SPEAKER_ID)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: AppConfig.DEFAULT_SPEAKER_ID

    fun setSpeakerId(speakerId: String) {
        val cleaned = speakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID }
        prefs.edit().putString(AppConfig.PREF_KEY_SPEAKER_ID, cleaned).apply()
    }

    fun getDefaultOpsTrack(): OpsTrack {
        val raw = prefs.getString(AppConfig.PREF_KEY_DEFAULT_OPS_TRACK, OpsTrack.LOGISTICS.name)
        return OpsTrack.entries.firstOrNull { it.name == raw } ?: OpsTrack.LOGISTICS
    }

    fun setDefaultOpsTrack(track: OpsTrack) {
        prefs.edit().putString(AppConfig.PREF_KEY_DEFAULT_OPS_TRACK, track.name).apply()
    }

    fun getDefaultLandingMode(): SpeakingScreenMode {
        val raw = prefs.getString(AppConfig.PREF_KEY_DEFAULT_LANDING_MODE, SpeakingScreenMode.PRACTICE.name)
        return SpeakingScreenMode.entries.firstOrNull { it.name == raw } ?: SpeakingScreenMode.PRACTICE
    }

    fun setDefaultLandingMode(mode: SpeakingScreenMode) {
        prefs.edit().putString(AppConfig.PREF_KEY_DEFAULT_LANDING_MODE, mode.name).apply()
    }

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
     * Records completion of a Lesson when NOT using sample speech.
     * When `isSampleAttempt == true`, awards 0 XP and leaves progression untouched.
     */
    fun recordLessonCompleted(
        lesson: Lesson,
        isSampleAttempt: Boolean = false,
    ): LessonCompletionUpdate {
        val currentCompleted = getCompletedLessonIds()
        val currentXpMap = LinkedHashMap(getXpByPath())
        val currentEnrolled = LinkedHashSet(getEnrolledPaths())
        val currentByPath = LinkedHashMap(getCompletedLessonsByPath())
        val trackXp = currentXpMap[lesson.track] ?: 0

        if (isSampleAttempt) {
            return LessonCompletionUpdate(
                completedLessonIds = currentCompleted,
                totalXp = trackXp,
                xpEarnedThisRep = 0,
                unlockedCrownNow = false,
                xpByPath = currentXpMap,
                enrolledPaths = currentEnrolled,
                completedLessonsByPath = currentByPath,
            )
        }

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
            existingTotalXp = trackXp,
            lesson = lesson,
        )

        currentXpMap[lesson.track] = update.totalXp
        currentEnrolled.add(lesson.track)
        val lessonIndex = (lesson.stepNumber - 1).coerceAtLeast(0)
        val trackIndices = LinkedHashSet(currentByPath[lesson.track].orEmpty())
        trackIndices.add(lessonIndex)
        currentByPath[lesson.track] = trackIndices

        saveXpByPath(currentXpMap)
        saveEnrolledPaths(currentEnrolled)
        saveCompletedLessonsByPath(currentByPath)
        prefs.edit()
            .putStringSet(AppConfig.PREF_KEY_COMPLETED_LESSONS, update.completedLessonIds)
            .putInt(AppConfig.PREF_KEY_TOTAL_XP, update.totalXp)
            .apply()

        return update.copy(
            xpByPath = currentXpMap,
            enrolledPaths = currentEnrolled,
            completedLessonsByPath = currentByPath,
        )
    }

    private fun saveXpByPath(xpMap: Map<CareerTrack, Int>) {
        val obj = JSONObject()
        xpMap.forEach { (track, xp) -> obj.put(track.name, xp.coerceAtLeast(0)) }
        prefs.edit().putString(AppConfig.PREF_KEY_XP_BY_PATH, obj.toString()).apply()
    }

    private fun saveEnrolledPaths(paths: Set<CareerTrack>) {
        prefs.edit()
            .putStringSet(AppConfig.PREF_KEY_ENROLLED_PATHS, paths.map { it.name }.toSet())
            .apply()
    }

    private fun saveCompletedLessonsByPath(byPath: Map<CareerTrack, Set<Int>>) {
        val obj = JSONObject()
        byPath.forEach { (track, indices) ->
            val arr = JSONArray()
            indices.sorted().forEach { arr.put(it) }
            obj.put(track.name, arr)
        }
        prefs.edit().putString(AppConfig.PREF_KEY_COMPLETED_LESSONS_BY_PATH, obj.toString()).apply()
    }

    companion object {
        private const val REPEAT_PRACTICE_XP: Int = 5

        /**
         * Pure unlock helper: returns true when `UNLOCK_ALL_LESSONS_FOR_DEMO` is true,
         * or `lessonIndex == 0`, or `(lessonIndex - 1)` is completed in `completedLessonsByPath[pathId]`.
         */
        fun isLessonUnlocked(
            pathId: CareerTrack,
            lessonIndex: Int,
            completedLessonsByPath: Map<CareerTrack, Set<Int>>,
        ): Boolean {
            if (AppConfig.UNLOCK_ALL_LESSONS_FOR_DEMO) return true
            if (lessonIndex <= 0) return true
            val completedInPath = completedLessonsByPath[pathId].orEmpty()
            return (lessonIndex - 1) in completedInPath
        }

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

        fun completedCountForTrack(track: CareerTrack, completedIds: Set<String>): Int {
            SpeakStreakLogger.logFunctionCall(
                fn = "ProgressStore.completedCountForTrack",
                params = mapOf("track" to track.name),
            )
            return LessonCatalog.getLessonsForTrack(track).count { it.id in completedIds }
        }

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
