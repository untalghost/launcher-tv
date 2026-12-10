package com.tvlauncher.app

import android.bluetooth.BluetoothAdapter
import android.content.Context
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
