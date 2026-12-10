package com.bilgebahce.core.model

enum class DeviceFormFactor {
    PHONE, TABLET, TV
}

data class ChildProfile(
    val id: Long = 0,
    val name: String,
    val avatarId: String,
    val grade: Int,
    val stars: Int = 0,
    val level: Int = 1,
    val dailyStreak: Int = 0,
    val mascotOutfitId: String = "classic_rabbit",
    val lastActiveDate: String = ""
)

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val requiredStars: Int,
    val unlocked: Boolean = false
)

data class MascotOutfit(
    val id: String,
    val title: String,
    val requiredStars: Int,
    val unlocked: Boolean = false
)

data class DailyTask(
    val id: String,
    val title: String,
    val targetCount: Int,
    val currentCount: Int,
    val rewardStars: Int
) {
    val isCompleted: Boolean get() = currentCount >= targetCount
}

data class ParentSettings(
    val pinHash: String = "",
    val isPinSet: Boolean = false,
    val privacyConsentAccepted: Boolean = false,
    val dailyLimitMinutes: Int = 45,
    val bedtimeStartHour: Int = 21,
    val bedtimeEndHour: Int = 7,
    val soundEffectsEnabled: Boolean = true,
    val backgroundMusicEnabled: Boolean = false,
    val ttsAutoReadEnabled: Boolean = true,
    val englishEnabled: Boolean = true,
    val artsMusicEnabled: Boolean = true,
    val highContrastMode: Boolean = false,
    val dyslexiaFontMode: Boolean = false,
    val fontScaleMultiplier: Float = 1.0f
)

data class SubjectReport(
    val subject: Subject,
    val totalAnswered: Int,
    val correctCount: Int,
    val minutesSpent: Int
) {
    val accuracyPercent: Int
        get() = if (totalAnswered == 0) 0 else (correctCount * 100) / totalAnswered
}

data class ParentReportSummary(
    val childName: String,
    val weeklyMinutes: Int,
    val completedTopicsCount: Int,
    val overallAccuracyPercent: Int,
    val subjectReports: List<SubjectReport>,
    val recommendations: List<String>
)
