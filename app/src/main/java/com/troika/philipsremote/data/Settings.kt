package com.troika.philipsremote.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.troika.philipsremote.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

val Context.dataStore by preferencesDataStore("settings")

enum class ControlMode { IR, WIFI, BT }

data class Tv(val name: String, val host: String)
/** kind: "KEY" (value = имя RKey) или "LINK" (value = ссылка приложения для Android TV). */
data class Shortcut(val id: String, val title: String, val kind: String, val value: String)
data class AppEntry(val title: String, val link: String, val fav: Boolean)

data class UiSettings(
    val design: Int = 0,               // 0 = Material 3, 1 = Classic Remote
    val theme: Int = 0,                // 0 тёмная, 1 светлая, 2 системная
    val accent: Long = 0xFF7C9CFF,
    val mode: ControlMode = ControlMode.IR,
    val tvs: List<Tv> = emptyList(),
    val activeTv: Int = 0,
    val shortcuts: List<Shortcut> = emptyList(),
    val apps: List<AppEntry> = emptyList(),
    val kbLang: String = "ru",
    val irCodes: Map<String, Int> = emptyMap(),
    val irAddr: Int = 0,
    val irFreq: Int = 36000,
)

class Settings(private val ctx: Context) {
    private val kDesign = intPreferencesKey("design")
    private val kTheme = intPreferencesKey("theme")
    private val kAccent = longPreferencesKey("accent")
    private val kMode = stringPreferencesKey("mode")
    private val kTvs = stringPreferencesKey("tvs")
    private val kActive = intPreferencesKey("active_tv")
    private val kSc = stringPreferencesKey("shortcuts")
    private val kApps = stringPreferencesKey("apps")
    private val kLang = stringPreferencesKey("kb_lang")
    private val kIr = stringPreferencesKey("ir_codes")
    private val kIrAddr = intPreferencesKey("ir_addr")
    private val kIrFreq = intPreferencesKey("ir_freq")

    val flow: Flow<UiSettings> = ctx.dataStore.data.map { parse(it) }

    suspend fun snapshot(): UiSettings = flow.first()

    suspend fun edit(f: (UiSettings) -> UiSettings) {
        ctx.dataStore.edit { p -> write(p, f(parse(p))) }
    }

    private fun parse(p: Preferences) = UiSettings(
        design = p[kDesign] ?: 0,
        theme = p[kTheme] ?: 0,
        accent = p[kAccent] ?: 0xFF7C9CFF,
        mode = p[kMode]?.let { runCatching { ControlMode.valueOf(it) }.getOrNull() } ?: ControlMode.IR,
        tvs = tvsFrom(p[kTvs]),
        activeTv = p[kActive] ?: 0,
        shortcuts = p[kSc]?.let { scFrom(it) } ?: defaultShortcuts(),
        apps = p[kApps]?.let { appsFrom(it) } ?: defaultApps(),
        kbLang = p[kLang] ?: "ru",
        irCodes = irFrom(p[kIr]),
        irAddr = p[kIrAddr] ?: 0,
        irFreq = p[kIrFreq] ?: 36000,
    )

    private fun write(p: MutablePreferences, s: UiSettings) {
        p[kDesign] = s.design
        p[kTheme] = s.theme
        p[kAccent] = s.accent
        p[kMode] = s.mode.name
        p[kTvs] = JSONArray().also { a -> s.tvs.forEach { a.put(JSONObject().put("n", it.name).put("h", it.host)) } }.toString()
        p[kActive] = s.activeTv
        p[kSc] = JSONArray().also { a ->
            s.shortcuts.forEach { a.put(JSONObject().put("i", it.id).put("t", it.title).put("k", it.kind).put("v", it.value)) }
        }.toString()
        p[kApps] = JSONArray().also { a ->
            s.apps.forEach { a.put(JSONObject().put("t", it.title).put("l", it.link).put("f", it.fav)) }
        }.toString()
        p[kLang] = s.kbLang
        p[kIr] = JSONObject().also { o -> s.irCodes.forEach { (k, v) -> o.put(k, v) } }.toString()
        p[kIrAddr] = s.irAddr
        p[kIrFreq] = s.irFreq
    }

    private fun tvsFrom(s: String?): List<Tv> = try {
        val a = JSONArray(s)
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Tv(o.getString("n"), o.getString("h")) } }
    } catch (e: Exception) { emptyList() }

    private fun scFrom(s: String): List<Shortcut> = try {
        val a = JSONArray(s)
        (0 until a.length()).map {
            a.getJSONObject(it).let { o -> Shortcut(o.getString("i"), o.getString("t"), o.getString("k"), o.getString("v")) }
        }
    } catch (e: Exception) { emptyList() }

    private fun appsFrom(s: String): List<AppEntry> = try {
        val a = JSONArray(s)
        (0 until a.length()).map {
            a.getJSONObject(it).let { o -> AppEntry(o.getString("t"), o.getString("l"), o.optBoolean("f")) }
        }
    } catch (e: Exception) { emptyList() }

    private fun irFrom(s: String?): Map<String, Int> = try {
        val o = JSONObject(s ?: "{}")
        o.keys().asSequence().associateWith { o.getInt(it) }
    } catch (e: Exception) { emptyMap() }

    private fun defaultShortcuts() = listOf(
        Shortcut("yt", "YouTube", "LINK", "https://www.youtube.com"),
        Shortcut("nf", "Netflix", "LINK", "https://www.netflix.com"),
        Shortcut("set", ctx.getString(R.string.default_sc_settings), "KEY", "SETTINGS"),
        Shortcut("inp", ctx.getString(R.string.default_sc_input), "KEY", "INPUT"),
        Shortcut("home", ctx.getString(R.string.default_sc_home), "KEY", "HOME"),
    )

    private fun defaultApps() = listOf(
        AppEntry("YouTube", "https://www.youtube.com", true),
        AppEntry("Netflix", "https://www.netflix.com", false),
        AppEntry("Prime Video", "https://app.primevideo.com", false),
        AppEntry("Twitch", "https://www.twitch.tv", false),
        AppEntry("Кинопоиск", "https://hd.kinopoisk.ru", false),
    )
}
