package uz.kabir.checkeyesight.bluetoothconnect

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentReadBinding
import uz.kabir.checkeyesight.history.db.HistoryEntity
import uz.kabir.checkeyesight.history.db.UserDatabase
import uz.kabir.checkeyesight.visiontest.Question
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/** Screen device: hosts the test, validates answers, and keeps the authoritative score. */
class ReadFragment : Fragment() {
    private var _binding: FragmentReadBinding? = null
    private val binding get() = _binding!!
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private val questions: List<Question> by lazy { ListBluetooth.getQuestions1() }

    private var serverSocket: BluetoothServerSocket? = null
    private var connection: BluetoothMessageConnection? = null
    private var phase = Phase.WAITING
    private var questionIndex = 0
    private var score = 0
    private var rightEyeCount = 1.0F
    private var leftEyeCount = 1.0F
    private var sizeImage = 58.2F

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showWaitingPanel()
        binding.btnListen.setOnClickListener { requestDiscoverableMode() }
        if (bluetoothAdapter?.isEnabled != true || !hasBluetoothPermissions()) {
            binding.btnListen.isEnabled = false
            binding.tvStatus.setText(R.string.bluetooth_unavailable)
        } else {
            binding.tvStatus.setText(R.string.bluetooth_make_visible_status)
        }
    }

    private val discoverableLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (_binding == null) return@registerForActivityResult
            if (result.resultCode > 0) {
                binding.btnListen.isEnabled = false
                binding.tvStatus.setText(R.string.bluetooth_visible)
                startListening()
            } else {
                binding.btnListen.isEnabled = true
                binding.tvStatus.setText(R.string.bluetooth_not_discoverable)
            }
        }

    @SuppressLint("MissingPermission")
    private fun requestDiscoverableMode() {
        if (!hasBluetoothPermissions()) return
        discoverableLauncher.launch(
            Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).putExtra(
                BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,
                DISCOVERABLE_DURATION_SECONDS,
            ),
        )
    }

    @SuppressLint("MissingPermission")
    private fun startListening() {
        if (!hasBluetoothPermissions()) {
            Toast.makeText(requireContext(), R.string.bluetooth_permission_required, Toast.LENGTH_SHORT).show()
            return
        }
        if (serverSocket != null || connection != null) return
        binding.btnListen.isEnabled = false
        binding.tvStatus.setText(R.string.bluetooth_listening)
        Thread {
            try {
                val socket = bluetoothAdapter?.listenUsingRfcommWithServiceRecord(APP_NAME, MY_UUID)
                    ?: throw IOException(getString(R.string.bluetooth_not_supported))
                serverSocket = socket
                val clientSocket = socket.accept()
                runCatching { socket.close() }
                serverSocket = null
                val newConnection = BluetoothMessageConnection(
                    clientSocket,
                    onMessage = { message -> mainHandler.post { handleMessage(message) } },
                    onDisconnected = { mainHandler.post { showDisconnected() } },
                )
                connection = newConnection
                mainHandler.post {
                    if (_binding != null) {
                        binding.tvStatus.setText(R.string.bluetooth_connected)
                        beginEyeTest(Phase.LEFT_EYE)
                        newConnection.send("started")
                    }
                }
                newConnection.start()
            } catch (_: IOException) {
                mainHandler.post {
                    if (_binding != null) {
                        binding.tvStatus.setText(R.string.bluetooth_connection_failed)
                        binding.btnListen.isEnabled = true
                    }
                }
            }
        }.start()
    }

    private fun handleMessage(message: String) {
        when (message) {
            "1", "2", "3", "4" -> evaluateAnswer(message.toInt())
            "yesNext" -> if (phase == Phase.WAITING_FOR_RIGHT) {
                beginEyeTest(Phase.RIGHT_EYE)
                connection?.send("ready")
            }
            "yes" -> if (phase == Phase.RESULTS) {
                saveResult()
                beginEyeTest(Phase.LEFT_EYE)
                connection?.send("ready")
            }
            "no" -> if (phase == Phase.RESULTS) {
                saveResult()
                connection?.close()
                findNavController().navigate(R.id.homeFragment)
            }
        }
    }

    private fun beginEyeTest(nextPhase: Phase) {
        phase = nextPhase
        binding.waitingPanel.visibility = View.GONE
        binding.screenHint.visibility = View.GONE
        binding.testPanel.visibility = View.VISIBLE
        binding.typeTest.setText(if (nextPhase == Phase.LEFT_EYE) R.string.left_eye else R.string.right_eye)
        binding.testStatus.visibility = View.GONE
        binding.resultText.visibility = View.VISIBLE
        questionIndex = 0
        score = 0
        if (phase == Phase.LEFT_EYE) leftEyeCount = 1.0F else rightEyeCount = 1.0F
        binding.resultText.visibility = View.VISIBLE
        renderQuestion()
    }

    private fun evaluateAnswer(answer: Int) {
        if (phase != Phase.LEFT_EYE && phase != Phase.RIGHT_EYE) return
        val question = questions.getOrNull(questionIndex) ?: return
        val isCorrect = question.variants.getOrNull(answer - 1) == question.image
        score += if (isCorrect) 2 else -1
        updateCurrentEyeAcuity()
        questionIndex++

        if (questionIndex < questions.size) {
            renderQuestion()
            connection?.send("ready")
        } else if (phase == Phase.LEFT_EYE) {
            phase = Phase.WAITING_FOR_RIGHT
            binding.ivImageView.visibility = View.INVISIBLE
            binding.typeTest.setText(R.string.close_left_eye)
            binding.resultText.visibility = View.GONE
            binding.testStatus.setText(R.string.bluetooth_waiting_other_eye)
            binding.testStatus.visibility = View.VISIBLE
            connection?.send("finishing")
        } else {
            phase = Phase.RESULTS
            binding.ivImageView.visibility = View.INVISIBLE
            binding.typeTest.setText(R.string.result)
            binding.resultText.visibility = View.GONE
            binding.testStatus.setText(R.string.bluetooth_test_finished)
            binding.testStatus.visibility = View.VISIBLE
            connection?.send("restart|$rightEyeCount|$leftEyeCount")
        }
    }

    private fun renderQuestion() {
        val question = questions[questionIndex]
        binding.ivImageView.visibility = View.VISIBLE
        binding.ivImageView.setImageResource(question.image)
        val pixels = convertSizeImage(sizeImage).toInt()
        binding.ivImageView.layoutParams = binding.ivImageView.layoutParams.apply {
            width = pixels
            height = pixels
        }
        binding.resultText.text = getString(
            R.string.bluetooth_test_measurement,
            currentEyeAcuity(),
            sizeImage
        )
        binding.questionProgress.text = getString(
            R.string.bluetooth_question_progress,
            questionIndex + 1,
            questions.size,
        )
        binding.questionProgressBar.progress =
            ((questionIndex + 1) * 100 / questions.size).coerceIn(0, 100)
    }

    private fun updateCurrentEyeAcuity() {
        val acuity = acuityFor(score)
        sizeImage = acuity.sizeMm
        if (phase == Phase.LEFT_EYE) leftEyeCount = acuity.logMar else rightEyeCount = acuity.logMar
    }

    private fun currentEyeAcuity() = if (phase == Phase.LEFT_EYE) leftEyeCount else rightEyeCount

    private fun acuityFor(value: Int): Acuity = when {
        value < 0 -> Acuity(1.3F, 58.2F)
        value < 2 -> Acuity(1.0F, 58.2F)
        value < 4 -> Acuity(0.9F, 46.21F)
        value < 6 -> Acuity(0.8F, 36.71F)
        value < 8 -> Acuity(0.7F, 29.16F)
        value < 10 -> Acuity(0.6F, 23.16F)
        value < 12 -> Acuity(0.5F, 18.4F)
        value < 14 -> Acuity(0.4F, 14.61F)
        value < 16 -> Acuity(0.3F, 11.61F)
        value < 18 -> Acuity(0.2F, 9.22F)
        value < 20 -> Acuity(0.1F, 7.33F)
        else -> Acuity(0.0F, 5.82F)
    }

    private fun convertSizeImage(millimeters: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_MM, millimeters, Resources.getSystem().displayMetrics,
    )

    private fun saveResult() {
        val timestamp = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
            .format(Calendar.getInstance().time)
        val left = leftEyeCount.toString()
        val right = rightEyeCount.toString()
        val appContext = requireContext().applicationContext
        Thread {
            UserDatabase.initDatabase(appContext).userDao().insertUser(
                HistoryEntity(0, left, right, timestamp),
            )
        }.start()
    }

    private fun showDisconnected() {
        if (_binding != null && phase != Phase.RESULTS) {
            phase = Phase.WAITING
            showWaitingPanel()
            binding.tvStatus.setText(R.string.bluetooth_connection_lost)
            binding.btnListen.isEnabled = true
        }
    }

    private fun showWaitingPanel() {
        binding.waitingPanel.visibility = View.VISIBLE
        binding.screenHint.visibility = View.VISIBLE
        binding.testPanel.visibility = View.GONE
        binding.ivImageView.visibility = View.INVISIBLE
    }

    private fun hasBluetoothPermissions() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
    } else true

    override fun onDestroyView() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        connection?.close()
        connection = null
        mainHandler.removeCallbacksAndMessages(null)
        _binding = null
        super.onDestroyView()
    }

    private data class Acuity(val logMar: Float, val sizeMm: Float)
    private enum class Phase { WAITING, LEFT_EYE, WAITING_FOR_RIGHT, RIGHT_EYE, RESULTS }

    private companion object {
        const val APP_NAME = "CheckEyesight"
        const val DISCOVERABLE_DURATION_SECONDS = 300
        val MY_UUID: UUID = UUID.fromString("58e0a7d7-eebc-11d8-9669-0800200c9a66")
    }
}
