package uz.kabir.checkeyesight.visiontest

import kotlin.math.pow
import kotlin.random.Random

enum class TestEye { LEFT, RIGHT }
enum class TestInput { BUTTON, SWIPE }

data class LevelAnswers(
    val correctAnswers: Int = 0,
    val incorrectAnswers: Int = 0,
) {
    val attempts: Int get() = correctAnswers + incorrectAnswers
}

data class VisionTestState(
    val eye: TestEye,
    val input: TestInput,
    val currentLevelIndex: Int = 0,
    val bestConfirmedLevelIndex: Int = 0,
    val lastCheckedLevelIndex: Int? = null,
    val levels: List<LevelAnswers> = List(VisionTestEngine.LEVEL_COUNT) { LevelAnswers() },
    val completed: Boolean = false,
) {
    val totalAnswers: Int get() = levels.sumOf { it.attempts }
    val currentAnswers: LevelAnswers get() = levels[currentLevelIndex]
    val currentLogMar: Float get() = VisionTestEngine.logMar(currentLevelIndex)
    val confirmedLogMar: Float get() = VisionTestEngine.logMar(bestConfirmedLevelIndex)
}

/**
 * One eye's adaptive screening state and question schedule. Questions are shuffled without
 * repeats within a level until the distinct bank is exhausted, then shuffled again.
 */
class VisionTestEngine<T>(
    val eye: TestEye,
    val input: TestInput,
    questions: List<T>,
    questionKey: (T) -> Any,
    private val random: Random = Random.Default,
) {
    private val questionBank = questions.distinctBy(questionKey).also {
        require(it.isNotEmpty()) { "A vision test requires at least one question" }
    }
    private var questionOrder = shuffledOrder()
    private var questionCursor = 0

    var state = VisionTestState(eye, input)
        private set

    val currentQuestion: T get() = questionBank[questionOrder[questionCursor]]
    val questionBankSize: Int get() = questionBank.size

    fun answer(correct: Boolean): VisionTestState {
        if (state.completed) return state
        val index = state.currentLevelIndex
        val previous = state.levels[index]
        val updated = if (correct) previous.copy(correctAnswers = previous.correctAnswers + 1)
            else previous.copy(incorrectAnswers = previous.incorrectAnswers + 1)
        val levels = state.levels.toMutableList().apply { this[index] = updated }
        state = state.copy(levels = levels, lastCheckedLevelIndex = index)

        when {
            updated.correctAnswers == REQUIRED_CORRECT_ANSWERS && index == LEVEL_COUNT - 1 -> {
                state = state.copy(bestConfirmedLevelIndex = index, completed = true)
            }
            updated.correctAnswers == REQUIRED_CORRECT_ANSWERS -> {
                val next = index + 1
                state = state.copy(currentLevelIndex = next, bestConfirmedLevelIndex = next)
                moveToNextQuestion(newLevel = true)
            }
            updated.incorrectAnswers == REQUIRED_INCORRECT_ANSWERS -> {
                state = state.copy(completed = true)
            }
            else -> moveToNextQuestion(newLevel = false)
        }
        return state
    }

    fun reset() {
        state = VisionTestState(eye, input)
        questionOrder = shuffledOrder()
        questionCursor = 0
    }

    /** Saves both scoring and question order so a Fragment recreation resumes the same question. */
    fun snapshot(): IntArray = intArrayOf(
        SNAPSHOT_VERSION, state.currentLevelIndex, state.bestConfirmedLevelIndex,
        state.lastCheckedLevelIndex ?: -1, if (state.completed) 1 else 0,
        questionBank.size, questionCursor,
    ) + state.levels.flatMap { listOf(it.correctAnswers, it.incorrectAnswers) } + questionOrder

    fun restore(snapshot: IntArray?) {
        val bankSize = questionBank.size
        if (snapshot == null || snapshot.size != HEADER_SIZE + LEVEL_COUNT * 2 + bankSize ||
            snapshot[0] != SNAPSHOT_VERSION || snapshot[5] != bankSize) return
        val current = snapshot[1]
        val best = snapshot[2]
        val last = snapshot[3]
        val cursor = snapshot[6]
        val levels = List(LEVEL_COUNT) { index ->
            LevelAnswers(snapshot[HEADER_SIZE + index * 2], snapshot[HEADER_SIZE + index * 2 + 1])
        }
        val order = snapshot.copyOfRange(HEADER_SIZE + LEVEL_COUNT * 2, snapshot.size)
        if (current !in 0 until LEVEL_COUNT || best !in 0..current ||
            last !in -1 until LEVEL_COUNT || cursor !in 0 until bankSize ||
            order.sorted() != (0 until bankSize).toList() || levels.any {
                it.correctAnswers !in 0..REQUIRED_CORRECT_ANSWERS ||
                    it.incorrectAnswers !in 0..REQUIRED_INCORRECT_ANSWERS
            }) return
        state = VisionTestState(eye, input, current, best, last.takeIf { it >= 0 }, levels, snapshot[4] == 1)
        questionOrder = order
        questionCursor = cursor
    }

    private fun moveToNextQuestion(newLevel: Boolean) {
        val previousQuestion = questionOrder[questionCursor]
        if (newLevel || questionCursor == questionOrder.lastIndex) {
            questionOrder = shuffledOrder(previousQuestion)
            questionCursor = 0
        } else {
            questionCursor++
        }
    }

    private fun shuffledOrder(avoidFirst: Int? = null): IntArray {
        val order = (questionBank.indices).shuffled(random).toIntArray()
        if (order.size > 1 && order[0] == avoidFirst) {
            val swapIndex = random.nextInt(1, order.size)
            val first = order[0]
            order[0] = order[swapIndex]
            order[swapIndex] = first
        }
        return order
    }

    companion object {
        const val REQUIRED_CORRECT_ANSWERS = 3
        const val REQUIRED_INCORRECT_ANSWERS = 3
        const val LEVEL_COUNT = 14 // LogMAR 1.0 through -0.3
        private const val SNAPSHOT_VERSION = 2
        private const val HEADER_SIZE = 7

        fun logMar(index: Int): Float = (10 - index) / 10f

        fun symbolSizeMm(distance: Int, levelIndex: Int): Float {
            val initial = when (distance) {
                1 -> 5.82f   // 0.4 m
                2 -> 29.1f   // 2 m
                3 -> 43.65f  // 3 m
                else -> 58.2f // 4 m
            }
            return initial * 10.0.pow(-levelIndex / 10.0).toFloat()
        }

        fun distanceLabel(distance: Int): String = when (distance) {
            1 -> "0,4"
            2 -> "2"
            3 -> "3"
            else -> "4"
        }
    }
}
