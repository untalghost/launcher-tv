package com.tvlauncher.app

import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Colores en uso. Se calculan desde los ajustes y se reparten a toda la interfaz. */
data class Theme(
    val text: Color,
    val muted: Color,
    val accent: Color,
    val tile: Color,
    val pill: Color,
    val panel: Color,
    val drawer: Color,
    val title: Color,
)

val LocalTheme = compositionLocalOf {
    Theme(
        Color.White, Color(0xFFB4B8C5), Color(0xFF4C8DFF), Color(0x40FFFFFF),
        Color(0x55000000), Color(0xF2101218), Color(0xE6101218), Color.White
    )
}

/** Recuerda qué elemento tenía el foco para devolvérselo al volver de un panel. */
class FocusMemory {
    var last: FocusRequester? = null
    /** Último icono de Favoritos que tuvo el foco. */
    var lastFav: FocusRequester? = null
    /** Última dirección pulsada (-1 izquierda, 1 derecha) para la inclinación 3D. */
    var dir: Int = 0
}

val LocalFocusMemory = staticCompositionLocalOf { FocusMemory() }

data class TileStyle(
    val size: Dp,          // alto del icono
    val aspect: Float,     // ancho / alto
    val shape: Int,
    val radius: Dp,
    val pad: Dp,
    val scale: Float,
    val border: Dp,
    val nameMode: Int,     // 0 nunca, 1 siempre, 2 solo al enfocar
    val nameSize: Int,
    val iconAlpha: Float,
    val bg: Boolean,
    val banner: Boolean,
    val glow: Boolean,
    val sheen: Boolean,
    val tilt: Boolean,
    val lift: Dp,
    val anim: Int,         // 0 completas, 1 reducidas, 2 desactivadas
)

val TriangleShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close()
}
val DiamondShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f); lineTo(size.width, size.height / 2f)
    lineTo(size.width / 2f, size.height); lineTo(0f, size.height / 2f); close()
}
val HexagonShape = GenericShape { size, _ ->
    val w = size.width; val h = size.height
    moveTo(w * 0.25f, 0f); lineTo(w * 0.75f, 0f); lineTo(w, h / 2f)
    lineTo(w * 0.75f, h); lineTo(w * 0.25f, h); lineTo(0f, h / 2f); close()
}
val StarShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val ro = min(size.width, size.height) / 2f
    val ri = ro * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) ro else ri
        val ang = Math.toRadians((-90 + i * 36).toDouble())
        val x = cx + (r * cos(ang)).toFloat()
        val y = cy + (r * sin(ang)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun tileShape(kind: Int, radius: Dp): Shape = when (kind) {
    1 -> RectangleShape
    2 -> CircleShape
    3 -> TriangleShape
    4 -> DiamondShape
    5 -> HexagonShape
    6 -> StarShape
    7 -> RoundedCornerShape(50)
    else -> RoundedCornerShape(radius)
}

@Composable
fun T(
    text: String,
    size: Int = 16,
    color: Color = Color.Unspecified,
    bold: Boolean = false,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val c = if (color == Color.Unspecified) LocalTheme.current.text else color
    BasicText(
        text, modifier,
        TextStyle(color = c, fontSize = size.sp, fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal),
        overflow = TextOverflow.Ellipsis, maxLines = maxLines
    )
}

private class KeyFlags { var down = false; var long = false }

/**
 * Teclas del control remoto:
 *  - OK corto  -> onOk (al soltar)
 *  - OK largo o botón Menú -> onLong
 *  - izquierda / derecha -> onLeft / onRight (si existen)
 */
fun Modifier.remoteKeys(
    onOk: () -> Unit,
    onLong: (() -> Unit)? = null,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
): Modifier = composed {
    val flags = remember { KeyFlags() }
    val ok by rememberUpdatedState(onOk)
    val longCb by rememberUpdatedState(onLong)
    val leftCb by rememberUpdatedState(onLeft)
    val rightCb by rememberUpdatedState(onRight)
    onKeyEvent { ev ->
        val code = ev.nativeKeyEvent.keyCode
        val isDown = ev.type == KeyEventType.KeyDown
        val isUp = ev.type == KeyEventType.KeyUp
        when (code) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (isDown) {
                    if (ev.nativeKeyEvent.repeatCount == 0) {
                        flags.down = true; flags.long = false
                    } else if (!flags.long && longCb != null) {
                        flags.long = true; longCb?.invoke()
                    }
                } else if (isUp) {
                    if (flags.down && !flags.long) ok()
                    flags.down = false
                }
                true
            }
            KeyEvent.KEYCODE_MENU -> if (longCb != null) { if (isDown) longCb?.invoke(); true } else false
            KeyEvent.KEYCODE_DPAD_LEFT -> if (leftCb != null) { if (isDown) leftCb?.invoke(); true } else false
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (rightCb != null) { if (isDown) rightCb?.invoke(); true } else false
            else -> false
        }
    }
}

