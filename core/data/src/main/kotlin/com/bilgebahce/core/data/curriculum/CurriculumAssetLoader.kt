package com.bilgebahce.core.data.curriculum

import android.content.Context
import android.util.LruCache
import com.bilgebahce.core.model.CurriculumBundle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurriculumAssetLoader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    // Keep at most 2 grade bundles in memory to stay lightweight on 1-2GB RAM Mi Box devices
    private val cache = LruCache<Int, CurriculumBundle>(2)

    suspend fun loadGrade(grade: Int): CurriculumBundle = withContext(Dispatchers.IO) {
        val safeGrade = grade.coerceIn(1, 4)
        cache.get(safeGrade)?.let { return@withContext it }
        val fileName = "curriculum/grade_${safeGrade}.json"
        val raw = context.assets.open(fileName).bufferedReader().use { it.readText() }
        val bundle = json.decodeFromString(CurriculumBundle.serializer(), raw)
        cache.put(safeGrade, bundle)
        bundle
    }
}
