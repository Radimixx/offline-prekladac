package cz.offline.prekladac.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.mlkit.nl.translate.TranslateLanguage

/**
 * Jednoduché uložení posledně zvolených jazyků.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var sourceLanguage: String
        get() = prefs.getString(KEY_SOURCE, TranslateLanguage.CZECH) ?: TranslateLanguage.CZECH
        set(value) = prefs.edit { putString(KEY_SOURCE, value) }

    var targetLanguage: String
        get() = prefs.getString(KEY_TARGET, TranslateLanguage.ENGLISH) ?: TranslateLanguage.ENGLISH
        set(value) = prefs.edit { putString(KEY_TARGET, value) }

    private companion object {
        const val PREFS_NAME = "prekladac_prefs"
        const val KEY_SOURCE = "source_language"
        const val KEY_TARGET = "target_language"
    }
}
