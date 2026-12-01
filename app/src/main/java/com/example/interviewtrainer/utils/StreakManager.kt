package com.example.interviewtrainer.utils

import android.content.Context
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class StreakState(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isCompletedToday: Boolean = false,
    val hoursLeftToday: Long = 0,
    val minutesLeftToday: Long = 0,
    val hasStreakFreeze: Boolean = true
)

class StreakManager(context: Context) {

    private val prefs = context.getSharedPreferences("interview_streak_prefs", Context.MODE_PRIVATE)
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun getStreakState(): StreakState {
        val today = LocalDate.now()
        val lastDateStr = prefs.getString("last_completed_date", null)
        var current = prefs.getInt("current_streak", 0)
        val best = prefs.getInt("best_streak", 0)
        var hasFreeze = prefs.getBoolean("has_streak_freeze", true)

        var completedToday = false

        if (lastDateStr != null) {
            val lastDate = LocalDate.parse(lastDateStr, formatter)
            val daysBetween = Duration.between(lastDate.atStartOfDay(), today.atStartOfDay()).toDays()

            when {
                daysBetween == 0L -> {
                    completedToday = true
                }
                daysBetween == 1L -> {
                    // Încă activ, așteaptă sesiunea de azi
                    completedToday = false
                }
                daysBetween == 2L && hasFreeze && current > 0 -> {
                    // Folosește automat Streak Freeze pentru ziua ratată ieri
                    hasFreeze = false
                    prefs.edit()
                        .putBoolean("has_streak_freeze", false)
                        .putString("last_completed_date", today.minusDays(1).format(formatter))
                        .apply()
                }
                else -> {
                    // Streak pierdut
                    current = 0
                    prefs.edit().putInt("current_streak", 0).apply()
                }
            }
        }

        val now = LocalDateTime.now()
        val endOfDay = LocalDateTime.of(today, LocalTime.MAX)
        val remaining = Duration.between(now, endOfDay)

        return StreakState(
            currentStreak = current,
            bestStreak = best,
            isCompletedToday = completedToday,
            hoursLeftToday = remaining.toHours(),
            minutesLeftToday = remaining.toMinutes() % 60,
            hasStreakFreeze = hasFreeze
        )
    }

    /**
     * Se apelează când utilizatorul termină un interviu sau Daily Warmup.
     * Returnează noua stare a streak-ului.
     */
    fun recordActivityToday(): StreakState {
        val state = getStreakState()
        if (state.isCompletedToday) return state

        val today = LocalDate.now()
        val newStreak = state.currentStreak + 1
        val newBest = maxOf(state.bestStreak, newStreak)

        // Reîncarcă Streak Freeze la fiecare 7 zile consecutive
        val grantFreeze = if (newStreak % 7 == 0) true else state.hasStreakFreeze

        prefs.edit()
            .putString("last_completed_date", today.format(formatter))
            .putInt("current_streak", newStreak)
            .putInt("best_streak", newBest)
            .putBoolean("has_streak_freeze", grantFreeze)
            .apply()

        return getStreakState()
    }
}