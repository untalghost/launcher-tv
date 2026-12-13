package com.tvlauncher.app

import android.content.Intent
import android.os.Build
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun tileStyle(state: LauncherState, drawer: Boolean): TileStyle {
    val shape = state[S.SHAPE]
    val base = listOf(1f, 5f / 3f, 16f / 9f, 0.75f)[state[S.ASPECT].coerceIn(0, 3)]
    val aspect = if (shape in 2..6) 1f else base
    return TileStyle(
        size = (if (drawer) state[S.DR_ICON] else state[S.ICON]).dp,
        aspect = aspect,
        shape = shape,
        radius = state[S.RADIUS].dp,
        pad = state[S.PAD].dp,
        scale = state[S.SCALE] / 100f,
        border = state[S.BORDER].dp,
        nameMode = if (!drawer) state[S.NAME_MODE]
            else if (!state[S.DR_NAMES]) 0
            else if (state[S.DR_STYLE] == 0) state[S.NAME_MODE] else 1,
        nameSize = state[S.NAME_SIZE],
        iconAlpha = state[S.ICON_ALPHA] / 100f,
        bg = state[S.ICON_BG],
        banner = state[S.USE_BANNER] && state[S.ANIM] < 2,
        glow = state[S.GLOW],
        sheen = state[S.SHEEN],
        tilt = state[S.TILT],
        lift = state[S.LIFT].dp,
        anim = state[S.ANIM],
    )
}

