package com.example.data.local

import androidx.room.*
import com.example.data.model.QuizItem
import com.example.data.model.ScoreRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {
    // Quiz Items Queries
    @Query("SELECT * FROM quiz_items ORDER BY id DESC")
    fun getAllQuizItemsFlow(): Flow<List<QuizItem>>

    @Query("SELECT * FROM quiz_items WHERE id = :id LIMIT 1")
    suspend fun getQuizItemById(id: Int): QuizItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizItem(item: QuizItem): Long

    @Update
    suspend fun updateQuizItem(item: QuizItem)

    @Delete
    suspend fun deleteQuizItem(item: QuizItem)

    @Query("DELETE FROM quiz_items WHERE id = :id")
    suspend fun deleteQuizItemById(id: Int)

    // Score Records Queries
    @Query("SELECT * FROM score_records")
    fun getAllScoreRecordsFlow(): Flow<List<ScoreRecord>>

    @Query("SELECT * FROM score_records WHERE category = :category LIMIT 1")
    suspend fun getScoreRecordByCategory(category: String): ScoreRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScoreRecord(record: ScoreRecord)

    @Query("DELETE FROM score_records")
    suspend fun clearScoreRecords()
}
