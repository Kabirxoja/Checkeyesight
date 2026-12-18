package uz.kabir.checkeyesight.visiontest

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentResultScreenBinding
import uz.kabir.checkeyesight.MainActivity
import kotlin.Boolean
import kotlin.Int
import kotlin.math.roundToInt


class ResultScreenFragment : Fragment() {

    private var _binding: FragmentResultScreenBinding? = null
    private val binding get() = _binding!!

    private val imageIds = intArrayOf(
        R.drawable.step_1,
        R.drawable.step_2,
        R.drawable.step_3,
        R.drawable.step_4,
        R.drawable.step_5,
        R.drawable.step_6,
        R.drawable.step_7,
        R.drawable.step_8,
        R.drawable.step_9,
        R.drawable.step_10,
        R.drawable.step_11,
        R.drawable.step_12,
        R.drawable.step_13,
        R.drawable.step_14
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val onBackPressedCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                findNavController().navigate(R.id.homeFragment)
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        _binding = FragmentResultScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val leftEyeResult = arguments?.getFloat("left", 0F)!!
        val rightEyeResult = arguments?.getFloat("right", 0F)!!

        binding.rightResult.text = rightEyeResult.toString()
        binding.leftResult.text = leftEyeResult.toString()

        // The weaker eye is shown as a cautious summary; each eye remains visible above.
        val finalResult = maxOf(leftEyeResult, rightEyeResult)
        binding.screeningResult.text = getString(R.string.vision_screening_result, finalResult)
        seekBarImageShow((finalResult * 10).roundToInt().coerceIn(0, imageIds.lastIndex))


        binding.toHistory.setOnClickListener{
            view?.findNavController()?.navigate(R.id.viewResult)
        }

        binding.toHome.setOnClickListener {
            view?.findNavController()?.navigate(R.id.homeFragment)
            (activity as MainActivity).supportActionBar?.show()
        }




        binding.seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean,
                ) {
                    binding.imageView.setImageResource(imageIds[progress])
                    textSeekBar(progress)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {

                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {

                }
            })
    }

    private fun seekBarImageShow(resultValue: Int) {
        binding.seekBar.progress = resultValue
        binding.imageView.setImageResource(imageIds[resultValue])
        textSeekBar(resultValue)
    }

    private fun textSeekBar(progress: Int) {
        val x: Int = (progress / 10)
        val y: Int = (progress % 10)
        binding.textView.text = "$x,$y"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
