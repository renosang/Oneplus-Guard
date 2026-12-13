package com.oneplusguard.app.data

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage {
    VI,
    EN
}

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("oneplus_guard_prefs", Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getLanguage(): AppLanguage {
        val raw = prefs.getString(KEY_LANGUAGE, AppLanguage.VI.name)
        return runCatching { AppLanguage.valueOf(raw ?: AppLanguage.VI.name) }
            .getOrDefault(AppLanguage.VI)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun isAmoledDark(): Boolean = prefs.getBoolean(KEY_AMOLED_DARK, false)

    fun setAmoledDark(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMOLED_DARK, enabled).apply()
    }

    fun isAutoArbDetection(): Boolean = prefs.getBoolean(KEY_AUTO_ARB, true)

    fun setAutoArbDetection(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ARB, enabled).apply()
    }

    fun isHapticEnabled(): Boolean = prefs.getBoolean(KEY_HAPTIC, true)

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun getSkippedUpdateTag(): String = prefs.getString(KEY_SKIPPED_UPDATE_TAG, "").orEmpty()

    fun setSkippedUpdateTag(tag: String) {
        prefs.edit().putString(KEY_SKIPPED_UPDATE_TAG, tag.trim()).apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AMOLED_DARK = "amoled_dark"
        private const val KEY_AUTO_ARB = "auto_arb_detection"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_SKIPPED_UPDATE_TAG = "skipped_update_tag"
    }
}
