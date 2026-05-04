package com.solucionesmoviles.habititem

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val weeklyGoal: Int,
    val completedDates: List<String> = emptyList()
) {
    fun isCompletedToday(today: String): Boolean {
        return completedDates.contains(today)
    }

    fun calculateStreak(today: LocalDate): Int {
        if (completedDates.isEmpty()) return 0

        val parsedDates = completedDates.map { LocalDate.parse(it) }.sortedDescending()
        var streak = 0
        var currentDateToCheck = today

        if (!parsedDates.contains(today)) {
            currentDateToCheck = today.minusDays(1)
        }

        for (date in parsedDates) {
            if (date == currentDateToCheck) {
                streak++
                currentDateToCheck = currentDateToCheck.minusDays(1)
            } else if (date.isBefore(currentDateToCheck)) {
                break
            }
        }
        return streak
    }
}