@Composable
fun HomeScreen(state: LauncherState, resumeTick: Int, homeTick: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // La lista de apps se lee en segundo plano para no congelar la pantalla al volver de otra app.
    val apps by produceState(emptyList<AppInfo>(), resumeTick) {
        value = withContext(Dispatchers.Default) { loadApps(ctx) }
    }
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    val hidden = state.hidden
    val favApps = state.favorites.mapNotNull { byPkg[it] }.filter { it.pkg !in hidden }
    val visible = apps.filter { it.pkg !in hidden }
    // Estilo Apple TV: arriba van tus favoritos tal cual (sin interacción) y abajo el resto de apps.
    val favSet = favApps.map { it.pkg }.toSet()
    val drawerApps = if (state[S.DR_STYLE] == 0) visible.filter { it.pkg !in favSet } else visible

    val theme = Theme(
        text = state[S.TEXT], muted = state[S.MUTED], accent = state[S.ACCENT],
        tile = state[S.TILE], pill = state[S.PILL], panel = state[S.PANEL],
        drawer = state[S.DRAWER], title = state[S.DR_TITLE],
    )
    val mem = remember { FocusMemory() }

    var showSettings by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var anyFocus by remember { mutableStateOf(true) }
    var cleaning by remember { mutableStateOf(false) }
    var favHasFocus by remember { mutableStateOf(false) }
    var drawerHasFocus by remember { mutableStateOf(false) }
    val favNonEmpty by rememberUpdatedState(favApps.isNotEmpty())
    val focusManager = LocalFocusManager.current

    val firstFocus = remember { FocusRequester() }
    val settingsReq = remember { FocusRequester() }
    val drawerFirst = remember { FocusRequester() }

    val anim = state[S.ANIM]
    val drawerMs = when (anim) { 2 -> 0; 1 -> minOf(state[S.DR_ANIM], 180); else -> state[S.DR_ANIM] }
    val progress by animateFloatAsState(
        if (drawerOpen) 1f else 0f, tween(drawerMs), label = "drawer"
    )

    // La ventana sigue compuesta mientras dura la animación de cierre y luego se libera (ahorra RAM).
    var drawerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(drawerOpen) {
        if (drawerOpen) drawerVisible = true
        else {
            delay(drawerMs + 80L)
            if (!drawerOpen) drawerVisible = false
        }
    }

    // Pone el foco en Favoritos y comprueba que de verdad llegó (si el icono recordado ya no existe, usa el primero).
    suspend fun focusFavorites() {
        for (i in 0 until 8) {
            if (i == 3) mem.lastFav = null
            runCatching { (mem.lastFav ?: firstFocus).requestFocus() }
            delay(70)
            if (favHasFocus) return
        }
        focusManager.moveFocus(FocusDirection.Down)
    }

    // Devuelve el foco al lugar correcto: ventana de apps si está abierta, y si no, siempre a Favoritos.
    // Reintenta varias veces: en TVs lentas los iconos tardan en aparecer y un solo intento no basta.
    suspend fun restoreFocus() {
        for (attempt in 0 until 14) {
            delay(if (attempt == 0) 150L else 120L)
            if (showSettings || menuApp != null) return
            if (drawerOpen) {
                if (drawerHasFocus) return
                runCatching { drawerFirst.requestFocus() }
            } else if (favNonEmpty) {
                if (favHasFocus) return
                if (attempt == 4) mem.lastFav = null
                runCatching { (mem.lastFav ?: firstFocus).requestFocus() }
            } else {
                if (attempt > 0 && anyFocus) return
                runCatching { settingsReq.requestFocus() }
            }
        }
    }

    fun openDrawer() {
        if (drawerOpen || showSettings) return
        drawerOpen = true
    }

    fun openSettings() {
        showSettings = true
    }

    fun launchApp(app: AppInfo) {
        try { ctx.startActivity(app.launch) }
        catch (e: Exception) { Toast.makeText(ctx, "No se pudo abrir ${app.label}", Toast.LENGTH_SHORT).show() }
        drawerOpen = false
    }

    fun clean() {
        if (cleaning) return
        cleaning = true
        scope.launch {
            val before = withContext(Dispatchers.Default) { freeMemMb(ctx) }
            val checked = withContext(Dispatchers.Default) { cleanMemory(ctx) }
            delay(1200)
            val after = withContext(Dispatchers.Default) { freeMemMb(ctx) }
            cleaning = false
            val gain = after - before
            val msg = if (gain > 20) "Memoria liberada: $gain MB · Libre: $after MB"
            else "Se revisaron $checked apps · Libre: $after MB (ya estaba casi todo liberado)"
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(apps) {
        if (!state.hasFavorites && apps.isNotEmpty()) state.setFavorites(apps.take(8).map { it.pkg })
    }

    // Foco: al abrir o cerrar paneles siempre se le devuelve el foco a algo, así el control nunca se "apaga".
    LaunchedEffect(showSettings, drawerOpen) {
        // Al abrir un panel el foco sale de Favoritos / de la ventana: se reinician los indicadores.
        if (drawerOpen || showSettings) favHasFocus = false
        if (!drawerOpen) drawerHasFocus = false
        if (!showSettings) restoreFocus()
    }
    // Al cerrar el menú de una app (por ejemplo tras ocultarla o quitarla de favoritos) se revisa el foco.
    LaunchedEffect(menuApp) {
        if (menuApp == null && !showSettings && !drawerOpen) restoreFocus()
    }
    LaunchedEffect(homeTick) {
        if (homeTick > 0) {
            showSettings = false; drawerOpen = false; menuApp = null
            delay(250)
            restoreFocus()
        }
    }
    LaunchedEffect(resumeTick) {
        if (resumeTick > 0) {
            delay(300)
            if (!anyFocus && menuApp == null) restoreFocus()
        }
    }
    // Red de seguridad: si por cualquier motivo nada tiene el foco, se lo devolvemos.
    LaunchedEffect(anyFocus, showSettings, drawerOpen, menuApp) {
        if (!anyFocus && menuApp == null) {
            delay(300)
            if (!anyFocus) restoreFocus()
        }
    }

    CompositionLocalProvider(LocalTheme provides theme, LocalFocusMemory provides mem) {
        // Un solo manejador de Atrás siempre activo: cierra Todas las apps al primer toque.
        // (Ajustes tiene el suyo propio y tiene prioridad mientras está abierto.)
        BackHandler { if (drawerOpen && !showSettings) drawerOpen = false }

        val favStyle = tileStyle(state, false)
        val homeActive = !showSettings && !drawerOpen
        val favAlign: Alignment.Horizontal = when (state[S.FAV_ALIGN]) {
            0 -> Alignment.Start
            1 -> Alignment.CenterHorizontally
            else -> Alignment.End
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onPreviewKeyEvent { ev ->
                    // Atrás con Todas las apps abierta: se cierra de inmediato, sin pausas.
                    if (ev.key == Key.Back && drawerOpen && !showSettings && menuApp == null) {
                        if (ev.type == KeyEventType.KeyUp) drawerOpen = false
                        return@onPreviewKeyEvent true
                    }
                    if (ev.type == KeyEventType.KeyDown) {
                        mem.dir = when (ev.key) {
                            Key.DirectionRight -> 1
                            Key.DirectionLeft -> -1
                            else -> 0
                        }
                    }
                    false
                }
                .onFocusChanged { anyFocus = it.hasFocus }
        ) {
            WallpaperLayer(
                state,
                blurMax = if (state[S.DR_BLUR] && anim < 2 && state[S.DR_STYLE] == 0) 22.dp else 0.dp,
                progress = { progress }
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .focusProperties { canFocus = homeActive }
                    .onKeyEvent { ev ->
                        if (favApps.isEmpty() && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown &&
                            ev.nativeKeyEvent.repeatCount == 0) {
                            openDrawer(); true
                        } else false
                    }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total < -80f) openDrawer() },
                            onDragCancel = { },
                            onVerticalDrag = { _, dy -> total += dy }
                        )
                    }
            ) {
                val keepBar = state[S.DR_KEEP_BAR]
                Box(
                    Modifier
                        .graphicsLayer { alpha = if (keepBar) 1f else 1f - progress }
                        .onKeyEvent { ev ->
                            // Abajo desde los botones de arriba: el foco baja directo al último favorito usado.
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && favApps.isNotEmpty()) {
                                scope.launch { focusFavorites() }
                                true
                            } else false
                        }
                ) {
                    TopBar(state, settingsReq, cleaning, onSettings = { openSettings() }, onClean = { clean() })
                }
                val favPos = state[S.FAV_POS]
                if (favPos != 2) Spacer(Modifier.weight(1f))
                Column(
                    Modifier.graphicsLayer { alpha = 1f - progress }
                        .onFocusChanged { favHasFocus = it.hasFocus }
                        .onKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown &&
                            ev.nativeKeyEvent.repeatCount == 0) {
                            openDrawer(); true
                        } else false
                    }
                ) {
                    if (state[S.FAV_TITLE]) {
                        T(
                            "Favoritos", state[S.FAV_TITLE_SIZE], bold = true,
                            modifier = Modifier.padding(start = state[S.FAV_X].dp + 6.dp, bottom = 8.dp)
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = state[S.FAV_X].dp),
                        horizontalArrangement = Arrangement.spacedBy(state[S.GAP].dp, favAlign),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(favApps, key = { _, a -> a.pkg }) { idx, app ->
                            AppItem(
                                app, state, favStyle,
                                requester = if (idx == 0) firstFocus else null,
                                favorite = true,
                                onLaunch = { launchApp(it) }, onMenu = { menuApp = it }
                            )
                        }
                    }
                    if (state[S.HINT]) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .pointerInput(Unit) { detectTapGestures { openDrawer() } },
                            contentAlignment = Alignment.Center
                        ) {
                            BeatTitle(
                                "▼  Todas las apps", state[S.DR_TITLE_SIZE], theme.title,
                                state[S.DR_BEAT] && anim == 0, state[S.DR_BEAT_SPEED], state[S.DR_BEAT_MOVE]
                            )
                        }
                    }
                    Spacer(Modifier.height(state[S.FAV_BOTTOM].dp))
                }
                if (favPos != 0) Spacer(Modifier.weight(1f))
            }

            if (drawerVisible || drawerOpen) {
                AllAppsWindow(
                    drawerApps,
                    if (state[S.DR_STYLE] == 0) favApps else emptyList(),
                    state, tileStyle(state, true), { progress }, drawerFirst,
                    enabled = !showSettings && drawerOpen,
                    onFocusState = { drawerHasFocus = it },
                    onClose = { if (!showSettings) drawerOpen = false },
                    onLaunch = { if (!showSettings) launchApp(it) },
                    onMenu = { if (!showSettings) menuApp = it }
                )
            }

            if (showSettings) {
                SettingsPanel(
                    state,
                    onClean = { clean() },
                    onPreviewDrawer = { drawerOpen = it }
                ) { showSettings = false }
            }
            menuApp?.let { AppMenu(it, state) { menuApp = null } }
        }
    }
}

