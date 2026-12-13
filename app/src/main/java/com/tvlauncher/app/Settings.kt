package com.tvlauncher.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private fun yn(b: Boolean) = if (b) "Sí" else "No"

private fun colorText(argb: Long): String {
    val pct = (((argb shr 24) and 0xFFL) * 100L / 255L).toInt()
    return String.format(Locale.US, "#%06X · %d%%", argb and 0xFFFFFFL, pct)
}

sealed class Page {
    object Main : Page()
    data class Cat(val i: Int) : Page()
    object Wall : Page()
    data class Col(val def: ColorDef, val cat: Int) : Page()
}

@Composable
fun SettingRow(
    title: String, value: String, accent: Color,
    modifier: Modifier = Modifier,
    onLeft: (() -> Unit)? = null, onRight: (() -> Unit)? = null,
    swatch: Color? = null,
    onClick: () -> Unit,
) {
    FocusRow(accent, modifier, onLeft, onRight, onClick) {
        T(title, 18, modifier = Modifier.weight(1f))
        if (swatch != null) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.dp, Color(0x88FFFFFF), CircleShape)
            )
            Spacer(Modifier.width(10.dp))
        }
        T(value, 18, color = accent)
    }
}

/** Una fila de ajustes creada automáticamente a partir de su descripción en Defs.kt. */
@Composable
fun DefRow(
    d: Def, state: LauncherState, accent: Color,
    modifier: Modifier = Modifier,
    onColor: (ColorDef) -> Unit,
) {
    when (d) {
        is IntDef -> SettingRow(
            d.title, "${state[d]}${d.unit}", accent, modifier,
            onLeft = { state[d] = state[d] - d.step },
            onRight = { state[d] = state[d] + d.step }
        ) { state[d] = if (state[d] >= d.max) d.min else state[d] + d.step }

        is BoolDef -> SettingRow(
            d.title, yn(state[d]), accent, modifier,
            onLeft = { state[d] = !state[d] },
            onRight = { state[d] = !state[d] }
        ) { state[d] = !state[d] }

        is ChoiceDef -> {
            val n = d.options.size
            SettingRow(
                d.title, d.options[state[d]], accent, modifier,
                onLeft = { state[d] = (state[d] + n - 1) % n },
                onRight = { state[d] = (state[d] + 1) % n }
            ) { state[d] = (state[d] + 1) % n }
        }

        is ColorDef -> SettingRow(
            d.title, colorText(state.argb(d)), accent, modifier, swatch = state[d]
        ) { onColor(d) }
    }
}

