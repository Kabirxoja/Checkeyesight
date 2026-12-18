package uz.kabir.checkeyesight.swipetest

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.visiontest.TestEye

class SwipeTestBySymbolsLeftFragment :
    SwipeVisionTestFragment(TestEye.LEFT, R.layout.fragment_swipe_test_by_symbols) {

    override fun finishTest(confirmedLogMar: Float) {
        val args = Bundle().apply {
            putInt("positionSend", testKind)
            putFloat("leftEyesCount", confirmedLogMar)
            putInt("chooseDistance", testDistance)
        }
        findNavController().navigate(R.id.action_swipeTestBySymbols_to_closingRightEye, args)
    }
}