@Composable
fun AllAppsWindow(
    apps: List<AppInfo>,
    favs: List<AppInfo>,
    state: LauncherState,
    style: TileStyle,
    progress: () -> Float,
    firstReq: FocusRequester,
    enabled: Boolean,
    onFocusState: (Boolean) -> Unit,
    onClose: () -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onMenu: (AppInfo) -> Unit,
) {
    val th = LocalTheme.current
    val apple = state[S.DR_STYLE] == 0
    val cols = state[S.DR_COLS]
    val radius = state[S.DR_RADIUS].dp
    val gapX = state[S.DR_GAP_X].dp
    val gapY = state[S.DR_GAP_Y].dp
    var focusedIdx by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .focusProperties { canFocus = enabled }
            .onFocusChanged { onFocusState(it.hasFocus) }
    ) {
        // Los iconos se ajustan solos para que siempre quepan todas las columnas.
        val winW = maxWidth * (state[S.DR_W] / 100f)
        val padX = if (apple) state[S.DR_PAD_X].dp else 24.dp
        val cell = (winW - padX * 2 - gapX * (cols - 1)) / cols
        val k = (style.scale - 1f) / 2f
        val c = 6.dp + (if (style.glow && style.anim < 2) 14.dp else 0.dp)
        val fit = (cell - c * 2) / (style.aspect + 2f * k)
        val fitSize = if (fit.value < 24f) 24.dp else fit
        val tile = if (fitSize < style.size) style.copy(size = fitSize) else style

        // Zona de fuera de la ventana: tocarla la cierra.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = (state[S.DR_SCRIM] / 100f) * progress()))
                }
                .pointerInput(Unit) { detectTapGestures { onClose() } }
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(state[S.DR_W] / 100f)
                .then(if (apple) Modifier.fillMaxHeight() else Modifier.fillMaxHeight(state[S.DR_H] / 100f))
                .graphicsLayer {
                    val pr = progress()
                    if (apple) {
                        alpha = pr
                        val sc = 0.94f + 0.06f * pr
                        scaleX = sc
                        scaleY = sc
                    } else {
                        translationY = (1f - pr) * size.height
                    }
                }
                .then(
                    if (apple) Modifier
                    else Modifier
                        .clip(RoundedCornerShape(topStart = radius, topEnd = radius))
                        .background(th.drawer)
                        .pointerInput(Unit) { detectTapGestures { } }
                )
                .onKeyEvent { ev ->
                    // Arriba desde la primera fila = salir de la ventana.
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp && focusedIdx < cols) {
                        onClose(); true
                    } else false
                }
        ) {
            if (!apple) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var total = 0f
                            detectVerticalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = { if (total < -60f) onClose() },
                                onDragCancel = { },
                                onVerticalDrag = { _, dy -> total += dy }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .width(56.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(th.muted.copy(alpha = 0.6f))
                    )
                    Spacer(Modifier.height(8.dp))
                    // Dentro de la ventana el título queda quieto; el latido es solo el de la pantalla principal.
                    BeatTitle(
                        "Todas las apps", state[S.DR_TITLE_SIZE], th.title,
                        false, state[S.DR_BEAT_SPEED], state[S.DR_BEAT_MOVE]
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = padX, end = padX,
                    top = if (apple) (56 + state[S.DR_OFF_Y]).coerceAtLeast(0).dp else 12.dp,
                    bottom = 40.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(gapX, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(gapY)
            ) {
                if (apple && favs.isNotEmpty()) {
                    // Tus favoritos, igual que estaban: solo se ven, no se pueden seleccionar.
                    // Para usarlos hay que volver al inicio (Arriba o Atrás).
                    item(key = "favorites-row", span = { GridItemSpan(maxLineSpan) }) {
                        val fit = state[S.DR_GLASS_FIT] == 1
                        val n = minOf(favs.size, cols)
                        val shown = if (fit) n else cols
                        val glassA = state[S.DR_GLASS_A] / 100f
                        val gx = state[S.DR_GLASS_X].dp
                        val gy = state[S.DR_GLASS_Y].dp
                        val gr = state[S.DR_GLASS_R].dp
                        Column(
                            (if (fit) Modifier.width(cell * n + gapX * (n - 1)) else Modifier.fillMaxWidth())
                                .drawBehind {
                                    if (glassA > 0f) {
                                        val px = gx.toPx()
                                        val py = gy.toPx()
                                        val r = CornerRadius(gr.toPx(), gr.toPx())
                                        val tl = Offset(-px, -py)
                                        val sz = Size(size.width + 2 * px, size.height + 2 * py)
                                        drawRoundRect(Color.White.copy(alpha = glassA), tl, sz, r)
                                        drawRoundRect(
                                            Color.White.copy(alpha = (glassA * 2.2f).coerceAtMost(1f)), tl, sz, r,
                                            style = Stroke(width = 1.5.dp.toPx())
                                        )
                                    }
                                },
                            verticalArrangement = Arrangement.spacedBy(gapY)
                        ) {
                            favs.chunked(cols).forEach { chunk ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapX)) {
                                    for (i in 0 until shown) {
                                        val app = chunk.getOrNull(i)
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            if (app != null) {
                                                AppItem(
                                                    app, state, tile,
                                                    interactive = false,
                                                    onLaunch = onLaunch, onMenu = onMenu
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                itemsIndexed(apps, key = { _, a -> a.pkg }) { idx, app ->
                    DrawerCell(app, idx, state, tile, firstReq, { focusedIdx = it }, onLaunch, onMenu)
                }
            }
        }
    }
}

@Composable
private fun DrawerCell(
    app: AppInfo, idx: Int, state: LauncherState, tile: TileStyle, firstReq: FocusRequester,
    onFocusIdx: (Int) -> Unit, onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AppItem(
            app, state, tile,
            requester = if (idx == 0) firstReq else null,
            modifier = Modifier.onFocusChanged { if (it.isFocused) onFocusIdx(idx) },
            onLaunch = onLaunch, onMenu = onMenu
        )
    }
}

/** Título centrado que late (cambia de brillo y sube un poco) pero nunca cambia de tamaño. */
@Composable
fun BeatTitle(text: String, size: Int, color: Color, beat: Boolean, speed: Int, move: Int) {
    if (!beat) {
        // Sin latido no se crea ninguna animación infinita (ahorra CPU en TVs lentas).
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            T(text, size, color = color, bold = true)
        }
        return
    }
    val period = when (speed) { 0 -> 2000; 1 -> 1300; else -> 850 }
    val inf = rememberInfiniteTransition(label = "beat")
    val v by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = period
                0f at 0
                1f at (period * 0.08f).toInt()
                0.2f at (period * 0.18f).toInt()
                0.85f at (period * 0.27f).toInt()
                0f at (period * 0.42f).toInt()
                0f at period
            }
        ),
        label = "v"
    )
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        T(
            text, size, color = color, bold = true,
            modifier = Modifier.graphicsLayer {
                if (beat) {
                    alpha = 0.55f + 0.45f * v
                    translationY = -move.dp.toPx() * v
                }
            }
        )
    }
}

