package uz.kabir.checkeyesight.visiontest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VisionTestEngineTest {
    @Test fun twoIncorrectAnswersDoNotEndTest() {
        val engine = engine()
        repeat(2) { engine.answer(false) }
        assertFalse(engine.state.completed)
        assertEquals(0, engine.state.currentLevelIndex)
        assertEquals(LevelAnswers(0, 2), engine.state.currentAnswers)
    }

    @Test fun thirdIncorrectAnswerEndsTest() {
        val engine = engine()
        repeat(3) { engine.answer(false) }
        assertTrue(engine.state.completed)
        assertEquals(0, engine.state.currentLevelIndex)
        assertEquals(1.0f, engine.state.confirmedLogMar)
    }

    @Test fun thirdCorrectAnswerAdvancesToBetterLevel() {
        val engine = engine()
        repeat(3) { engine.answer(true) }
        assertFalse(engine.state.completed)
        assertEquals(1, engine.state.currentLevelIndex)
        assertEquals(0.9f, engine.state.confirmedLogMar)
        assertEquals(LevelAnswers(), engine.state.currentAnswers)
        assertEquals(LevelAnswers(3, 0), engine.state.levels[0])
    }

    @Test fun fewerThanThreeCorrectAnswersNeverAdvance() {
        val engine = engine()
        listOf(true, true, false).forEach(engine::answer)
        assertFalse(engine.state.completed)
        assertEquals(0, engine.state.currentLevelIndex)
        assertEquals(LevelAnswers(2, 1), engine.state.currentAnswers)
    }

    @Test fun testContinuesBeyondFiveQuestionsAcrossLevels() {
        val engine = engine()
        repeat(6) { engine.answer(true) }
        assertFalse(engine.state.completed)
        assertEquals(6, engine.state.totalAnswers)
        assertEquals(2, engine.state.currentLevelIndex)
        assertEquals(0.8f, engine.state.confirmedLogMar)
    }

    @Test fun mixedAnswersUseWhicheverThresholdIsReachedFirst() {
        val advancing = engine()
        listOf(true, false, true, false, true).forEach(advancing::answer)
        assertEquals(1, advancing.state.currentLevelIndex)
        assertFalse(advancing.state.completed)

        val ending = engine()
        listOf(true, false, false, true, false).forEach(ending::answer)
        assertEquals(0, ending.state.currentLevelIndex)
        assertEquals(LevelAnswers(2, 3), ending.state.currentAnswers)
        assertTrue(ending.state.completed)
    }

    @Test fun thirdIncorrectAnswerDoesNotRegressFromReachedLevel() {
        val engine = engine()
        repeat(3) { engine.answer(true) }
        repeat(3) { engine.answer(false) }
        assertTrue(engine.state.completed)
        assertEquals(1, engine.state.currentLevelIndex)
        assertEquals(1, engine.state.bestConfirmedLevelIndex)
        assertEquals(0.9f, engine.state.confirmedLogMar)
        assertEquals(LevelAnswers(0, 3), engine.state.currentAnswers)
    }

    @Test fun questionBankShufflesAfterExhaustionWithoutEarlyRepeats() {
        val engine = engine(bankSize = 3)
        val seen = mutableListOf<Int>()
        repeat(3) { index ->
            seen += engine.currentQuestion
            engine.answer(index == 0) // 1 correct, 2 incorrect: stay at this level
        }
        assertEquals(setOf(0, 1, 2), seen.toSet())
        assertEquals(3, seen.size)
        assertFalse(engine.state.completed)
        assertNotEquals(seen.last(), engine.currentQuestion)
        assertEquals(3, engine.questionBankSize)
    }

    @Test fun duplicateQuestionKeysAreUsedOnlyOncePerCycle() {
        val engine = VisionTestEngine(
            TestEye.LEFT, TestInput.SWIPE, listOf(1, 1, 2, 3), { it }, Random(5),
        )
        assertEquals(3, engine.questionBankSize)
        val seen = mutableSetOf<Int>()
        repeat(3) { index ->
            seen += engine.currentQuestion
            engine.answer(index == 0)
        }
        assertEquals(setOf(1, 2, 3), seen)
    }

    @Test fun highestLevelEndsWithoutExceedingArrayBounds() {
        val engine = engine()
        repeat(VisionTestEngine.LEVEL_COUNT * VisionTestEngine.REQUIRED_CORRECT_ANSWERS) {
            engine.answer(true)
        }
        assertTrue(engine.state.completed)
        assertEquals(VisionTestEngine.LEVEL_COUNT - 1, engine.state.currentLevelIndex)
        assertEquals(VisionTestEngine.LEVEL_COUNT - 1, engine.state.bestConfirmedLevelIndex)
        assertEquals(-0.3f, engine.state.confirmedLogMar)
    }

    @Test fun fragmentRecreationRestoresQuestionAndCounters() {
        val original = engine()
        listOf(true, false, true, true, false).forEach(original::answer)
        val recreated = engine(seed = 777)
        recreated.restore(original.snapshot())
        assertEquals(original.state, recreated.state)
        assertEquals(original.currentQuestion, recreated.currentQuestion)
        recreated.answer(true)
        original.answer(true)
        assertEquals(original.state, recreated.state)
        assertEquals(original.currentQuestion, recreated.currentQuestion)
    }

    @Test fun resetClearsEveryLevelAndStartsNewQuestionSchedule() {
        val engine = engine()
        repeat(3) { engine.answer(true) }
        engine.answer(false)
        engine.reset()
        assertEquals(0, engine.state.currentLevelIndex)
        assertEquals(0, engine.state.bestConfirmedLevelIndex)
        assertNull(engine.state.lastCheckedLevelIndex)
        assertEquals(0, engine.state.totalAnswers)
        assertTrue(engine.state.levels.all { it == LevelAnswers() })
        assertFalse(engine.state.completed)
    }

    @Test fun eyesRemainIndependentAndInputTypesShareScoring() {
        val leftButton = engine(eye = TestEye.LEFT)
        val leftSwipe = engine(input = TestInput.SWIPE)
        val right = engine(eye = TestEye.RIGHT)
        listOf(true, false, true, true).forEach {
            leftButton.answer(it)
            leftSwipe.answer(it)
        }
        right.answer(false)
        assertEquals(leftButton.state.confirmedLogMar, leftSwipe.state.confirmedLogMar)
        assertEquals(leftButton.state.levels, leftSwipe.state.levels)
        assertEquals(0.9f, leftButton.state.confirmedLogMar)
        assertEquals(1.0f, right.state.confirmedLogMar)
    }

    private fun engine(
        eye: TestEye = TestEye.LEFT,
        input: TestInput = TestInput.BUTTON,
        bankSize: Int = 10,
        seed: Int = 42,
    ) = VisionTestEngine(eye, input, (0 until bankSize).toList(), { it }, Random(seed))
}
