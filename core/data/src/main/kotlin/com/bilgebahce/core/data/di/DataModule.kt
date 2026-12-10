package com.bilgebahce.core.data.di

import android.content.Context
import androidx.room.Room
import com.bilgebahce.core.data.local.BilgeDatabase
import com.bilgebahce.core.data.local.ProfileDao
import com.bilgebahce.core.data.local.ProgressDao
import com.bilgebahce.core.data.local.UsageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BilgeDatabase =
        Room.databaseBuilder(context, BilgeDatabase::class.java, "bilgebahce.db")
            // No destructive fallback: child progress must never be wiped silently.
            // Add a Migration(from, to) here whenever the schema version is bumped.
            .build()

    @Provides fun provideProfileDao(db: BilgeDatabase): ProfileDao = db.profileDao()
    @Provides fun provideProgressDao(db: BilgeDatabase): ProgressDao = db.progressDao()
    @Provides fun provideUsageDao(db: BilgeDatabase): UsageDao = db.usageDao()
}
