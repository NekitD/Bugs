package com.example.myapplication.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "players",
    indices = [Index(value = ["name"], unique = true)]
)
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: String,
    val course: String,
    val difficulty: Int,
    val birthDate: String,
    val zodiacSign: String,

    @ColumnInfo(defaultValue = "0") val level1Done: Boolean = false,
    @ColumnInfo(defaultValue = "0") val level2Done: Boolean = false,
    @ColumnInfo(defaultValue = "0") val level3Done: Boolean = false
) {
    fun isLevelDone(level: Int): Boolean = when (level) {
        1 -> level1Done
        2 -> level2Done
        3 -> level3Done
        else -> false
    }

    fun isLevelUnlocked(level: Int): Boolean = when (level) {
        1 -> true
        2 -> level1Done
        3 -> level2Done
        else -> false
    }

    fun withLevelDone(level: Int): PlayerEntity = when (level) {
        1 -> copy(level1Done = true)
        2 -> copy(level2Done = true)
        3 -> copy(level3Done = true)
        else -> this
    }
}