package com.smaran.app.voice

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

enum class SpeechLanguage(val tag: String, val label: String) {
    ENGLISH("en-IN", "EN-IN"),
    MARATHI("mr-IN", "मराठी");

    companion object {
        fun fromTag(tag: String): SpeechLanguage {
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: ENGLISH
        }
    }
}

class SpeechPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): SpeechLanguage {
        val tag = prefs.getString(KEY_LANGUAGE_TAG, SpeechLanguage.ENGLISH.tag)
            ?: SpeechLanguage.ENGLISH.tag
        return SpeechLanguage.fromTag(tag)
    }

    fun setLanguage(language: SpeechLanguage) {
        prefs.edit { putString(KEY_LANGUAGE_TAG, language.tag) }
    }

    companion object {
        private const val PREFS_NAME = "smaran_prefs"
        private const val KEY_LANGUAGE_TAG = "speech_language_tag"
    }
}
