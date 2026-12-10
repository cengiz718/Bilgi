package com.bilgebahce.core.data.repository

import com.bilgebahce.core.data.curriculum.CurriculumAssetLoader
import com.bilgebahce.core.data.local.ChildProfileEntity
import com.bilgebahce.core.data.local.ProfileDao
import com.bilgebahce.core.data.local.ProgressDao
import com.bilgebahce.core.data.local.QuizAttemptEntity
import com.bilgebahce.core.data.local.TopicProgressEntity
import com.bilgebahce.core.data.local.UsageDao
import com.bilgebahce.core.data.local.UsageSessionEntity
import com.bilgebahce.core.data.prefs.ParentPreferencesDataStore
import com.bilgebahce.core.model.Badge
import com.bilgebahce.core.model.ChildProfile
import com.bilgebahce.core.model.LessonTopic
import com.bilgebahce.core.model.MascotOutfit
import com.bilgebahce.core.model.ParentReportSummary
import com.bilgebahce.core.model.Question
import com.bilgebahce.core.model.Subject
import com.bilgebahce.core.model.SubjectReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val profileDao: ProfileDao,
    private val prefs: ParentPreferencesDataStore
) {
    val activeProfileId: Flow<Long> = prefs.activeProfileId

    fun observeProfiles(): Flow<List<ChildProfile>> = profileDao.observeProfiles().map { list ->
        list.map { it.toModel() }
    }

    suspend fun createProfile(name: String, avatarId: String, grade: Int): Long {
        val id = profileDao.insertProfile(
            ChildProfileEntity(
                name = name.trim(),
                avatarId = avatarId,
                grade = grade.coerceIn(1, 4),
                stars = 0,
                level = 1,
                dailyStreak = 1,
                lastActiveDate = todayIso()
            )
        )
        prefs.setActiveProfileId(id)
        return id
    }

    suspend fun selectProfile(id: Long) {
        prefs.setActiveProfileId(id)
    }

    suspend fun getProfile(id: Long): ChildProfile? = profileDao.getProfileById(id)?.toModel()

    suspend fun addStars(profileId: Long, deltaStars: Int) {
        val current = profileDao.getProfileById(profileId) ?: return
        val newStars = (current.stars + deltaStars).coerceAtLeast(0)
        val newLevel = (newStars / 25) + 1
        val today = todayIso()
        val newStreak = when (daysBetween(current.lastActiveDate, today)) {
            null -> maxOf(1, current.dailyStreak)
            0 -> maxOf(1, current.dailyStreak)
            1 -> current.dailyStreak + 1
            else -> 1
        }
        profileDao.updateProfile(
            current.copy(
                stars = newStars,
                level = newLevel,
                dailyStreak = newStreak,
                lastActiveDate = today
            )
        )
    }

    suspend fun equipOutfit(profileId: Long, outfitId: String) {
        val current = profileDao.getProfileById(profileId) ?: return
        profileDao.updateProfile(current.copy(mascotOutfitId = outfitId))
    }

    fun getBadgesForStars(stars: Int): List<Badge> = listOf(
        Badge("first_step", "İlk Adım", "İlk 5 yıldızını kazandın!", 5, stars >= 5),
        Badge("curious_explorer", "Meraklı Kâşif", "20 yıldıza ulaştın!", 20, stars >= 20),
        Badge("math_friend", "Sayı Dostu", "40 yıldızla harika gidiyorsun!", 40, stars >= 40),
        Badge("bookworm", "Bilge Okur", "75 yıldız topladın!", 75, stars >= 75),
        Badge("super_learner", "Süper Öğrenci", "120 yıldızla parlıyorsun!", 120, stars >= 120)
    )

    fun getOutfitsForStars(stars: Int): List<MascotOutfit> = listOf(
        MascotOutfit("classic_rabbit", "Bilge Tavşan", 0, true),
        MascotOutfit("astronaut_rabbit", "Uzay Kâşifi", 15, stars >= 15),
        MascotOutfit("painter_rabbit", "Ressam Pati", 35, stars >= 35),
        MascotOutfit("scientist_rabbit", "Bilim İnsanı", 60, stars >= 60)
    )

    private fun ChildProfileEntity.toModel() = ChildProfile(
        id = id,
        name = name,
        avatarId = avatarId,
        grade = grade,
        stars = stars,
        level = level,
        dailyStreak = dailyStreak,
        mascotOutfitId = mascotOutfitId,
        lastActiveDate = lastActiveDate
    )

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Whole calendar days from [fromIso] to [toIso]; null if [fromIso] is blank or unparseable. */
    private fun daysBetween(fromIso: String, toIso: String): Int? {
        if (fromIso.isBlank()) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val from = fmt.parse(fromIso)?.time ?: return null
            val to = fmt.parse(toIso)?.time ?: return null
            // Math.round absorbs DST shifts (23h/25h days)
            Math.round((to - from) / 86_400_000.0).toInt()
        } catch (e: java.text.ParseException) {
            null
        }
    }
}

