package uz.kabir.checkeyesight.external

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import uz.kabir.checkeyesight.R

class StoreActions(private val activity: AppCompatActivity) {

    fun shareApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://play.google.com/store/apps/details?id=$PACKAGE_NAME")
        }
        activity.startActivity(Intent.createChooser(shareIntent, activity.getString(R.string.share_via)))
    }

    fun rateApp() {
        val playStoreUri = "market://details?id=$PACKAGE_NAME".toUri()
        val webUri = "https://play.google.com/store/apps/details?id=$PACKAGE_NAME".toUri()
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, playStoreUri))
        } catch (_: Exception) {
            activity.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

    private companion object {
        const val PACKAGE_NAME = "uz.kabir.checkeyesight"
    }
}
