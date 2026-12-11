package com.tvlauncher.app

/** Cada ajuste editable del launcher se describe aquí. La pantalla de Ajustes se genera sola a partir de esta lista. */
sealed class Def(val key: String, val title: String)

class IntDef(
    key: String, title: String,
    val def: Int, val min: Int, val max: Int, val step: Int = 1, val unit: String = "",
) : Def(key, title)

class BoolDef(key: String, title: String, val def: Boolean) : Def(key, title)

class ChoiceDef(key: String, title: String, val def: Int, val options: List<String>) : Def(key, title)

/** Color en formato ARGB (0xAARRGGBB). */
class ColorDef(key: String, title: String, val def: Long) : Def(key, title)

class Category(val title: String, val defs: List<Def>)

val Palette: List<Pair<String, Long>> = listOf(
    "Azul" to 0xFF4C8DFF,
    "Celeste" to 0xFF5BC8FF,
    "Turquesa" to 0xFF2EC4B6,
    "Menta" to 0xFF7DF0C0,
    "Verde" to 0xFF4CD964,
    "Lima" to 0xFFB8F04A,
    "Amarillo" to 0xFFFFE14D,
    "Ámbar" to 0xFFFFC857,
    "Naranja" to 0xFFFF9A3C,
    "Coral" to 0xFFFF7A59,
    "Rojo" to 0xFFFF4D4D,
    "Rosa" to 0xFFFF7FB6,
    "Magenta" to 0xFFE040FB,
    "Violeta" to 0xFFB388FF,
    "Índigo" to 0xFF5C6BFF,
    "Dorado" to 0xFFD4AF37,
    "Blanco" to 0xFFFFFFFF,
    "Gris claro" to 0xFFC8CCD6,
    "Gris" to 0xFF7A7F8C,
    "Grafito" to 0xFF2A2D35,
    "Negro" to 0xFF000000,
    "Marrón" to 0xFF8D6E4F,
    "Durazno" to 0xFFFFCBA4,
    "Lavanda" to 0xFFD9C7FF,
)

object S {
    // Fondo de pantalla
    val DIM = IntDef("dim", "Oscurecer fondo", 30, 0, 90, 5, "%")
    val WP_RES = ChoiceDef("wpRes", "Resolución del fondo", 0, listOf("Automática", "1080p", "4K (3840 px)"))

    // Colores
    val ACCENT = ColorDef("cAccent", "Acento y borde de foco", 0xFF4C8DFF)
    val TEXT = ColorDef("cText", "Texto principal", 0xFFFFFFFF)
    val MUTED = ColorDef("cMuted", "Texto secundario", 0xFFB4B8C5)
    val TILE = ColorDef("cTile", "Fondo de los iconos", 0x40FFFFFF)
    val PILL = ColorDef("cPill", "Fondo de botones e indicadores", 0x55000000)
    val DRAWER = ColorDef("cDrawer", "Fondo de la ventana Todas las apps", 0xE6101218)
    val PANEL = ColorDef("cPanel", "Fondo de ajustes y menús", 0xF2101218)
    val DR_TITLE = ColorDef("cDrTitle", "Color del título Todas las apps", 0xFFFFFFFF)

    // Iconos
    val ICON = IntDef("iconDp", "Tamaño de iconos en Favoritos", 96, 48, 220, 8, " dp")
    val RADIUS = IntDef("iconRadius", "Redondeo de las esquinas", 18, 0, 60, 2, " dp")
    val GAP = IntDef("iconGap", "Espacio entre iconos", 8, 0, 48, 2, " dp")
    val PAD = IntDef("iconPad", "Margen interior del icono", 8, 0, 30, 2, " dp")
    val SCALE = IntDef("focusScale", "Zoom al enfocar", 110, 100, 150, 2, "%")
    val BORDER = IntDef("focusBorder", "Grosor del borde de foco", 3, 0, 10, 1, " dp")
    val NAMES = BoolDef("showNames", "Mostrar nombre en Favoritos", true)
    val NAME_SIZE = IntDef("nameSize", "Tamaño del nombre", 14, 10, 30, 1, " sp")