@Singleton
class CurriculumRepository @Inject constructor(
    private val loader: CurriculumAssetLoader,
    private val progressDao: ProgressDao
) {
    suspend fun getTopics(grade: Int, subject: Subject): List<LessonTopic> =
        loader.loadGrade(grade).topics.filter { it.subject == subject }

    suspend fun getQuestions(grade: Int, subject: Subject): List<Question> =
        loader.loadGrade(grade).questions.filter { it.subject == subject }

    suspend fun getAllQuestionsForGrade(grade: Int): List<Question> =
        loader.loadGrade(grade).questions

    fun observeTopicProgress(profileId: Long) = progressDao.observeTopicProgress(profileId)

    suspend fun recordQuizAttempt(
        profileId: Long,
        subject: Subject,
        topicId: String,
        difficultyLevel: Int,
        isCorrect: Boolean
    ) {
        progressDao.insertQuizAttempt(
            QuizAttemptEntity(
                profileId = profileId,
                subjectName = subject.name,
                topicId = topicId,
                difficultyLevel = difficultyLevel,
                isCorrect = isCorrect,
                timestampEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun markTopicCompleted(profileId: Long, topicId: String, subject: Subject, accuracy: Int) {
        val existing = progressDao.getTopicProgress(profileId, topicId)
        val best = maxOf(existing?.bestAccuracyPercent ?: 0, accuracy)
        progressDao.upsertTopicProgress(
            TopicProgressEntity(
                id = existing?.id ?: 0,
                profileId = profileId,
                topicId = topicId,
                subjectName = subject.name,
                completed = true,
                bestAccuracyPercent = best
            )
        )
    }
}

@Singleton
class ParentReportRepository @Inject constructor(
    private val profileDao: ProfileDao,
    private val progressDao: ProgressDao,
    private val usageDao: UsageDao
) {
    suspend fun logMinutes(profileId: Long, subject: Subject, minutes: Int) {
        if (minutes <= 0) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        usageDao.insertUsageSession(
            UsageSessionEntity(
                profileId = profileId,
                subjectName = subject.name,
                dateIso = today,
                durationMinutes = minutes
            )
        )
    }

    suspend fun getTodayMinutes(profileId: Long): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return usageDao.getDailyMinutes(profileId, today)
    }

    suspend fun getWeeklyReport(profileId: Long): ParentReportSummary {
        val profile = profileDao.getProfileById(profileId)
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
        val sinceIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        val usages = usageDao.getUsageSince(profileId, sinceIso)
        val sinceEpochMs = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val attempts = progressDao.getQuizAttemptsSince(profileId, sinceEpochMs)
        val completedTopics = progressDao.getCompletedTopicCount(profileId)

        val subjectReports = Subject.entries.map { subject ->
            val subAttempts = attempts.filter { it.subjectName == subject.name }
            val subMinutes = usages.filter { it.subjectName == subject.name }.sumOf { it.durationMinutes }
            SubjectReport(
                subject = subject,
                totalAnswered = subAttempts.size,
                correctCount = subAttempts.count { it.isCorrect },
                minutesSpent = subMinutes
            )
        }.filter { it.totalAnswered > 0 || it.minutesSpent > 0 }

        val totalAnswered = attempts.size
        val totalCorrect = attempts.count { it.isCorrect }
        val overallAcc = if (totalAnswered == 0) 0 else (totalCorrect * 100) / totalAnswered
        val weeklyMin = usages.sumOf { it.durationMinutes }

        val recommendations = buildList {
            subjectReports.filter { it.totalAnswered >= 3 && it.accuracyPercent < 65 }.forEach { weak ->
                add("Bu hafta ${weak.subject.displayNameTr} dersinde biraz zorlandı (%${weak.accuracyPercent}). Günde 5 dakikalık tekrar modu önerilir.")
            }
            subjectReports.filter { it.totalAnswered >= 3 && it.accuracyPercent >= 85 }.forEach { strong ->
                add("${strong.subject.displayNameTr} alanında çok başarılı (%${strong.accuracyPercent})! Bir üst zorlukta alıştırmalarla destekleyebilirsiniz.")
            }
            if (isEmpty()) {
                add("Henüz yeterli alıştırma verisi oluşmadı. Çocuğunuzla günde 15-20 dakikalık kısa oturumlar yapabilirsiniz.")
            }
        }

        return ParentReportSummary(
            childName = profile?.name ?: "Öğrenci",
            weeklyMinutes = weeklyMin,
            completedTopicsCount = completedTopics,
            overallAccuracyPercent = overallAcc,
            subjectReports = subjectReports,
            recommendations = recommendations
        )
    }
}
