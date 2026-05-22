package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interview_results")
data class InterviewResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String,
    val company: String,
    val difficulty: String,
    val timestamp: Long = System.currentTimeMillis(),
    val overallScore: Int,
    val communicationScore: Int,
    val logicScore: Int,
    val confidenceScore: Int,
    val feedbackText: String, // Full qualitative feedback markdown
    val conversationBrief: String // Brief summary of the performance
)
