package com.tvlauncher.app

import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

data class AppInfo(val pkg: String, val label: String, val launch: Intent)

fun loadApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val result = LinkedHashMap<String, AppInfo>()
    for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(cat)
        for (ri in pm.queryIntentActivities(query, 0)) {
            val pkg = ri.activityInfo.packageName
            if (pkg == ctx.packageName || result.containsKey(pkg)) continue
            val launch = Intent(Intent.ACTION_MAIN).addCategory(cat)
                .setClassName(pkg, ri.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            result[pkg] = AppInfo(pkg, ri.loadLabel(pm).toString(), launch)
        }
    }
    return result.values.sortedBy { it.label.lowercase() }
}

private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

fun cachedIcon(pkg: String): ImageBitmap? = iconCache[pkg]

fun appIcon(ctx: Context, pkg: String): ImageBitmap? {
    iconCache[pkg]?.let { return it }
    return runCatching {
        ctx.packageManager.getApplicationIcon(pkg).toBitmap(160, 160).asImageBitmap()
    }.getOrNull()?.also { iconCache[pkg] = it }
}

private val bannerCache = ConcurrentHashMap<String, ImageBitmap>()
private val noBanner: MutableSet<String> = ConcurrentHashMap.newKeySet()

fun cachedBanner(pkg: String): ImageBitmap? = bannerCache[pkg]

/** Imagen panorámica (banner) que las apps de Android TV declaran en su manifiesto. */
fun appBanner(ctx: Context, app: AppInfo): ImageBitmap? {
    bannerCache[app.pkg]?.let { return it }
    if (app.pkg in noBanner) return null
    val bmp = runCatching {
        val pm = ctx.packageManager
        val d = app.launch.component?.let { pm.getActivityInfo(it, 0).loadBanner(pm) }
            ?: pm.getApplicationInfo(app.pkg, 0).loadBanner(pm)
        d?.toBitmap(320, 180)?.asImageBitmap()
    }.getOrNull()
    if (bmp != null) bannerCache[app.pkg] = bmp else noBanner.add(app.pkg)
    return bmp
}

data class Conn(val wifi: Boolean, val eth: Boolean, val bt: Boolean)

fun readConn(ctx: Context): Conn {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
    val bt = try {
        @Suppress("DEPRECATION")
        BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
    } catch (e: Exception) { false }
    return Conn(
        wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
        eth = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
        bt = bt
    )
}

/** Memoria disponible en MB. */
fun freeMemMb(ctx: Context): Long {
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    return mi.availMem / (1024L * 1024L)
}

/**
 * Cierra los procesos en segundo plano de las demás apps (no toca la app que está en pantalla).
 * Android no permite cerrar a la fuerza una app que se está usando; solo las que están en segundo plano.
 * Devuelve cuántas apps se revisaron.
 */
fun cleanMemory(ctx: Context): Int {
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val pm = ctx.packageManager
    val pkgs = mutableSetOf<String>()
    runCatching {
        pm.getInstalledApplications(0).forEach { ai ->
            val persistent = (ai.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
            if (!persistent) pkgs += ai.packageName
        }
    }
    loadApps(ctx).forEach { pkgs += it.pkg }
    pkgs.remove(ctx.packageName)
    // Dos pasadas: algunas apps se reinician al instante y hay que cerrarlas otra vez.
    repeat(2) { round ->
        pkgs.forEach { p -> runCatching { am.killBackgroundProcesses(p) } }
        if (round == 0) Thread.sleep(400)
    }
    System.gc()
    return pkgs.size
}
