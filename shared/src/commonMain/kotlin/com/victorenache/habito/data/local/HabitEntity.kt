package com.victorenache.habito.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.victorenache.habito.domain.model.HabitFrequencyType

/**
 * A habit the user wants to track.
 *
 * Represents one row in the "habits" table.
 */

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)

    val id: Long = 0,

    val name: String,

    val colorHex: String,

    val frequencyType: HabitFrequencyType,

    val targetCount: Int,

    val createdAt: Long
)
