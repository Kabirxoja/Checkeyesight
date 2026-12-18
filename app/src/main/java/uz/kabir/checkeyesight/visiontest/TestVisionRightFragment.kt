package uz.kabir.checkeyesight.visiontest

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.history.db.HistoryEntity
import uz.kabir.checkeyesight.history.db.UserDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TestVisionRightFragment :
    ButtonVisionTestFragment(TestEye.RIGHT, R.layout.fragment_right_vision_test) {

    override fun finishTest(confirmedLogMar: Float) {
        val leftLogMar = requireArguments().getFloat("leftEyesCount", 1f)
        val date = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()).format(Date())
        val database = UserDatabase.initDatabase(requireContext())
        database.userDao().insertUser(
            HistoryEntity(0, leftLogMar.toString(), confirmedLogMar.toString(), date),
        )
        val args = Bundle().apply {
            putFloat("left", leftLogMar)
            putFloat("right", confirmedLogMar)
        }
        findNavController().navigate(R.id.action_rightVisionTest_to_resultScreen, args)
    }
}
