package com.bilgebahce.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChildProfileEntity::class,
        TopicProgressEntity::class,
        QuizAttemptEntity::class,
        UsageSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BilgeDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun progressDao(): ProgressDao
    abstract fun usageDao(): UsageDao
}