@Composable
fun AppItem(
    app: AppInfo, state: LauncherState, style: TileStyle,
    modifier: Modifier = Modifier,
    requester: FocusRequester? = null,
    favorite: Boolean = false,
    interactive: Boolean = true,
    onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit,
) {
    val ctx = LocalContext.current
    val icon by produceState<ImageBitmap?>(cachedIcon(app.pkg), app.pkg) {
        if (value == null) value = withContext(Dispatchers.Default) { appIcon(ctx, app.pkg) }
    }
    val banner by produceState<ImageBitmap?>(cachedBanner(app.pkg), app.pkg, style.banner, style.aspect) {
        if (value == null && style.banner && style.aspect > 1.2f) {
            value = withContext(Dispatchers.Default) { appBanner(ctx, app) }
        }
    }
    AppTile(
        state.label(app.pkg, app.label), style, icon, banner = banner,
        modifier = modifier, requester = requester, favorite = favorite, interactive = interactive,
        onClick = { onLaunch(app) }, onMenu = { onMenu(app) }
    )
}

/** Desenfoque del fondo (Android 12+). Se calcula al dibujar, sin recomponer la pantalla. */
private fun Modifier.blurLayer(maxBlur: Dp, progress: () -> Float): Modifier =
    if (Build.VERSION.SDK_INT >= 31 && maxBlur.value > 0f) {
        this.graphicsLayer {
            val r = maxBlur.toPx() * progress()
            renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
        }
    } else this