@Composable
fun SettingsPanel(
    state: LauncherState,
    onClean: () -> Unit,
    onPreviewDrawer: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val th = LocalTheme.current
    val accent = th.accent
    var page by remember { mutableStateOf<Page>(Page.Main) }
    var lastCat by remember { mutableIntStateOf(0) }
    var confirmReset by remember { mutableStateOf(false) }
    var styleMsg by remember { mutableStateOf("") }
    val first = remember(page) { FocusRequester() }
    val scope = rememberCoroutineScope()
    var updStatus by remember { mutableStateOf("Buscar") }
    var updInfo by remember { mutableStateOf<Updater.Info?>(null) }
    var updBusy by remember { mutableStateOf(false) }

    fun onUpdate() {
        if (updBusy) return
        val info = updInfo
        scope.launch {
            updBusy = true
            try {
                if (info == null) {
                    updStatus = "Buscando…"
                    val latest = Updater.latest()
                    if (latest.code > Updater.installedCode(ctx)) {
                        updInfo = latest
                        updStatus = "Hay una nueva: pulsa para instalar"
                    } else {
                        updStatus = "Ya tienes la última versión"
                    }
                } else {
                    updStatus = "Descargando 0%"
                    val apk = Updater.download(ctx, info.url) { updStatus = "Descargando $it%" }
                    updStatus = "Instalando…"
                    if (!Updater.install(ctx, apk)) updStatus = "Permite instalar y pulsa de nuevo"
                }
            } catch (e: Exception) {
                updStatus = "Error: ${e.message}"
            } finally {
                updBusy = false
            }
        }
    }

    BackHandler {
        when (val p = page) {
            is Page.Main -> onClose()
            is Page.Cat -> page = Page.Main
            is Page.Wall -> page = Page.Cat(0)
            is Page.Col -> page = Page.Cat(p.cat)
        }
    }
    LaunchedEffect(page) { delay(150); runCatching { first.requestFocus() } }

    // Si el foco se pierde dentro de Ajustes (por ejemplo al desplazar listas largas), se recupera solo.
    var panelFocus by remember { mutableStateOf(true) }
    LaunchedEffect(panelFocus, page) {
        if (!panelFocus) {
            repeat(10) {
                delay(150)
                if (panelFocus) return@LaunchedEffect
                runCatching { first.requestFocus() }
            }
        }
    }

    // Vista previa en vivo: la ventana "Todas las apps" se abre sola mientras la editas
    // y se cierra al salir de esa categoría (los ajustes se quedan abiertos).
    val wantPreview = when (val p = page) {
        is Page.Cat -> p.i == 6
        is Page.Col -> p.def === S.DRAWER || p.def === S.DR_TITLE
        else -> false
    }
    LaunchedEffect(wantPreview) { onPreviewDrawer(wantPreview) }
    DisposableEffect(Unit) { onDispose { onPreviewDrawer(false) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            state.wallpaper = "uri:$uri"
        }
    }

    val title = when (val p = page) {
        is Page.Main -> "Ajustes del launcher"
        is Page.Cat -> Categories[p.i].title
        is Page.Wall -> "Imagen de fondo"
        is Page.Col -> p.def.title
    }

    Row(Modifier.fillMaxSize()) {
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.width(580.dp).fillMaxHeight().background(th.panel)
                .onFocusChanged { panelFocus = it.hasFocus }
                .padding(32.dp)
        ) {
            T(title, 28, bold = true, modifier = Modifier.padding(bottom = 12.dp))

            val shown = page
            if (shown is Page.Col) {
                val argb = state.argb(shown.def)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(argb.toInt()))
                        .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.height(4.dp))
            }

            key(page) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (val p = page) {
                        is Page.Main -> {
                            Categories.forEachIndexed { i, c ->
                                item {
                                    SettingRow(
                                        c.title, "›", accent,
                                        if (i == lastCat) Modifier.focusRequester(first) else Modifier
                                    ) { lastCat = i; page = Page.Cat(i) }
                                }
                            }
                            item {
                                SettingRow("Aplicar estilo Apple TV", if (styleMsg == "a") "Aplicado ✓" else "", accent) {
                                    state.applyAppleTv(); styleMsg = "a"
                                }
                            }
                            item {
                                SettingRow("Aplicar estilo clásico", if (styleMsg == "c") "Aplicado ✓" else "", accent) {
                                    state.applyClassic(); styleMsg = "c"
                                }
                            }
                            item {
                                SettingRow("Restaurar apps ocultas", "${state.hidden.size} ocultas", accent) {
                                    state.setHidden(emptySet())
                                }
                            }
                            item { SettingRow("Limpiar memoria ahora", "", accent) { onClean() } }
                            item {
                                SettingRow("Actualizar launcher (v${Updater.installedCode(ctx)})", updStatus, accent) { onUpdate() }
                            }
                            item {
                                SettingRow(
                                    "Restablecer todos los ajustes",
                                    if (confirmReset) "Pulsa de nuevo" else "", accent
                                ) {
                                    if (confirmReset) { state.resetAll(); confirmReset = false; page = Page.Main }
                                    else confirmReset = true
                                }
                            }
                            item { SettingRow("Cerrar", "", accent) { onClose() } }
                        }

                        is Page.Cat -> {
                            val cat = Categories[p.i]
                            item {
                                SettingRow("‹ Volver", "", accent, Modifier.focusRequester(first)) { page = Page.Main }
                            }
                            if (p.i == 0) {
                                item {
                                    SettingRow("Elegir imagen o degradado", Wallpapers.displayName(state.wallpaper), accent) {
                                        page = Page.Wall
                                    }
                                }
                            }
                            cat.defs.forEach { d ->
                                item { DefRow(d, state, accent) { c -> page = Page.Col(c, p.i) } }
                            }
                            item { SettingRow("Restablecer esta categoría", "", accent) { state.reset(cat.defs) } }
                        }

                        is Page.Wall -> {
                            item { SettingRow("‹ Volver", "", accent, Modifier.focusRequester(first)) { page = Page.Cat(0) } }
                            Wallpapers.gradients.forEachIndexed { i, g ->
                                item {
                                    SettingRow(g.first, if (state.wallpaper == "grad:$i") "✓" else "", accent) {
                                        state.wallpaper = "grad:$i"
                                    }
                                }
                            }
                            val files = Wallpapers.listFiles(ctx)
                            files.forEach { f ->
                                item {
                                    val spec = "file:${f.absolutePath}"
                                    SettingRow(f.name, if (state.wallpaper == spec) "✓" else "", accent) {
                                        state.wallpaper = spec
                                    }
                                }
                            }
                            item {
                                SettingRow(
                                    "Elegir con el explorador de archivos…",
                                    if (state.wallpaper.startsWith("uri:")) "✓" else "", accent
                                ) {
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
                                    13, color = th.muted, maxLines = 5, modifier = Modifier.padding(top = 12.dp, start = 8.dp)
                                )
                            }
                        }

                        is Page.Col -> {
                            val d = p.def
                            fun setComp(shift: Int, v: Int) {
                                val cur = state.argb(d)
                                val mask = 0xFFL shl shift
                                state.setArgb(d, (cur and mask.inv()) or (v.coerceIn(0, 255).toLong() shl shift))
                            }
                            fun comp(shift: Int): Int = ((state.argb(d) shr shift) and 0xFFL).toInt()
                            fun paletteIndex(): Int {
                                val rgb = state.argb(d) and 0xFFFFFFL
                                return Palette.indexOfFirst { (it.second and 0xFFFFFFL) == rgb }
                            }
                            fun pick(delta: Int) {
                                val n = Palette.size
                                val idx = paletteIndex()
                                val ni = if (idx < 0) (if (delta > 0) 0 else n - 1) else (idx + delta + n) % n
                                val cur = state.argb(d)
                                state.setArgb(d, (cur and 0xFF000000L) or (Palette[ni].second and 0xFFFFFFL))
                            }
                            fun channel(label: String, shift: Int): @Composable () -> Unit = {
                                SettingRow(
                                    label, "${comp(shift)}", accent,
                                    onLeft = { setComp(shift, comp(shift) - 5) },
                                    onRight = { setComp(shift, comp(shift) + 5) }
                                ) { setComp(shift, if (comp(shift) >= 255) 0 else comp(shift) + 5) }
                            }

                            item { SettingRow("‹ Volver", "", accent, Modifier.focusRequester(first)) { page = Page.Cat(p.cat) } }
                            item {
                                val idx = paletteIndex()
                                SettingRow(
                                    "Colores predefinidos",
                                    if (idx >= 0) Palette[idx].first else "Personalizado", accent,
                                    onLeft = { pick(-1) }, onRight = { pick(1) }
                                ) { pick(1) }
                            }
                            item { channel("Rojo", 16)() }
                            item { channel("Verde", 8)() }
                            item { channel("Azul", 0)() }
                            item {
                                val pct = (comp(24) * 100 / 255)
                                SettingRow(
                                    "Opacidad", "$pct%", accent,
                                    onLeft = { setComp(24, (((comp(24) * 100 / 255) - 5).coerceAtLeast(0)) * 255 / 100) },
                                    onRight = { setComp(24, (((comp(24) * 100 / 255) + 5).coerceAtMost(100)) * 255 / 100) }
                                ) { setComp(24, if (pct >= 100) 0 else ((pct + 5).coerceAtMost(100)) * 255 / 100) }
                            }
                            item { SettingRow("Restablecer este color", "", accent) { state.reset(listOf(d)) } }
                        }
                    }
                }
            }
        }
    }
}
