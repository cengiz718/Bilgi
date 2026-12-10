package com.bilgebahce.core.data.curriculum

import com.bilgebahce.core.model.Difficulty
import com.bilgebahce.core.model.Question

class AdaptiveDifficultyEngine {
    private var consecutiveCorrect = 0
    private var consecutiveWrong = 0
    var currentDifficulty: Difficulty = Difficulty.EASY
        private set

    fun recordAnswer(isCorrect: Boolean): Difficulty {
        if (isCorrect) {
            consecutiveCorrect++
            consecutiveWrong = 0
            if (consecutiveCorrect >= 2) {
                currentDifficulty = when (currentDifficulty) {
                    Difficulty.EASY -> Difficulty.MEDIUM
                    Difficulty.MEDIUM -> Difficulty.HARD
                    Difficulty.HARD -> Difficulty.HARD
                }
                consecutiveCorrect = 0
            }
        } else {
            consecutiveWrong++
            consecutiveCorrect = 0
            if (consecutiveWrong >= 2) {
                currentDifficulty = when (currentDifficulty) {
                    Difficulty.HARD -> Difficulty.MEDIUM
                    Difficulty.MEDIUM -> Difficulty.EASY
                    Difficulty.EASY -> Difficulty.EASY
                }
                consecutiveWrong = 0
            }
        }
        return currentDifficulty
    }

    fun pickNextQuestion(pool: List<Question>, askedIds: Set<String>): Question? {
        val remaining = pool.filterNot { it.id in askedIds }
        if (remaining.isEmpty()) return null
        return remaining.firstOrNull { it.difficulty == currentDifficulty }
            ?: remaining.minByOrNull { kotlin.math.abs(it.difficulty.level - currentDifficulty.level) }
    }
}
