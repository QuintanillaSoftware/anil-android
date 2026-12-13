package com.quintanillasoftware.anil.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Idioma del juego (v0.9.0): español, inglés, francés y portugués.
 *
 * Por defecto ("auto") sigue el idioma del teléfono; si el teléfono está en otro
 * idioma, Android usa el inglés (res/values). Se puede fijar uno en Ajustes.
 *
 * - Android 13 o más nuevo: se usa el idioma por app del sistema (LocaleManager).
 *   Así también aparece en Ajustes de Android › Apps › Añil › Idioma.
 * - Android 7 a 12: se guarda en preferencias y MainActivity envuelve su contexto.
 */
object Language {
    /** Códigos en el orden de la pantalla de Ajustes. "auto" = como el teléfono. */
    val CODES = listOf(AUTO, "es", "en", "fr", "pt")
    const val AUTO = "auto"
    /** Nombre de cada idioma en su propio idioma (no se traduce). */
    val NATIVE = mapOf("es" to "Español", "en" to "English", "fr" to "Français", "pt" to "Português")

    private const val PREFS = "anil_lang"
    private const val KEY = "lang"

    private fun modern() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** El idioma elegido: "auto" o uno de los cuatro. */
    fun current(ctx: Context): String {
        if (modern()) {
            val list = ctx.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (list == null || list.isEmpty()) return AUTO
            return list[0].language.takeIf { it in NATIVE } ?: AUTO
        }
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, AUTO) ?: AUTO
    }

    /** El idioma que de verdad se está mostrando (para "Ahora: …" en la opción automática). */
    fun shown(ctx: Context): String {
        val l = ctx.resources.configuration.locales[0].language
        return if (l in NATIVE) l else "en"
    }

    /** Cambia el idioma. La actividad se vuelve a crear (el progreso y la pantalla no se pierden). */
    fun set(activity: Activity, code: String) {
        if (code == current(activity)) return
        if (modern()) {
            // El sistema recrea la actividad por su cuenta.
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (code == AUTO) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(code)
            return
        }
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).apply()
        activity.recreate()
    }

    /** Android 7–12: contexto con el idioma elegido (sin cambios si es "auto"). */
    fun wrap(base: Context): Context {
        if (modern()) return base
        val code = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, AUTO) ?: AUTO
        if (code == AUTO) return base
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocales(LocaleList(locale))
        return base.createConfigurationContext(cfg)
    }
}