    // Barra superior
    val CLOCK24 = BoolDef("clock24", "Hora en formato 24 horas", true)
    val SECONDS = BoolDef("showSeconds", "Mostrar segundos", false)
    val CLOCK_SIZE = IntDef("clockSize", "Tamaño de la hora", 34, 18, 90, 2, " sp")
    val DATE = BoolDef("showDate", "Mostrar fecha", true)
    val DATE_SIZE = IntDef("dateSize", "Tamaño de la fecha", 15, 10, 36, 1, " sp")
    val WIFI = BoolDef("showWifi", "Mostrar Wi-Fi", true)
    val ETH = BoolDef("showEth", "Mostrar Ethernet", true)
    val BT = BoolDef("showBt", "Mostrar Bluetooth", true)
    val PILL_SIZE = IntDef("pillSize", "Tamaño de los indicadores", 15, 10, 30, 1, " sp")
    val SHOW_CLEAN = BoolDef("showClean", "Mostrar botón Limpiar memoria", true)
    val BTN_SIZE = IntDef("btnSize", "Tamaño de los botones", 16, 10, 30, 1, " sp")
    val BAR_X = IntDef("barX", "Margen lateral de la barra", 48, 0, 200, 4, " dp")
    val BAR_Y = IntDef("barY", "Margen superior de la barra", 28, 0, 120, 4, " dp")

    // Favoritos
    val FAV_TITLE = BoolDef("favTitle", "Mostrar el título Favoritos", true)
    val FAV_TITLE_SIZE = IntDef("favTitleSize", "Tamaño del título", 20, 12, 40, 1, " sp")
    val FAV_ALIGN = ChoiceDef("favAlign", "Alineación de los iconos", 0, listOf("Izquierda", "Centro", "Derecha"))
    val FAV_X = IntDef("favX", "Margen lateral", 42, 0, 200, 2, " dp")
    val FAV_BOTTOM = IntDef("favBottom", "Margen inferior", 28, 0, 240, 4, " dp")
    val HINT = BoolDef("showHint", "Mostrar la pista Todas las apps", true)

    // Todas las apps (ventana)
    val DR_COLS = IntDef("drCols", "Columnas", 6, 3, 12, 1)
    val DR_ICON = IntDef("drIcon", "Tamaño de iconos", 96, 48, 220, 8, " dp")
    val DR_NAMES = BoolDef("drNames", "Mostrar nombres", true)
    val DR_W = IntDef("drW", "Ancho de la ventana", 100, 50, 100, 5, "%")
    val DR_H = IntDef("drH", "Alto de la ventana", 80, 40, 100, 5, "%")
    val DR_RADIUS = IntDef("drRadius", "Redondeo de la ventana", 28, 0, 70, 2, " dp")
    val DR_SCRIM = IntDef("drScrim", "Oscurecer lo que queda detrás", 25, 0, 90, 5, "%")
    val DR_TITLE_SIZE = IntDef("drTitleSize", "Tamaño del título", 20, 12, 44, 1, " sp")
    val DR_BEAT = BoolDef("drBeat", "Latido de Todas las apps (pantalla principal)", true)
    val DR_BEAT_SPEED = ChoiceDef("drBeatSpeed", "Velocidad del latido", 1, listOf("Lento", "Normal", "Rápido"))
    val DR_BEAT_MOVE = IntDef("drBeatMove", "Movimiento del latido", 3, 0, 14, 1, " dp")
    val DR_KEEP_BAR = BoolDef("drKeepBar", "Mantener barra superior visible", false)
    val DR_ANIM = IntDef("drAnim", "Duración de la animación", 350, 100, 900, 50, " ms")
}

val Categories: List<Category> = listOf(
    Category("Fondo de pantalla", listOf(S.DIM, S.WP_RES)),
    Category(
        "Colores",
        listOf(S.ACCENT, S.TEXT, S.MUTED, S.TILE, S.PILL, S.DRAWER, S.PANEL, S.DR_TITLE)
    ),
    Category(
        "Iconos y favoritos",
        listOf(
            S.ICON, S.RADIUS, S.GAP, S.PAD, S.SCALE, S.BORDER, S.NAMES, S.NAME_SIZE,
            S.FAV_TITLE, S.FAV_TITLE_SIZE, S.FAV_ALIGN, S.FAV_X, S.FAV_BOTTOM, S.HINT
        )
    ),
    Category(
        "Barra superior",
        listOf(
            S.CLOCK24, S.SECONDS, S.CLOCK_SIZE, S.DATE, S.DATE_SIZE,
            S.WIFI, S.ETH, S.BT, S.PILL_SIZE, S.SHOW_CLEAN, S.BTN_SIZE, S.BAR_X, S.BAR_Y
        )
    ),
    Category(
        "Ventana Todas las apps",
        listOf(
            S.DR_COLS, S.DR_ICON, S.DR_NAMES, S.DR_W, S.DR_H, S.DR_RADIUS, S.DR_SCRIM,
            S.DR_TITLE_SIZE, S.DR_BEAT, S.DR_BEAT_SPEED, S.DR_BEAT_MOVE, S.DR_KEEP_BAR, S.DR_ANIM
        )
    ),
)
