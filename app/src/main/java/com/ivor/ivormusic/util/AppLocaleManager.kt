package com.ivor.ivormusic.util

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the in-app language selection across API 26-37:
 * - On API 33+, delegates to [LocaleManager] so the choice stays synchronized
 *   with Android's per-app language system settings.
 * - On API 26-32, persists the BCP-47 tag in SharedPreferences and wraps
 *   Application, Activity, Service, Notification, and Widget contexts.
 */
object AppLocaleManager {

    private const val PREFS_NAME = "ivor_music_theme_prefs"
    private const val KEY_APP_LANGUAGE = "app_language_tag"

    data class AppLanguageOption(
        val tag: String,
        val nativeLabel: String,
    )

    /**
     * All supported languages from res/xml/locales_config.xml, each written
     * in its own native script. Empty tag ("") represents System default.
     */
    val supportedLanguages: List<AppLanguageOption> = listOf(
        AppLanguageOption("", "System default"),
        AppLanguageOption("en", "English"),
        AppLanguageOption("hi", "हिन्दी"),
        AppLanguageOption("te", "తెలుగు"),
        AppLanguageOption("ta", "தமிழ்"),
        AppLanguageOption("ar", "العربية"),
        AppLanguageOption("pt-BR", "Português (Brasil)"),
        AppLanguageOption("es", "Español"),
        AppLanguageOption("fr", "Français"),
        AppLanguageOption("de", "Deutsch"),
        AppLanguageOption("it", "Italiano"),
        AppLanguageOption("nl", "Nederlands"),
        AppLanguageOption("sv", "Svenska"),
        AppLanguageOption("cs", "Čeština"),
        AppLanguageOption("ro", "Română"),
        AppLanguageOption("el", "Ελληνικά"),
        AppLanguageOption("ru", "Русский"),
        AppLanguageOption("uk", "Українська"),
        AppLanguageOption("pl", "Polski"),
        AppLanguageOption("tr", "Türkçe"),
        AppLanguageOption("he", "עברית"),
        AppLanguageOption("fa", "فارسی"),
        AppLanguageOption("th", "ไทย"),
        AppLanguageOption("vi", "Tiếng Việt"),
        AppLanguageOption("id", "Bahasa Indonesia"),
        AppLanguageOption("ja", "日本語"),
        AppLanguageOption("ko", "한국어"),
        AppLanguageOption("zh-CN", "简体中文"),
        AppLanguageOption("zh-TW", "繁體中文"),
    )

    private val _selectedTag = MutableStateFlow("")
    val selectedTag: StateFlow<String> = _selectedTag.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val resolved = readPersistedOrSystemTag(context)
        _selectedTag.value = resolved
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            applyDefaultLocale(resolved)
        }
        initialized = true
    }

    fun getCurrentTag(context: Context): String {
        if (!initialized) {
            init(context)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sysTag = readSystemAppLocaleTag(context)
            if (_selectedTag.value != sysTag) {
                _selectedTag.value = sysTag
                saveTag(context, sysTag)
            }
        }
        return _selectedTag.value
    }

    fun setLanguage(context: Context, tag: String) {
        val normalized = normalizeTag(tag)
        saveTag(context, normalized)
        _selectedTag.value = normalized

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val lm = context.getSystemService(LocaleManager::class.java)
            if (lm != null) {
                lm.applicationLocales = if (normalized.isEmpty()) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(normalized)
                }
            }
        } else {
            applyDefaultLocale(normalized)
            @Suppress("DEPRECATION")
            val res = context.applicationContext.resources
            @Suppress("DEPRECATION")
            val cfg = Configuration(res.configuration)
            val locale = resolveLocale(normalized)
            cfg.setLocale(locale)
            cfg.setLayoutDirection(locale)
            @Suppress("DEPRECATION")
            res.updateConfiguration(cfg, res.displayMetrics)
        }
    }

    fun syncFromSystem(context: Context) {
        val resolved = readPersistedOrSystemTag(context)
        if (_selectedTag.value != resolved) {
            _selectedTag.value = resolved
            saveTag(context, resolved)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            applyDefaultLocale(resolved)
        }
    }

    fun nativeNameForTag(tag: String): String? {
        if (tag.isEmpty()) return null
        val normalized = normalizeTag(tag)
        return supportedLanguages.firstOrNull {
            it.tag.equals(normalized, ignoreCase = true)
        }?.nativeLabel ?: Locale.forLanguageTag(normalized).let { loc ->
            loc.getDisplayName(loc).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(loc) else it.toString()
            }
        }
    }

    /**
     * Wraps [base] with the active app locale configuration for Application,
     * Activity, Service, Notification, and Widget contexts.
     */
    fun wrapContext(base: Context): Context {
        val tag = getCurrentTag(base)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && tag.isEmpty()) {
            return base
        }
        val locale = resolveLocale(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(locale))
        }
        return ContextWrapper(base.createConfigurationContext(config))
    }

    private fun readPersistedOrSystemTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return readSystemAppLocaleTag(context)
        }
        val prefs = context.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return normalizeTag(prefs.getString(KEY_APP_LANGUAGE, "").orEmpty())
    }

    private fun readSystemAppLocaleTag(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return ""
        val lm = context.getSystemService(LocaleManager::class.java) ?: return ""
        val locales = lm.applicationLocales
        if (locales.isEmpty) return ""
        val raw = locales[0]?.toLanguageTag().orEmpty()
        return normalizeTag(raw)
    }

    private fun saveTag(context: Context, tag: String) {
        val prefs = context.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APP_LANGUAGE, tag).apply()
    }

    private fun normalizeTag(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val match = supportedLanguages.firstOrNull {
            it.tag.isNotEmpty() && it.tag.equals(trimmed, ignoreCase = true)
        }
        if (match != null) return match.tag
        val langOnly = trimmed.substringBefore('-').substringBefore('_')
        val langMatch = supportedLanguages.firstOrNull {
            it.tag.isNotEmpty() && it.tag.equals(langOnly, ignoreCase = true)
        }
        return langMatch?.tag ?: trimmed
    }

    private fun applyDefaultLocale(tag: String) {
        val locale = resolveLocale(tag)
        Locale.setDefault(locale)
    }

    fun resolveLocale(tag: String): Locale {
        if (tag.isEmpty()) {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                android.content.res.Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
            } else {
                @Suppress("DEPRECATION")
                android.content.res.Resources.getSystem().configuration.locale ?: Locale.getDefault()
            }
        }
        return Locale.forLanguageTag(tag)
    }
}