package uz.kabir.checkeyesight.language

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LanguageHelper {

    fun migrateLegacyLocale(context: Context) {
        val preferences = context.getSharedPreferences(
            Constants.SHARED_PREFERENCE_NAME,
            Context.MODE_PRIVATE
        )
        if (preferences.getBoolean(Constants.KEY_LEGACY_LOCALE_MIGRATED, false)) return

        val language = preferences.getString(Constants.LANGUAGE, null)
        val country = preferences.getString(Constants.LANGUAGE_COUNTRY, null)
        if (!language.isNullOrBlank()) {
            setApplicationLocale(language, country.orEmpty())
        }
        preferences.edit().putBoolean(Constants.KEY_LEGACY_LOCALE_MIGRATED, true).apply()
    }

    fun setApplicationLocale(language: String, country: String) {
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(languageTag(language, country))
        )
    }

    fun currentLanguageTag(): String? =
        AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()

    fun localizedContext(context: Context): Context {
        val locale = AppCompatDelegate.getApplicationLocales()[0] ?: return context
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    private fun languageTag(language: String, country: String): String {
        if (language == "kaa") return "kaa"
        val normalizedCountry = if (language == "fr" && country.equals("re", true)) "FR" else country
        return if (normalizedCountry.isBlank()) language else "$language-${normalizedCountry.uppercase(Locale.ROOT)}"
    }
}
