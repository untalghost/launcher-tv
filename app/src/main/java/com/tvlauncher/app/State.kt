package com.tvlauncher.app

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color

/** Todos los ajustes del launcher. Se guardan al instante y la UI reacciona sola. */
class LauncherState(ctx: Context) {
    private val sp = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val m = mutableStateMapOf<String, String>().also { map ->
        sp.all.forEach { (k, v) -> map[k] = v.toString() }
    }

    private fun put(k: String, v: String) { m[k] = v; sp.edit().putString(k, v).apply() }
    private fun s(k: String, d: String) = m[k] ?: d

    // --- Ajustes descritos en Defs.kt ---
    operator fun get(d: IntDef): Int = (m[d.key]?.toIntOrNull() ?: d.def).coerceIn(d.min, d.max)
    operator fun set(d: IntDef, v: Int) { put(d.key, v.coerceIn(d.min, d.max).toString()) }

    operator fun get(d: BoolDef): Boolean = m[d.key]?.let { it == "1" } ?: d.def
    operator fun set(d: BoolDef, v: Boolean) { put(d.key, if (v) "1" else "0") }

    operator fun get(d: ChoiceDef): Int = (m[d.key]?.toIntOrNull() ?: d.def).coerceIn(0, d.options.lastIndex)
    operator fun set(d: ChoiceDef, v: Int) { put(d.key, v.coerceIn(0, d.options.lastIndex).toString()) }

    fun argb(d: ColorDef): Long = m[d.key]?.toLongOrNull() ?: d.def
    fun setArgb(d: ColorDef, v: Long) { put(d.key, (v and 0xFFFFFFFFL).toString()) }
    operator fun get(d: ColorDef): Color = Color(argb(d).toInt())

    fun reset(defs: List<Def>) {
        defs.forEach { m.remove(it.key) }
        val e = sp.edit()
        defs.forEach { e.remove(it.key) }
        e.apply()
    }

    /** Estilo Apple TV = los valores por defecto de forma, animaciones y favoritos. */
    fun applyAppleTv() {
        reset(Categories[2].defs + Categories[3].defs + Categories[4].defs + Categories[6].defs)
    }

    fun applyClassic() {
        applyAppleTv()
        this[S.SHAPE] = 0; this[S.ASPECT] = 0; this[S.ICON] = 96; this[S.RADIUS] = 18
        this[S.GAP] = 8; this[S.PAD] = 8; this[S.SCALE] = 110; this[S.BORDER] = 3
        this[S.NAME_MODE] = 1; this[S.NAME_SIZE] = 14
        this[S.LIFT] = 0; this[S.GLOW] = false; this[S.SHEEN] = false; this[S.TILT] = false
        this[S.DR_STYLE] = 1; this[S.DR_SCRIM] = 25; this[S.DR_COLS] = 6
        this[S.FAV_POS] = 0; this[S.FAV_TITLE] = true; this[S.FAV_X] = 42
    }

    // --- Favoritos, apps ocultas, nombres ---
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

    fun resetAll() { m.clear(); sp.edit().clear().apply() }
}
