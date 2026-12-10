package com.bilgebahce.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "child_profiles")
data class ChildProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarId: String,
    val grade: Int,
    val stars: Int = 0,
    val level: Int = 1,
    val dailyStreak: Int = 0,
    val mascotOutfitId: String = "classic_rabbit",
    val lastActiveDate: String = ""
)

@Entity(tableName = "topic_progress")
data class TopicProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val topicId: String,
    val subjectName: String,
    val completed: Boolean,
    val bestAccuracyPercent: Int
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val subjectName: String,
    val topicId: String,
    val difficultyLevel: Int,
    val isCorrect: Boolean,
    val timestampEpochMs: Long
)

@Entity(tableName = "usage_sessions")
data class UsageSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val subjectName: String,
    val dateIso: String,
    val durationMinutes: Int
)
