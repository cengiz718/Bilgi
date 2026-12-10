package com.bilgebahce.app

import com.bilgebahce.core.data.curriculum.AdaptiveDifficultyEngine
import com.bilgebahce.core.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveDifficultyTest {
    @Test
    fun difficultyIncreasesAfterTwoCorrectAnswersAndDecreasesAfterTwoWrong() {
        val engine = AdaptiveDifficultyEngine()
        assertEquals(Difficulty.EASY, engine.currentDifficulty)

        engine.recordAnswer(true)
        engine.recordAnswer(true)
        assertEquals(Difficulty.MEDIUM, engine.currentDifficulty)

        engine.recordAnswer(false)
        engine.recordAnswer(false)
        assertEquals(Difficulty.EASY, engine.currentDifficulty)
    }
}
