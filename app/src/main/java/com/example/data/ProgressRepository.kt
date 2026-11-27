package com.example.data

import com.example.data.local.CustomUnitNoteEntity
import com.example.data.local.ProgressDao
import com.example.data.local.ProgressRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class ProgressSummary(
    val completedCount: Int = 0,
    val averageScore: Double = 0.0,
    val listeningCount: Int = 0,
    val speakingCount: Int = 0,
    val grammarCount: Int = 0,
    val recentRecords: List<ProgressRecordEntity> = emptyList()
)

class ProgressRepository(private val dao: ProgressDao) {

    val progressSummary: Flow<ProgressSummary> = dao.observeAllRecords().map { records ->
        val avg = if (records.isEmpty()) 0.0 else records.map { it.scoreOutOf10 }.average()
        ProgressSummary(
            completedCount = records.size,
            averageScore = avg,
            listeningCount = records.count { it.skillType == "LISTENING" },
            speakingCount = records.count { it.skillType == "SPEAKING" },
            grammarCount = records.count { it.skillType == "GRAMMAR" },
            recentRecords = records.take(20)
        )
    }

    val customNotesMap: Flow<Map<String, String>> = dao.observeCustomNotes().map { list ->
        list.associate { it.unitId to it.customText }
    }

    suspend fun recordCompletion(
        skillType: String,
        unitTitle: String,
        levelLabel: String,
        scoreOutOf10: Double,
        summary: String
    ) {
        dao.insertRecord(
            ProgressRecordEntity(
                skillType = skillType,
                unitTitle = unitTitle,
                levelLabel = levelLabel,
                scoreOutOf10 = scoreOutOf10.coerceIn(0.0, 10.0),
                summary = summary
            )
        )
    }

    suspend fun saveCustomNote(unitId: String, text: String) {
        dao.upsertCustomNote(
            CustomUnitNoteEntity(
                unitId = unitId,
                customText = text.trim()
            )
        )
    }

    suspend fun clearAllProgress() {
        dao.clearAllRecords()
    }
}
