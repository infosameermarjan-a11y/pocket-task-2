package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_items")
data class QuizItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // "Language", "Animals", "Science", "Mathematics"
    val difficulty: String, // "Easy", "Medium", "Hard"
    val questionText: String, // Prompt, description or equation
    val correctAnswer: String,
    val wrongAnswer1: String,
    val wrongAnswer2: String,
    val wrongAnswer3: String,
    val isCustom: Boolean = false,
    val isMastered: Boolean = false
) {
    // Returns list of 4 choices, shuffled or deterministically ordered
    fun getChoices(shuffled: Boolean = true): List<String> {
        val list = listOf(correctAnswer, wrongAnswer1, wrongAnswer2, wrongAnswer3)
        return if (shuffled) list.shuffled() else list
    }
}
