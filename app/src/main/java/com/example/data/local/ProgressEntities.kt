package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progress_records")
data class ProgressRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillType: String, // LISTENING, SPEAKING, GRAMMAR
    val unitTitle: String,
    val levelLabel: String,
    val scoreOutOf10: Double,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_unit_notes")
data class CustomUnitNoteEntity(
    @PrimaryKey val unitId: String,
    val customText: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
