package uz.kabir.checkeyesight.visiontest

import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import uz.kabir.checkeyesight.R

/** Shared UI for the letter/number button test. Scoring lives in VisionTestEngine. */
abstract class ButtonVisionTestFragment(
    private val eye: TestEye,
    private val layoutId: Int,
) : Fragment() {
    private lateinit var engine: VisionTestEngine<Question>
    private lateinit var symbol: ImageView
    private lateinit var progress: ProgressBar
    private lateinit var progressText: TextView
    private lateinit var measurement: TextView
    private lateinit var timerText: TextView
    private lateinit var nextButton: Button
    private lateinit var answerButtons: List<ImageButton>
    private var timer: CountDownTimer? = null
    private var answersVisible = false
    private var timerDeadline = 0L
    private var distance = 4

    protected val testDistance: Int get() = distance
    protected val testKind: Int get() = requireArguments().getInt("positionSend")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(layoutId, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        distance = requireArguments().getInt("chooseDistance", 4)
        val questions = when (testKind) {
            2 -> List1.getQuestions1()
            3 -> List2.getQuestions2()
            else -> error("Unknown button test type: $testKind")
        }
        engine = VisionTestEngine(eye, TestInput.BUTTON, questions, { it.image })
        engine.restore(savedInstanceState?.getIntArray(STATE_KEY))
        symbol = view.findViewById(R.id.iv_image)
        progress = view.findViewById(R.id.progressBar)
        progressText = view.findViewById(R.id.tv_progress)
        measurement = view.findViewById(R.id.result_text)
        timerText = view.findViewById(R.id.timerLeft)
        nextButton = view.findViewById(R.id.button_next)
        answerButtons = listOf(
            view.findViewById(R.id.tv_option_one), view.findViewById(R.id.tv_option_two),
            view.findViewById(R.id.tv_option_three), view.findViewById(R.id.tv_option_four),
        )
        answerButtons.forEachIndexed { index, button ->
            button.setOnClickListener { submitAnswer(index) }
        }
        if (engine.state.completed) {
            finishTest(engine.state.confirmedLogMar)
        } else {
            renderQuestion(
                savedInstanceState?.getLong(STATE_TIMER_REMAINING) ?: QUESTION_TIME_MS,
                savedInstanceState?.getBoolean(STATE_ANSWERS_VISIBLE) ?: false,
            )
        }
    }

    private fun renderQuestion(remainingMs: Long = QUESTION_TIME_MS, revealAnswers: Boolean = false) {
        val question = engine.currentQuestion
        symbol.setImageResource(question.image)
        answerButtons.forEachIndexed { index, button ->
            button.setBackgroundResource(requireNotNull(question.variants[index]))
        }
        val state = engine.state
        val sizeMm = VisionTestEngine.symbolSizeMm(distance, state.currentLevelIndex)
        val pixels = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_MM, sizeMm, resources.displayMetrics,
        ).toInt().coerceAtLeast(1)
        symbol.layoutParams = symbol.layoutParams.apply { width = pixels; height = pixels }
        measurement.text = getString(
            R.string.vision_test_measurement, state.currentLogMar, sizeMm,
            VisionTestEngine.distanceLabel(distance),
        )
        progress.max = VisionTestEngine.REQUIRED_CORRECT_ANSWERS
        progress.progress = maxOf(
            state.currentAnswers.correctAnswers,
            state.currentAnswers.incorrectAnswers,
        )
        progressText.text = getString(
            R.string.vision_decision_progress,
            state.currentAnswers.correctAnswers,
            state.currentAnswers.incorrectAnswers,
        )
        timer?.cancel()
        if (revealAnswers || remainingMs <= 0L) {
            showAnswers()
            return
        }
        showSymbol()
        timerDeadline = SystemClock.elapsedRealtime() + remainingMs
        timer = object : CountDownTimer(remainingMs, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                timerText.text = (millisUntilFinished / 1_000L).toString()
            }

            override fun onFinish() = showAnswers()
        }.also { it.start() }
        nextButton.setOnClickListener { timer?.cancel(); showAnswers() }
    }

    private fun showSymbol() {
        answersVisible = false
        symbol.visibility = View.VISIBLE
        timerText.visibility = View.VISIBLE
        nextButton.visibility = View.VISIBLE
        answerButtons.forEach { it.visibility = View.GONE }
    }

    private fun showAnswers() {
        answersVisible = true
        timer?.cancel()
        timer = null
        symbol.visibility = View.GONE
        timerText.visibility = View.GONE
        nextButton.visibility = View.GONE
        answerButtons.forEach { it.visibility = View.VISIBLE }
    }

    private fun submitAnswer(selected: Int) {
        if (engine.state.completed) return
        val question = engine.currentQuestion
        val correct = question.image == question.variants[selected]
        val state = engine.answer(correct)
        if (state.completed) finishTest(state.confirmedLogMar) else renderQuestion()
    }

    protected abstract fun finishTest(confirmedLogMar: Float)

    override fun onSaveInstanceState(outState: Bundle) {
        if (::engine.isInitialized) {
            outState.putIntArray(STATE_KEY, engine.snapshot())
            outState.putBoolean(STATE_ANSWERS_VISIBLE, answersVisible)
            outState.putLong(
                STATE_TIMER_REMAINING,
                (timerDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L),
            )
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        timer?.cancel()
        timer = null
        super.onDestroyView()
    }

    private companion object {
        const val STATE_KEY = "vision_test_button_state"
        const val STATE_ANSWERS_VISIBLE = "vision_test_answers_visible"
        const val STATE_TIMER_REMAINING = "vision_test_timer_remaining"
        const val QUESTION_TIME_MS = 10_000L
    }
}
