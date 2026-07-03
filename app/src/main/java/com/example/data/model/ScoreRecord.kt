package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "score_records")
data class ScoreRecord(
    @PrimaryKey val category: String, // "Language", "Animals", "Science", "Mathematics"
    val dateString: String,           // Format: YYYY-MM-DD
    val completedCount: Int,          // Total questions answered today (max 5)
    val correctCount: Int,            // Correctly answered count
    val answeredIdsCsv: String        // CSV list of item IDs answered today, e.g., "3,4,12"
)
