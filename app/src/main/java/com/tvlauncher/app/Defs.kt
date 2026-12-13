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

    // Forma y estilo de los iconos (valores por defecto = estilo Apple TV)
    val SHAPE = ChoiceDef(
        "iconShape", "Forma del icono", 0,
        listOf("Redondeado", "Cuadrado", "Círculo", "Triángulo", "Rombo", "Hexágono", "Estrella", "Píldora")
    )
    val ASPECT = ChoiceDef(
        "iconAspect", "Proporción del icono", 1,
        listOf("1:1 cuadrado", "5:3 estilo Apple TV", "16:9 panorámico", "3:4 vertical")
    )
    val ICON = IntDef("iconDp", "Tamaño de iconos en Favoritos", 120, 48, 240, 8, " dp")
    val RADIUS = IntDef("iconRadius", "Redondeo de las esquinas", 14, 0, 60, 2, " dp")
    val ICON_ALPHA = IntDef("iconAlpha", "Opacidad del icono", 100, 20, 100, 5, "%")
    val ICON_BG = BoolDef("iconBg", "Fondo detrás del icono", true)
    val USE_BANNER = BoolDef("useBanner", "Usar imagen panorámica de la app", true)
    val GAP = IntDef("iconGap", "Espacio entre iconos", 14, 0, 48, 2, " dp")
    val PAD = IntDef("iconPad", "Margen interior del icono", 10, 0, 30, 2, " dp")
    val SCALE = IntDef("focusScale", "Zoom al enfocar", 115, 100, 150, 1, "%")
    val BORDER = IntDef("focusBorder", "Borde de foco (0 = sin borde)", 0, 0, 10, 1, " dp")
    val NAME_MODE = ChoiceDef("nameMode", "Nombre bajo el icono", 2, listOf("Nunca", "Siempre", "Solo al enfocar"))
    val NAME_SIZE = IntDef("nameSize", "Tamaño del nombre", 15, 10, 30, 1, " sp")

    // Animaciones
    val ANIM = ChoiceDef(
        "animMode", "Animaciones", 0,
        listOf("Completas", "Reducidas", "Desactivadas (TV con poca RAM)")
    )
    val LIFT = IntDef("focusLift", "Elevación al enfocar", 8, 0, 24, 2, " dp")
    val GLOW = BoolDef("focusGlow", "Sombra grande al enfocar", true)
    val SHEEN = BoolDef("focusSheen", "Brillo que recorre el icono", true)
    val TILT = BoolDef("focusTilt", "Inclinación 3D al mover el foco", true)
    val DR_BEAT = BoolDef("drBeat", "Latido de Todas las apps (pantalla principal)", true)
    val DR_BEAT_SPEED = ChoiceDef("drBeatSpeed", "Velocidad del latido", 1, listOf("Lento", "Normal", "Rápido"))
    val DR_BEAT_MOVE = IntDef("drBeatMove", "Movimiento del latido", 3, 0, 14, 1, " dp")
    val DR_ANIM = IntDef("drAnim", "Duración de la ventana Todas las apps", 350, 100, 900, 50, " ms")

    // Favoritos
    val FAV_POS = ChoiceDef("favPos", "Posición de Favoritos", 2, listOf("Abajo", "Centro", "Arriba (Apple TV)"))
    val FAV_TITLE = BoolDef("favTitle", "Mostrar el título Favoritos", false)
    val FAV_TITLE_SIZE = IntDef("favTitleSize", "Tamaño del título", 20, 12, 40, 1, " sp")
    val FAV_ALIGN = ChoiceDef("favAlign", "Alineación de los iconos", 0, listOf("Izquierda", "Centro", "Derecha"))
    val FAV_X = IntDef("favX", "Margen lateral", 60, 0, 200, 2, " dp")
    val FAV_BOTTOM = IntDef("favBottom", "Margen inferior", 28, 0, 240, 4, " dp")
    val HINT = BoolDef("showHint", "Mostrar la pista Todas las apps", true)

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

    // Todas las apps (ventana)
    val DR_STYLE = ChoiceDef(
        "drStyle", "Estilo de la ventana", 0,
        listOf("Apple TV (pantalla completa)", "Hoja inferior (clásica)")
    )
    val DR_BLUR = BoolDef("drBlur", "Desenfocar el fondo (Android 12 o más)", true)
    val DR_COLS = IntDef("drCols", "Columnas", 6, 3, 12, 1)
    val DR_ICON = IntDef("drIcon", "Tamaño máximo de iconos", 96, 48, 240, 8, " dp")
    val DR_NAMES = BoolDef("drNames", "Mostrar nombres", true)
    val DR_GAP_X = IntDef("drGapX", "Separación horizontal de iconos", 14, 0, 100, 2, " dp")
    val DR_GAP_Y = IntDef("drGapY", "Separación vertical de iconos", 14, 0, 100, 2, " dp")
    val DR_OFF_Y = IntDef("drOffY", "Subir (−) o bajar (+) los iconos", 0, -60, 200, 4, " dp")
    val DR_PAD_X = IntDef("drPadX", "Margen lateral de la rejilla", 84, 0, 240, 4, " dp")
    val DR_GLASS_FIT = ChoiceDef(
        "drGlassFit", "Ancho del recuadro de favoritos", 1,
        listOf("Toda la fila", "Ajustado a los favoritos")
    )
    val DR_GLASS_X = IntDef("drGlassX", "Margen lateral del recuadro", 14, 0, 60, 2, " dp")
    val DR_GLASS_Y = IntDef("drGlassY", "Margen vertical del recuadro", 4, 0, 60, 2, " dp")
    val DR_GLASS_R = IntDef("drGlassR", "Redondeo del recuadro", 24, 0, 60, 2, " dp")
    val DR_GLASS_A = IntDef("drGlassA", "Opacidad del cristal (0 = oculto)", 10, 0, 60, 2, "%")
    val DR_W = IntDef("drW", "Ancho de la ventana", 100, 50, 100, 5, "%")
    val DR_H = IntDef("drH", "Alto de la ventana", 80, 40, 100, 5, "%")
    val DR_RADIUS = IntDef("drRadius", "Redondeo de la ventana", 28, 0, 70, 2, " dp")
    val DR_SCRIM = IntDef("drScrim", "Oscurecer lo que queda detrás", 45, 0, 90, 5, "%")
    val DR_TITLE_SIZE = IntDef("drTitleSize", "Tamaño del título", 20, 12, 44, 1, " sp")
    val DR_KEEP_BAR = BoolDef("drKeepBar", "Mantener barra superior visible", false)
}

