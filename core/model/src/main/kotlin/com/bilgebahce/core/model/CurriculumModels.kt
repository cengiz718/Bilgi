package com.bilgebahce.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Subject(val displayNameTr: String, val minGrade: Int, val isOptional: Boolean = false) {
    TURKISH("Türkçe", 1),
    MATH("Matematik", 1),
    LIFE_SCIENCE("Hayat Bilgisi", 1),
    SCIENCE("Fen Bilimleri", 3),
    ENGLISH("İngilizce", 1, isOptional = true),
    ARTS_MUSIC("Görsel ve Müzik", 1)
}

@Serializable
enum class Difficulty(val level: Int, val labelTr: String) {
    EASY(1, "Kolay"),
    MEDIUM(2, "Orta"),
    HARD(3, "Zor")
}

@Serializable
data class Question(
    val id: String,
    val grade: Int,
    val subject: Subject,
    val topic: String,
    val difficulty: Difficulty,
    val questionText: String,
    val imageKey: String = "",
    val ttsText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Serializable
data class LessonTopic(
    val id: String,
    val grade: Int,
    val subject: Subject,
    val title: String,
    val summaryText: String,
    val ttsSummary: String,
    val mascotTip: String,
    val imageKey: String = ""
)

@Serializable
data class CurriculumBundle(
    val grade: Int,
    val topics: List<LessonTopic>,
    val questions: List<Question>
)
