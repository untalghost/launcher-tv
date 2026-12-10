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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Muted = Color(0xFFB4B8C5)

@Composable
fun T(
    text: String,
    size: Int = 16,
    color: Color = Color.White,
    bold: Boolean = false,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    BasicText(
        text, modifier,
        TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal),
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
    size: Dp,
    accent: Color,
    icon: ImageBitmap?,
    glyph: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onMenu: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.1f else 1f, tween(120), label = "scale")
    val shape = RoundedCornerShape(18.dp)
    val tap by rememberUpdatedState(onClick)
    val menu by rememberUpdatedState(onMenu)
    Column(
        modifier
            .width(size + 28.dp)
            .remoteKeys(onOk = onClick, onLong = onMenu)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { menu?.invoke() }, onTap = { tap() })
            }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(shape)
                .background(Color(0x40FFFFFF))
                .border(if (focused) 3.dp else 0.dp, if (focused) accent else Color.Transparent, shape),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(icon, label, Modifier.fillMaxSize().padding(8.dp))
            } else if (glyph != null) {
                BasicText(glyph, style = TextStyle(color = Color.White, fontSize = (size.value * 0.45f).sp))
            }
        }
        Spacer(Modifier.height(6.dp))
        T(label, 14, modifier = Modifier.alpha(if (focused) 1f else 0.75f))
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

@Composable
fun Pill(label: String, on: Boolean, accent: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x55000000))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) accent else Color(0xFF6B7080)))
        Spacer(Modifier.width(8.dp))
        T(label, 15, color = if (on) Color.White else Muted)
    }
}