@Composable
fun WallpaperLayer(state: LauncherState, blurMax: Dp = 0.dp, progress: () -> Float = { 0f }) {
    val ctx = LocalContext.current
    val spec = state.wallpaper
    val maxW = when (state[S.WP_RES]) {
        1 -> 1920
        2 -> 3840
        else -> ctx.resources.displayMetrics.widthPixels.coerceIn(1280, 3840)
    }
    val capped = if (state[S.ANIM] == 2) minOf(maxW, 1920) else maxW
    val bmp by produceState<ImageBitmap?>(null, spec, capped) {
        value = if (spec.startsWith("grad:")) null else Wallpapers.load(ctx, spec, capped)
    }
    val img = bmp
    if (img != null && !spec.startsWith("grad:")) {
        Image(img, null, Modifier.fillMaxSize().blurLayer(blurMax, progress), contentScale = ContentScale.Crop)
    } else {
        val idx = (spec.removePrefix("grad:").toIntOrNull() ?: 0).coerceIn(0, Wallpapers.gradients.lastIndex)
        Box(Modifier.fillMaxSize().blurLayer(blurMax, progress).background(Brush.verticalGradient(Wallpapers.gradients[idx].second)))
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = state[S.DIM] / 100f)))
}

@Composable
fun TopBar(
    state: LauncherState,
    settingsReq: FocusRequester,
    cleaning: Boolean,
    onSettings: () -> Unit,
    onClean: () -> Unit,
) {
    val th = LocalTheme.current
    val ctx = LocalContext.current
    val conn by produceState(readConn(ctx)) { while (true) { value = readConn(ctx); delay(4000) } }
    val secs = state[S.SECONDS]
    val now by produceState(Date(), secs) {
        val wait = if (secs) 1000L else 2000L
        while (true) { value = Date(); delay(wait) }
    }
    val timeFmt = when {
        state[S.CLOCK24] && secs -> "HH:mm:ss"
        state[S.CLOCK24] -> "HH:mm"
        secs -> "h:mm:ss a"
        else -> "h:mm a"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = state[S.BAR_X].dp, vertical = state[S.BAR_Y].dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state[S.WIFI]) Pill("Wi-Fi", conn.wifi, state[S.PILL_SIZE])
            if (state[S.ETH]) Pill("Ethernet", conn.eth, state[S.PILL_SIZE])
            if (state[S.BT]) Pill("Bluetooth", conn.bt, state[S.PILL_SIZE])
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state[S.SHOW_CLEAN]) {
                ToolButton(if (cleaning) "Limpiando…" else "Limpiar memoria", state[S.BTN_SIZE], onClick = onClean)
            }
            ToolButton("⚙  Ajustes", state[S.BTN_SIZE], requester = settingsReq, onClick = onSettings)
            Column(horizontalAlignment = Alignment.End) {
                T(SimpleDateFormat(timeFmt, Locale.getDefault()).format(now), state[S.CLOCK_SIZE], bold = true)
                if (state[S.DATE]) {
                    T(
                        SimpleDateFormat("EEEE d 'de' MMMM", Locale.getDefault()).format(now),
                        state[S.DATE_SIZE], color = th.muted
                    )
                }
            }
        }
    }
}

@Composable
fun AppMenu(app: AppInfo, state: LauncherState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val th = LocalTheme.current
    val accent = th.accent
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
            Modifier.width(440.dp).clip(shape).background(th.panel).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            T(state.label(app.pkg, app.label), 22, bold = true, modifier = Modifier.padding(bottom = 10.dp))
            if (renaming) {
                var text by remember { mutableStateOf(state.label(app.pkg, app.label)) }
                val fr = remember { FocusRequester() }
                LaunchedEffect(Unit) { delay(100); runCatching { fr.requestFocus() } }
                BasicTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    textStyle = TextStyle(color = th.text, fontSize = 20.sp),
                    cursorBrush = SolidColor(th.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        state.rename(app.pkg, if (text == app.label) "" else text); onClose()
                    }),
                    modifier = Modifier.fillMaxWidth().focusRequester(fr)
                        .border(2.dp, accent, RoundedCornerShape(12.dp)).padding(14.dp)
                )
                T("Confirma con el teclado. Vacío = nombre original.", 13, color = th.muted, modifier = Modifier.padding(top = 8.dp))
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
