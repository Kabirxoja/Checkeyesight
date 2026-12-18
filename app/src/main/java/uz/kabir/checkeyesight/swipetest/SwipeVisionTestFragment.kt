package uz.kabir.checkeyesight.swipetest

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.visiontest.TestEye
import uz.kabir.checkeyesight.visiontest.TestInput
import uz.kabir.checkeyesight.visiontest.VisionTestEngine

/** Shared gesture UI for E/C tests. The same engine scores button and swipe input. */
abstract class SwipeVisionTestFragment(
    private val eye: TestEye,
    private val layoutId: Int,
) : Fragment() {
    private lateinit var engine: VisionTestEngine<Questions>
    private lateinit var symbol: ImageView
    private lateinit var measurement: TextView
    private lateinit var progress: ProgressBar
    private lateinit var progressText: TextView
    private var distance = 4

    protected val testDistance: Int get() = distance
    protected val testKind: Int get() = requireArguments().getInt("positionSend")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(layoutId, container, false)

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        distance = requireArguments().getInt("chooseDistance", 4)
        val questions = when (testKind) {
            0 -> ListQuestions.getQuestionSymbolE()
            1 -> ListQuestions.getQuestionSymbolC()
            else -> error("Unknown swipe test type: $testKind")
        }
        engine = VisionTestEngine(eye, TestInput.SWIPE, questions, { it.imageQuestions })
        engine.restore(savedInstanceState?.getIntArray(STATE_KEY))
        symbol = view.findViewById(R.id.imageView)
        measurement = view.findViewById(R.id.resultText)
        progress = view.findViewById(R.id.progressBar)
        progressText = view.findViewById(R.id.tv_progress)
        view.setOnTouchListener(object : OnSwipeTouchListener(requireContext()) {
            override fun onSwipeLeft() = submitAnswer("left")
            override fun onSwipeRight() = submitAnswer("right")
            override fun onSwipeUp() = submitAnswer("up")
            override fun onSwipeDown() = submitAnswer("down")
        })
        if (engine.state.completed) finishTest(engine.state.confirmedLogMar) else renderQuestion()
    }

    private fun renderQuestion() {
        val state = engine.state
        val question = engine.currentQuestion
        symbol.setImageResource(question.imageQuestions)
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
    }

    private fun submitAnswer(direction: String) {
        if (engine.state.completed) return
        val question = engine.currentQuestion
        val state = engine.answer(question.answer == direction)
        vibratePhone()
        if (state.completed) finishTest(state.confirmedLogMar) else renderQuestion()
    }

    protected abstract fun finishTest(confirmedLogMar: Float)

    override fun onSaveInstanceState(outState: Bundle) {
        if (::engine.isInitialized) outState.putIntArray(STATE_KEY, engine.snapshot())
        super.onSaveInstanceState(outState)
    }

    private fun vibratePhone() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (requireContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(75L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(75L)
            }
        }
    }

    private companion object {
        const val STATE_KEY = "vision_test_swipe_state"
    }
}
