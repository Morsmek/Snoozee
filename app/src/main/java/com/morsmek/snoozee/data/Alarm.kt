package com.morsmek.snoozee.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    // Comma-separated: "MON,TUE,WED,THU,FRI,SAT,SUN" or empty for one-time
    val daysOfWeek: String = ""
) {
    fun getDisplayTime(): String {
        val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
        val m = minute.toString().padStart(2, '0')
        val amPm = if (hour < 12) "AM" else "PM"
        return "$h:$m $amPm"
    }

    fun getRepeatLabel(): String {
        if (daysOfWeek.isEmpty()) return "One time"
        val days = daysOfWeek.split(",")
        if (days.size == 7) return "Every day"
        val weekdays = listOf("MON", "TUE", "WED", "THU", "FRI")
        val weekend = listOf("SAT", "SUN")
        return when {
            days.containsAll(weekdays) && days.size == 5 -> "Weekdays"
            days.containsAll(weekend) && days.size == 2 -> "Weekends"
            else -> days.joinToString(", ") { it.take(3) }
        }
    }
}
