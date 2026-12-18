package uz.kabir.checkeyesight.visiontest

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R

class TestVisionLeftFragment :
    ButtonVisionTestFragment(TestEye.LEFT, R.layout.fragment_first_vision_test) {

    override fun finishTest(confirmedLogMar: Float) {
        val args = Bundle().apply {
            putInt("positionSend", testKind)
            putFloat("leftEyesCount", confirmedLogMar)
            putInt("chooseDistance", testDistance)
        }
        findNavController().navigate(R.id.action_leftVisionTest_to_closingRightEye, args)
    }
}
