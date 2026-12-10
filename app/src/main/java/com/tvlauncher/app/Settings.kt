package com.tvlauncher.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private fun yn(b: Boolean) = if (b) "Sí" else "No"

@Composable
fun SettingRow(
    title: String, value: String, accent: Color,
    modifier: Modifier = Modifier,
    onLeft: (() -> Unit)? = null, onRight: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    FocusRow(accent, modifier, onLeft, onRight, onClick) {
        T(title, 18, modifier = Modifier.weight(1f))
        T(value, 18, color = accent)
    }
}

@Composable
fun SettingsPanel(state: LauncherState, accent: Color, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var page by remember { mutableStateOf("main") }
    var confirmReset by remember { mutableStateOf(false) }
    val first = remember(page) { FocusRequester() }

    BackHandler { if (page == "main") onClose() else page = "main" }
    LaunchedEffect(page) { delay(150); runCatching { first.requestFocus() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            state.wallpaper = "uri:$uri"
        }
    }

    Row(Modifier.fillMaxSize()) {
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.width(560.dp).fillMaxHeight().background(Color(0xF2101218)).padding(32.dp)
        ) {
            T(if (page == "main") "Ajustes" else "Fondo de pantalla", 28, bold = true, modifier = Modifier.padding(bottom = 16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (page == "main") {
                    item {
                        SettingRow("Fondo de pantalla", Wallpapers.displayName(state.wallpaper), accent, Modifier.focusRequester(first)) {
                            page = "wallpaper"
                        }
                    }
                    item {
                        SettingRow("Oscurecer fondo", "${state.dim}%", accent,
                            onLeft = { state.dim = (state.dim - 10).coerceAtLeast(0) },
                            onRight = { state.dim = (state.dim + 10).coerceAtMost(80) }
                        ) { state.dim = if (state.dim >= 80) 0 else state.dim + 10 }
                    }
                    item {
                        val names = listOf("Automática", "1080p", "4K (3840 px)")
                        SettingRow("Resolución del fondo", names[state.wpRes.coerceIn(0, 2)], accent,
                            onLeft = { state.wpRes = (state.wpRes + 2) % 3 },
                            onRight = { state.wpRes = (state.wpRes + 1) % 3 }
                        ) { state.wpRes = (state.wpRes + 1) % 3 }
                    }
                    item {
                        val names = listOf("Pequeño", "Mediano", "Grande")
                        SettingRow("Tamaño de iconos", names[state.iconSize.coerceIn(0, 2)], accent,
                            onLeft = { state.iconSize = (state.iconSize + 2) % 3 },
                            onRight = { state.iconSize = (state.iconSize + 1) % 3 }
                        ) { state.iconSize = (state.iconSize + 1) % 3 }
                    }
                    item {
                        SettingRow("Columnas en todas las apps", "${state.columns}", accent,
                            onLeft = { state.columns = (state.columns - 1).coerceAtLeast(4) },
                            onRight = { state.columns = (state.columns + 1).coerceAtMost(8) }
                        ) { state.columns = if (state.columns >= 8) 4 else state.columns + 1 }
                    }
                    item {
                        val n = Accents.size
                        SettingRow("Color de acento", Accents[state.accent.coerceIn(0, n - 1)].first, accent,
                            onLeft = { state.accent = (state.accent + n - 1) % n },
                            onRight = { state.accent = (state.accent + 1) % n }
                        ) { state.accent = (state.accent + 1) % n }
                    }
                    item {
                        SettingRow("Formato de hora", if (state.clock24) "24 horas" else "12 horas", accent,
                            onLeft = { state.clock24 = !state.clock24 },
                            onRight = { state.clock24 = !state.clock24 }
                        ) { state.clock24 = !state.clock24 }
                    }
                    item { SettingRow("Mostrar fecha", yn(state.showDate), accent) { state.showDate = !state.showDate } }
                    item { SettingRow("Mostrar Wi-Fi", yn(state.showWifi), accent) { state.showWifi = !state.showWifi } }
                    item { SettingRow("Mostrar Ethernet", yn(state.showEth), accent) { state.showEth = !state.showEth } }
                    item { SettingRow("Mostrar Bluetooth", yn(state.showBt), accent) { state.showBt = !state.showBt } }
                    item {
                        SettingRow("Restaurar apps ocultas", "${state.hidden.size} ocultas", accent) {
                            state.setHidden(emptySet())
                        }
                    }
                    item {
                        SettingRow("Restablecer todos los ajustes", if (confirmReset) "Pulsa de nuevo" else "", accent) {
                            if (confirmReset) { state.resetAll(); confirmReset = false; page = "main" }
                            else confirmReset = true
                        }
                    }
                    item { SettingRow("Cerrar", "", accent) { onClose() } }
                } else {
                    item { SettingRow("‹ Volver", "", accent, Modifier.focusRequester(first)) { page = "main" } }
                    Wallpapers.gradients.forEachIndexed { i, g ->
                        item {
                            SettingRow(g.first, if (state.wallpaper == "grad:$i") "✓" else "", accent) {
                                state.wallpaper = "grad:$i"
                            }
                        }
                    }
                    items(Wallpapers.listFiles(ctx).size) { idx ->
                        val f = Wallpapers.listFiles(ctx)[idx]
                        val spec = "file:${f.absolutePath}"
                        SettingRow(f.name, if (state.wallpaper == spec) "✓" else "", accent) { state.wallpaper = spec }
                    }
                    item {
                        SettingRow("Elegir con el explorador de archivos…", if (state.wallpaper.startsWith("uri:")) "✓" else "", accent) {
                            try { picker.launch(arrayOf("image/*")) }
                            catch (e: ActivityNotFoundException) {
                                Toast.makeText(
                                    ctx,
                                    "Esta TV no tiene explorador de archivos. Copia la imagen a la carpeta indicada abajo.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                    item {
                        T(
                            "También puedes copiar imágenes JPG, PNG o WEBP (hasta 4K y más) a:\n${Wallpapers.folder(ctx).absolutePath}",
                            13, color = Muted, maxLines = 5, modifier = Modifier.padding(top = 12.dp, start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
