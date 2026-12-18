package uz.kabir.checkeyesight.ui

import android.content.pm.ActivityInfo
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import uz.kabir.checkeyesight.R

class SystemUiController(
    private val activity: AppCompatActivity,
    private val toolbar: MaterialToolbar,
) {

    fun showHome() {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        activity.supportActionBar?.apply {
            setBackgroundDrawable(ColorDrawable(color(R.color.surface_color)))
            show()
            setShowHideAnimationEnabled(false)
            elevation = 0F
            setHomeAsUpIndicator(R.drawable.icon_burger)
        }
        toolbar.setTitleTextColor(color(R.color.on_surface_color))
        restoreBrightness()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    fun showSplash() {
        hideActionBar()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showActionBar() {
        activity.supportActionBar?.apply {
            setHomeAsUpIndicator(R.drawable.back)
            setBackgroundDrawable(ColorDrawable(color(R.color.primary_color)))
            show()
            setShowHideAnimationEnabled(false)
        }
        toolbar.setTitleTextColor(color(R.color.on_primary_color))
        restoreBrightness()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showHiddenActionBar() {
        hideActionBar()
        restoreBrightness()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showFullBrightnessTest() {
        setFullBrightness()
        hideActionBar()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showSwipeTest() {
        setFullBrightness()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showAstigmatismResult() {
        restoreBrightness()
        hideActionBar()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun showSimpleHiddenScreen() {
        hideActionBar()
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    fun restoreDefaults() {
        activity.window.attributes = activity.window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    private fun hideActionBar() {
        activity.supportActionBar?.apply {
            hide()
            setShowHideAnimationEnabled(false)
        }
    }

    private fun setFullBrightness() {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = 1F }
    }

    private fun restoreBrightness() {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity.window.attributes = activity.window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    private fun color(colorResource: Int): Int = ContextCompat.getColor(activity, colorResource)

}
