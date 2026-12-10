package com.tvlauncher.app

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(state: LauncherState, resumeTick: Int, homeTick: Int) {
    val ctx = LocalContext.current
    val apps = remember(resumeTick) { loadApps(ctx) }
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    val hidden = state.hidden
    val favApps = state.favorites.mapNotNull { byPkg[it] }.filter { it.pkg !in hidden }
    val visible = apps.filter { it.pkg !in hidden }
    val accent = Accents[state.accent.coerceIn(0, Accents.lastIndex)].second
    val tileSize = listOf(72, 96, 120)[state.iconSize.coerceIn(0, 2)].dp

    var showSettings by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(apps) {
        if (!state.hasFavorites && apps.isNotEmpty()) state.setFavorites(apps.take(8).map { it.pkg })
    }
    LaunchedEffect(Unit) { delay(400); runCatching { firstFocus.requestFocus() } }
    LaunchedEffect(homeTick) {
        if (homeTick > 0) {
            showSettings = false; menuApp = null
            listState.animateScrollToItem(0)
            delay(100); runCatching { firstFocus.requestFocus() }
        }
    }
    BackHandler {
        scope.launch {
            listState.animateScrollToItem(0)
            runCatching { firstFocus.requestFocus() }
        }
    }

    fun launch(app: AppInfo) {
        try { ctx.startActivity(app.launch) }
        catch (e: Exception) { Toast.makeText(ctx, "No se pudo abrir ${app.label}", Toast.LENGTH_SHORT).show() }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        WallpaperLayer(state)
        Column(Modifier.fillMaxSize().focusProperties { canFocus = !showSettings }) {
            TopBar(state, accent)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val screenH = maxHeight
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 48.dp)) {
                    item {
                        Column(Modifier.fillMaxWidth().height(screenH), verticalArrangement = Arrangement.Bottom) {
                            T("Favoritos", 20, bold = true, modifier = Modifier.padding(start = 48.dp, bottom = 8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 42.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(favApps, key = { _, a -> a.pkg }) { idx, app ->
                                    AppItem(
                                        app, state, tileSize, accent,
                                        modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier,
                                        onLaunch = { launch(it) }, onMenu = { menuApp = it }
                                    )
                                }
                                item {
                                    AppTile(
                                        "Ajustes", tileSize, accent, null, glyph = "⚙",
                                        modifier = if (favApps.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier,
                                        onClick = { showSettings = true }
                                    )
                                }
                            }
                            T("▼  Todas las apps", 14, color = Muted, modifier = Modifier.padding(start = 48.dp, top = 12.dp, bottom = 28.dp))
                        }
                    }
                    item { T("Todas las apps", 20, bold = true, modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)) }
                    items(visible.chunked(state.columns.coerceIn(3, 10))) { row ->
                        Row(Modifier.padding(horizontal = 42.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { app ->
                                AppItem(app, state, tileSize, accent, onLaunch = { launch(it) }, onMenu = { menuApp = it })
                            }
                        }
                    }
                }
            }
        }
        if (showSettings) SettingsPanel(state, accent) { showSettings = false }
        menuApp?.let { AppMenu(it, state, accent) { menuApp = null } }
    }
}

@Composable
fun AppItem(
    app: AppInfo, state: LauncherState, size: Dp, accent: Color,
    modifier: Modifier = Modifier,
    onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit,
) {
    val ctx = LocalContext.current
    val icon by produceState<ImageBitmap?>(cachedIcon(app.pkg), app.pkg) {
        if (value == null) value = withContext(Dispatchers.Default) { appIcon(ctx, app.pkg) }
    }
    AppTile(
        state.label(app.pkg, app.label), size, accent, icon,
        modifier = modifier, onClick = { onLaunch(app) }, onMenu = { onMenu(app) }
    )
}