val Categories: List<Category> = listOf(
    Category("Fondo de pantalla", listOf(S.DIM, S.WP_RES)),
    Category("Colores", listOf(S.ACCENT, S.TEXT, S.MUTED, S.TILE, S.PILL, S.DRAWER, S.PANEL, S.DR_TITLE)),
    Category(
        "Forma y estilo de iconos",
        listOf(
            S.SHAPE, S.ASPECT, S.ICON, S.RADIUS, S.ICON_ALPHA, S.ICON_BG, S.USE_BANNER,
            S.GAP, S.PAD, S.SCALE, S.BORDER, S.NAME_MODE, S.NAME_SIZE
        )
    ),
    Category(
        "Animaciones",
        listOf(
            S.ANIM, S.LIFT, S.GLOW, S.SHEEN, S.TILT,
            S.DR_BEAT, S.DR_BEAT_SPEED, S.DR_BEAT_MOVE, S.DR_ANIM
        )
    ),
    Category("Favoritos", listOf(S.FAV_POS, S.FAV_TITLE, S.FAV_TITLE_SIZE, S.FAV_ALIGN, S.FAV_X, S.FAV_BOTTOM, S.HINT)),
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
            S.DR_STYLE, S.DR_BLUR, S.DR_COLS, S.DR_ICON, S.DR_NAMES,
            S.DR_GAP_X, S.DR_GAP_Y, S.DR_OFF_Y, S.DR_PAD_X,
            S.DR_GLASS_FIT, S.DR_GLASS_X, S.DR_GLASS_Y, S.DR_GLASS_R, S.DR_GLASS_A,
            S.DR_W, S.DR_H, S.DR_RADIUS, S.DR_SCRIM,
            S.DR_TITLE_SIZE, S.DR_KEEP_BAR
        )
    ),
)
