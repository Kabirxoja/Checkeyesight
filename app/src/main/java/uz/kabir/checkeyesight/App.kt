package uz.kabir.checkeyesight

import android.app.Application
import com.google.android.gms.ads.MobileAds
import uz.kabir.checkeyesight.language.LanguageHelper
import uz.kabir.checkeyesight.ads.AdManager
import uz.kabir.checkeyesight.theme.ThemeManager

class App : Application() {

    override fun onCreate() {
        super.onCreate()

        ThemeManager.initialize(this)
        LanguageHelper.migrateLegacyLocale(this)

        MobileAds.initialize(this) {
            AdManager.preload(this)
        }

    }
}
