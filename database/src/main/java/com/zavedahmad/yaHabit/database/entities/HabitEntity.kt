package com.zavedahmad.yaHabit.database.entities

import androidx.compose.ui.graphics.Color
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.zavedahmad.yaHabit.database.enums.DayPart
import com.zavedahmad.yaHabit.database.enums.HabitStreakType

@Entity(tableName = "HabitTable")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id : Int = 0,
    val index: Int = 0,
    val name: String,
    val description : String= "",
    val color : Color,
    val streakType : HabitStreakType,
    val frequency :Double,
    val cycle : Int,
    @ColumnInfo(defaultValue = "1.0")
    val repetitionPerDay : Double,
    @ColumnInfo(defaultValue = "Unit")
    val measurementUnit : String,
    @ColumnInfo(defaultValue = "0")
    val isNegative : Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val isArchived : Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val reminderEnabled : Boolean = false,
    val reminderHour : Int? = null,
    val reminderMinute : Int? = null,
    @ColumnInfo(defaultValue = "'ANYTIME'")
    val dayPart: DayPart = DayPart.ANYTIME

    )

    fun HabitEntity.isCompleted(completion: HabitCompletionEntity): Boolean {
    if (completion.isSkip()) return true

    return if (this.isNegative) {
        // Negative habit (e.g., limit smoking) is "complete" (success) if logged <= target
        completion.repetitionsOnThisDay <= this.repetitionPerDay
    } else {
        // Positive habit (e.g., drink water) is "complete" (success) if logged >= target
        completion.repetitionsOnThisDay >= this.repetitionPerDay
    }
    }