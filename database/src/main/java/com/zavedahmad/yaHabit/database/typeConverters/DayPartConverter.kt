package com.zavedahmad.yaHabit.database.typeConverters

import androidx.room.TypeConverter
import com.zavedahmad.yaHabit.database.enums.DayPart

class DayPartConverter {
    @TypeConverter
    fun fromDayPart(value: DayPart): String = value.name

    @TypeConverter
    fun toDayPart(value: String?): DayPart =
        DayPart.entries.firstOrNull { it.name == value } ?: DayPart.ANYTIME
}
