package com.victorenache.habito.data.local

import androidx.room.TypeConverter
import com.victorenache.habito.domain.model.HabitFrequencyType

class Converters {

    @TypeConverter
    fun frequencyTypeToString(value: HabitFrequencyType): String = value.name

    @TypeConverter
    fun stringToFrequencyType(value: String): HabitFrequencyType =
        HabitFrequencyType.valueOf(value)

    @TypeConverter
    fun intListToString(value: List<Int>): String = value.joinToString(",")

    @TypeConverter
    fun stringToIntList(value: String): List<Int> =
        if (value.isBlank()) emptyList()
        else value.split(",").map { it.toInt() }
}