@Composable
fun AppTile(
    label: String,
    style: TileStyle,
    icon: ImageBitmap?,
    banner: ImageBitmap? = null,
    glyph: String? = null,
    modifier: Modifier = Modifier,
    requester: FocusRequester? = null,
    favorite: Boolean = false,
    interactive: Boolean = true,
    onClick: () -> Unit,
    onMenu: (() -> Unit)? = null,
) {
    val th = LocalTheme.current
    val mem = LocalFocusMemory.current
    val density = LocalDensity.current
    val fr = requester ?: remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }

    // Animación de foco: resorte (estilo tvOS), simple, o ninguna.
    val spec: AnimationSpec<Float> = when (style.anim) {
        0 -> spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
        1 -> tween(110)
        else -> snap()
    }
    val f by animateFloatAsState(if (focused) 1f else 0f, spec, label = "focus")
    // Si el icono desaparece (ocultar, quitar de favoritos...), se olvida su "dirección de foco" para no apuntar a la nada.
    DisposableEffect(fr) {
        onDispose {
            if (mem.lastFav === fr) mem.lastFav = null
            if (mem.last === fr) mem.last = null
        }
    }
    val tilt = remember { Animatable(0f) }
    val sheen = remember { Animatable(0f) }
    LaunchedEffect(focused, style.anim) {
        if (focused && style.anim == 0) {
            if (style.sheen) launch { sheen.snapTo(0f); sheen.animateTo(1f, tween(900)) }
            if (style.tilt) {
                tilt.snapTo(mem.dir * 9f)
                tilt.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessVeryLow))
            }
        } else {
            sheen.snapTo(0f); tilt.snapTo(0f)
        }
    }

    val shape = tileShape(style.shape, style.radius)
    val w = style.size * style.aspect
    val glowOn = style.glow && style.anim < 2
    val room = style.size * (style.scale - 1f) / 2f + 6.dp + (if (glowOn) 14.dp else 0.dp)
    val tap by rememberUpdatedState(onClick)
    val menu by rememberUpdatedState(onMenu)
    val special = style.shape in 2..6
    val inner = if (special) style.pad + style.size * 0.1f else style.pad
    val bnr = banner
    val useBanner = style.banner && bnr != null && style.aspect > 1.2f

    Column(
        modifier
            .width(w + room * 2)
            .then(
                if (interactive) {
                    Modifier
                        .remoteKeys(onOk = onClick, onLong = onMenu)
                        .focusRequester(fr)
                        .onFocusChanged {
                            focused = it.isFocused
                            if (it.isFocused) { mem.last = fr; if (favorite) mem.lastFav = fr }
                        }
                        .focusable()
                        .pointerInput(Unit) {
                            detectTapGestures(onLongPress = { menu?.invoke() }, onTap = { tap() })
                        }
                } else Modifier
            )
            .padding(start = room, end = room, top = room + style.lift, bottom = room),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val sh = shape
        Box(
            Modifier
                .size(w, style.size)
                .graphicsLayer {
                    val sc = 1f + (style.scale - 1f) * f
                    scaleX = sc
                    scaleY = sc
                    translationY = -style.lift.toPx() * f
                    rotationY = tilt.value
                    cameraDistance = 14f * density.density
                    if (glowOn) {
                        shadowElevation = 30.dp.toPx() * f.coerceIn(0f, 1.1f)
                        this.shape = sh
                        clip = false
                        ambientShadowColor = Color.Black
                        spotShadowColor = Color.Black
                    }
                }
                .clip(shape)
                .background(if (style.bg) th.tile else Color.Transparent)
                .then(
                    if (focused && style.border.value > 0f) Modifier.border(style.border, th.accent, shape)
                    else Modifier
                )
                .drawWithContent {
                    drawContent()
                    val p = sheen.value
                    if (p > 0f && p < 1f) {
                        val ww = size.width
                        val x = -ww * 0.6f + ww * 1.8f * p
                        drawRect(
                            Brush.linearGradient(
                                0f to Color.Transparent,
                                0.5f to Color.White.copy(alpha = 0.30f),
                                1f to Color.Transparent,
                                start = Offset(x, 0f),
                                end = Offset(x + ww * 0.5f, size.height)
                            )
                        )
                    }
                },
            contentAlignment = if (style.shape == 3) Alignment.BottomCenter else Alignment.Center
        ) {
            if (useBanner && bnr != null) {
                Image(bnr, label, Modifier.fillMaxSize().alpha(style.iconAlpha), contentScale = ContentScale.Crop)
            } else if (icon != null) {
                Image(icon, label, Modifier.fillMaxSize().padding(inner).alpha(style.iconAlpha))
            } else if (glyph != null) {
                BasicText(glyph, style = TextStyle(color = th.text, fontSize = (style.size.value * 0.45f).sp))
            }
        }
        if (style.nameMode != 0) {
            Spacer(Modifier.height(10.dp + style.lift))
            T(
                label, style.nameSize,
                modifier = Modifier.graphicsLayer {
                    alpha = if (style.nameMode == 1) 0.7f + 0.3f * f.coerceIn(0f, 1f) else f.coerceIn(0f, 1f)
                }
            )
        }
    }
}

@Composable
fun FocusRow(
    accent: Color,
    modifier: Modifier = Modifier,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val tap by rememberUpdatedState(onClick)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (focused) Color(0x33FFFFFF) else Color.Transparent)
            .border(if (focused) 2.dp else 0.dp, if (focused) accent else Color.Transparent, shape)
            .remoteKeys(onOk = onClick, onLeft = onLeft, onRight = onRight)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .pointerInput(Unit) { detectTapGestures { tap() } }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Botón redondeado de la barra superior (Ajustes, Limpiar memoria). */
@Composable
fun ToolButton(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    requester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val th = LocalTheme.current
    val mem = LocalFocusMemory.current
    val fr = requester ?: remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val tap by rememberUpdatedState(onClick)
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(if (focused) Color(0x55FFFFFF) else th.pill)
            .border(if (focused) 3.dp else 0.dp, if (focused) th.accent else Color.Transparent, shape)
            .remoteKeys(onOk = onClick)
            .focusRequester(fr)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) mem.last = fr }
            .focusable()
            .pointerInput(Unit) { detectTapGestures { tap() } }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        T(text, size)
    }
}

@Composable
fun Pill(label: String, on: Boolean, size: Int) {
    val th = LocalTheme.current
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(th.pill)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) th.accent else Color(0xFF6B7080)))
        Spacer(Modifier.width(8.dp))
        T(label, size, color = if (on) th.text else th.muted)
    }
}
