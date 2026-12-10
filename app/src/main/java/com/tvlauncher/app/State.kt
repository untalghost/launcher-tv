package com.tvlauncher.app

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color

val Accents = listOf(
    "Azul" to Color(0xFF4C8DFF),
    "Turquesa" to Color(0xFF2EC4B6),
    "Coral" to Color(0xFFFF7A59),
    "Violeta" to Color(0xFFB388FF),
    "Ámbar" to Color(0xFFFFC857),
    "Blanco" to Color(0xFFFFFFFF),
)

/** Todos los ajustes del launcher. Se guardan al instante y la UI reacciona sola. */
class LauncherState(ctx: Context) {
    private val sp = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val m = mutableStateMapOf<String, String>().also { map ->
        sp.all.forEach { (k, v) -> map[k] = v.toString() }
    }

    private fun put(k: String, v: String) { m[k] = v; sp.edit().putString(k, v).apply() }
    private fun s(k: String, d: String) = m[k] ?: d
    private fun i(k: String, d: Int) = m[k]?.toIntOrNull() ?: d
    private fun b(k: String, d: Boolean) = m[k]?.let { it == "1" } ?: d
    private fun putB(k: String, v: Boolean) = put(k, if (v) "1" else "0")

    val hasFavorites: Boolean get() = m.containsKey("favorites")
    val favorites: List<String> get() = s("favorites", "").split(",").filter { it.isNotBlank() }
    fun setFavorites(l: List<String>) = put("favorites", l.joinToString(","))

    val hidden: Set<String> get() = s("hidden", "").split(",").filter { it.isNotBlank() }.toSet()
    fun setHidden(set: Set<String>) = put("hidden", set.joinToString(","))

    fun label(pkg: String, def: String): String = m["name_$pkg"]?.takeIf { it.isNotBlank() } ?: def
    fun rename(pkg: String, name: String) {
        if (name.isBlank()) { m.remove("name_$pkg"); sp.edit().remove("name_$pkg").apply() }
        else put("name_$pkg", name.trim())
    }

    var wallpaper: String
        get() = s("wallpaper", "grad:0")
        set(v) = put("wallpaper", v)
    var dim: Int
        get() = i("dim", 30)
        set(v) = put("dim", v.toString())
    var wpRes: Int // 0 auto, 1 = 1080p, 2 = 4K
        get() = i("wpRes", 0)
        set(v) = put("wpRes", v.toString())
    var iconSize: Int // 0, 1, 2
        get() = i("iconSize", 1)
        set(v) = put("iconSize", v.toString())
    var columns: Int
        get() = i("columns", 6)
        set(v) = put("columns", v.toString())
    var accent: Int
        get() = i("accent", 0)
        set(v) = put("accent", v.toString())
    var clock24: Boolean
        get() = b("clock24", true)
        set(v) = putB("clock24", v)
    var showDate: Boolean
        get() = b("showDate", true)
        set(v) = putB("showDate", v)
    var showWifi: Boolean
        get() = b("showWifi", true)
        set(v) = putB("showWifi", v)
    var showEth: Boolean
        get() = b("showEth", true)
        set(v) = putB("showEth", v)
    var showBt: Boolean
        get() = b("showBt", true)
        set(v) = putB("showBt", v)

    fun resetAll() { m.clear(); sp.edit().clear().apply() }
}
