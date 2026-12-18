package uz.kabir.checkeyesight.swipetest

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.history.db.HistoryEntity
import uz.kabir.checkeyesight.history.db.UserDatabase
import uz.kabir.checkeyesight.visiontest.TestEye
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SwipeTestBySymbolsRightFragment :
    SwipeVisionTestFragment(TestEye.RIGHT, R.layout.fragment_swipe_test_by_symbols_right) {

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
        findNavController().navigate(R.id.action_swipeTestBySymbolsRight_to_resultScreen, args)
    }
}
