package com.tvlauncher.app

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
}

val LocalFocusMemory = staticCompositionLocalOf { FocusMemory() }

data class TileStyle(
    val size: Dp,
    val radius: Dp,
    val pad: Dp,
    val scale: Float,
    val border: Dp,
    val showName: Boolean,
    val nameSize: Int,
)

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
    glyph: String? = null,
    modifier: Modifier = Modifier,
    requester: FocusRequester? = null,
    favorite: Boolean = false,
    onClick: () -> Unit,
    onMenu: (() -> Unit)? = null,
) {
    val th = LocalTheme.current
    val mem = LocalFocusMemory.current
    val fr = requester ?: remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) style.scale else 1f, tween(120), label = "scale")
    val shape = RoundedCornerShape(style.radius)
    val tap by rememberUpdatedState(onClick)
    val menu by rememberUpdatedState(onMenu)
    // Espacio extra para que el zoom no quede recortado por la lista.
    val room = style.size * (style.scale - 1f) / 2f + 6.dp
    Column(
        modifier
            .width(style.size + 28.dp)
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
            .padding(room),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(style.size)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(shape)
                .background(th.tile)
                .border(if (focused) style.border else 0.dp, if (focused) th.accent else Color.Transparent, shape),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(icon, label, Modifier.fillMaxSize().padding(style.pad))
            } else if (glyph != null) {
                BasicText(glyph, style = TextStyle(color = th.text, fontSize = (style.size.value * 0.45f).sp))
            }
        }
        if (style.showName) {
            Spacer(Modifier.height(6.dp + style.size * (style.scale - 1f) / 2f))
            T(label, style.nameSize, modifier = Modifier.alpha(if (focused) 1f else 0.75f))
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
