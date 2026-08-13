package com.victorenache.habito.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A record that a habit was performed on a given day.
 *
 * For MULTIPLE_PER_DAY habits, one entry per day holds a [count]
 * (e.g. drank water 5 times today -> count = 5).
 * For DAILY and WEEKLY habits, count is simply 1.
 *
 * Represents one row in the "habit_entries" table.
 */

@Entity(
    tableName = "habit_entries",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId")]
)
data class HabitEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val habitId: Long,

    val epochDay: Long,

    val count: Int,

    // Exact moment of the check-in (epoch milliseconds), for time-of-day badges.
    val timestamp: Long
)
