package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress_records ORDER BY timestampMillis DESC")
    fun observeAllRecords(): Flow<List<ProgressRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: ProgressRecordEntity)

    @Query("DELETE FROM progress_records")
    suspend fun clearAllRecords()

    @Query("SELECT * FROM custom_unit_notes")
    fun observeCustomNotes(): Flow<List<CustomUnitNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomNote(note: CustomUnitNoteEntity)
}
