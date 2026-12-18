package com.example.autotranslate

import android.content.Context

object Prefs {
    private const val FILE = "prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_TARGET = "target"

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isEnabled(c: Context): Boolean = sp(c).getBoolean(KEY_ENABLED, true)

    fun setEnabled(c: Context, value: Boolean) {
        sp(c).edit().putBoolean(KEY_ENABLED, value).apply()
        TranslatorService.instance?.onToggle()
    }

    fun targetLang(c: Context): String = sp(c).getString(KEY_TARGET, "vi") ?: "vi"

    fun setTargetLang(c: Context, tag: String) {
        sp(c).edit().putString(KEY_TARGET, tag).apply()
        TranslatorService.instance?.onTargetChanged()
    }
}