@Composable
fun WallpaperLayer(state: LauncherState) {
    val ctx = LocalContext.current
    val spec = state.wallpaper
    val maxW = when (state.wpRes) {
        1 -> 1920
        2 -> 3840
        else -> ctx.resources.displayMetrics.widthPixels.coerceIn(1280, 3840)
    }
    val bmp by produceState<ImageBitmap?>(null, spec, maxW) {
        value = if (spec.startsWith("grad:")) null else Wallpapers.load(ctx, spec, maxW)
    }
    val img = bmp
    if (img != null && !spec.startsWith("grad:")) {
        Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    } else {
        val idx = (spec.removePrefix("grad:").toIntOrNull() ?: 0).coerceIn(0, Wallpapers.gradients.lastIndex)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(Wallpapers.gradients[idx].second)))
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.dim / 100f)))
}

@Composable
fun TopBar(state: LauncherState, accent: Color) {
    val ctx = LocalContext.current
    val conn by produceState(readConn(ctx)) { while (true) { value = readConn(ctx); delay(4000) } }
    val now by produceState(Date()) { while (true) { value = Date(); delay(2000) } }
    val timeFmt = if (state.clock24) "HH:mm" else "h:mm a"
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.showWifi) Pill("Wi-Fi", conn.wifi, accent)
            if (state.showEth) Pill("Ethernet", conn.eth, accent)
            if (state.showBt) Pill("Bluetooth", conn.bt, accent)
        }
        Column(horizontalAlignment = Alignment.End) {
            T(SimpleDateFormat(timeFmt, Locale.getDefault()).format(now), 34, bold = true)
            if (state.showDate) {
                T(SimpleDateFormat("EEEE d 'de' MMMM", Locale.getDefault()).format(now), 15, color = Muted)
            }
        }
    }
}

@Composable
fun AppMenu(app: AppInfo, state: LauncherState, accent: Color, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val favs = state.favorites
    val isFav = app.pkg in favs
    var renaming by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    val shape = RoundedCornerShape(20.dp)

    fun move(d: Int) {
        val l = favs.toMutableList()
        val i = l.indexOf(app.pkg)
        val j = i + d
        if (i >= 0 && j in l.indices) { l.removeAt(i); l.add(j, app.pkg); state.setFavorites(l) }
    }

    LaunchedEffect(renaming) { if (!renaming) { delay(100); runCatching { first.requestFocus() } } }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(440.dp).clip(shape).background(Color(0xFF1B1E27)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            T(state.label(app.pkg, app.label), 22, bold = true, modifier = Modifier.padding(bottom = 10.dp))
            if (renaming) {
                var text by remember { mutableStateOf(state.label(app.pkg, app.label)) }
                val fr = remember { FocusRequester() }
                LaunchedEffect(Unit) { delay(100); runCatching { fr.requestFocus() } }
                BasicTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        state.rename(app.pkg, if (text == app.label) "" else text); onClose()
                    }),
                    modifier = Modifier.fillMaxWidth().focusRequester(fr)
                        .border(2.dp, accent, RoundedCornerShape(12.dp)).padding(14.dp)
                )
                T("Confirma con el teclado. Vacío = nombre original.", 13, color = Muted, modifier = Modifier.padding(top = 8.dp))
            } else {
                val actions = buildList<Pair<String, () -> Unit>> {
                    add((if (isFav) "Quitar de favoritos" else "Añadir a favoritos") to {
                        state.setFavorites(if (isFav) favs - app.pkg else favs + app.pkg); onClose()
                    })
                    if (isFav) {
                        add("Mover a la izquierda" to { move(-1) })
                        add("Mover a la derecha" to { move(1) })
                    }
                    add("Renombrar" to { renaming = true })
                    add("Ocultar" to {
                        state.setHidden(state.hidden + app.pkg)
                        state.setFavorites(favs - app.pkg); onClose()
                    })
                    add("Información de la app" to {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }; onClose()
                    })
                    add("Desinstalar" to {
                        runCatching {
                            ctx.startActivity(
                                Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }; onClose()
                    })
                    add("Cerrar" to { onClose() })
                }
                actions.forEachIndexed { i, (title, action) ->
                    FocusRow(accent, if (i == 0) Modifier.focusRequester(first) else Modifier, onClick = action) {
                        T(title, 18)
                    }
                }
            }
        }
    }
}
