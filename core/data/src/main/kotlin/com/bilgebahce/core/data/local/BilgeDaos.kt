package com.bilgebahce.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM child_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profiles WHERE id = :id")
    suspend fun getProfileById(id: Long): ChildProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ChildProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ChildProfileEntity)

    @Query("DELETE FROM child_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM topic_progress WHERE profileId = :profileId")
    fun observeTopicProgress(profileId: Long): Flow<List<TopicProgressEntity>>

    @Query("SELECT * FROM topic_progress WHERE profileId = :profileId AND topicId = :topicId LIMIT 1")
    suspend fun getTopicProgress(profileId: Long, topicId: String): TopicProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopicProgress(progress: TopicProgressEntity)

    @Insert
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM quiz_attempts WHERE profileId = :profileId ORDER BY timestampEpochMs DESC")
    suspend fun getQuizAttempts(profileId: Long): List<QuizAttemptEntity>

    @Query("SELECT * FROM quiz_attempts WHERE profileId = :profileId AND timestampEpochMs >= :sinceEpochMs ORDER BY timestampEpochMs DESC")
    suspend fun getQuizAttemptsSince(profileId: Long, sinceEpochMs: Long): List<QuizAttemptEntity>

    @Query("SELECT COUNT(*) FROM topic_progress WHERE profileId = :profileId AND completed = 1")
    suspend fun getCompletedTopicCount(profileId: Long): Int
}

@Dao
interface UsageDao {
    @Insert
    suspend fun insertUsageSession(session: UsageSessionEntity)

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM usage_sessions WHERE profileId = :profileId AND dateIso = :dateIso")
    suspend fun getDailyMinutes(profileId: Long, dateIso: String): Int

    @Query("SELECT * FROM usage_sessions WHERE profileId = :profileId AND dateIso >= :sinceDateIso")
    suspend fun getUsageSince(profileId: Long, sinceDateIso: String): List<UsageSessionEntity>
}
