package com.victorenache.habito.data.local

import androidx.room.TypeConverter
import com.victorenache.habito.domain.model.HabitFrequencyType

class Converters {

    @TypeConverter
    fun frequencyTypeToString(value: HabitFrequencyType): String = value.name

    @TypeConverter
    fun stringToFrequencyType(value: String): HabitFrequencyType =
        HabitFrequencyType.valueOf(value)
}