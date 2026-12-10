package com.tvlauncher.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

object Wallpapers {
    val gradients: List<Pair<String, List<Color>>> = listOf(
        "Noche" to listOf(Color(0xFF0B0E17), Color(0xFF1B2A4A)),
        "Aurora" to listOf(Color(0xFF0F2027), Color(0xFF2C7A7B)),
        "Atardecer" to listOf(Color(0xFF2B1B3D), Color(0xFFB4533C)),
        "Bosque" to listOf(Color(0xFF0D1F17), Color(0xFF2F5D3A)),
        "Violeta" to listOf(Color(0xFF1A1033), Color(0xFF5A3E9B)),
        "Grafito" to listOf(Color(0xFF101114), Color(0xFF3A3D45)),
        "Océano" to listOf(Color(0xFF021B2E), Color(0xFF0A6C9B)),
        "Cereza" to listOf(Color(0xFF2A0A14), Color(0xFFB02A4B)),
        "Dorado" to listOf(Color(0xFF241A05), Color(0xFFC79A2B)),
        "Hielo" to listOf(Color(0xFF14212E), Color(0xFF8FB8D6)),
        "Esmeralda" to listOf(Color(0xFF04201A), Color(0xFF1FA67A)),
        "Fuego" to listOf(Color(0xFF1C0A05), Color(0xFFE2571E)),
        "Medianoche" to listOf(Color(0xFF000000), Color(0xFF0E1B3D)),
        "Negro" to listOf(Color(0xFF000000), Color(0xFF000000)),
    )

    /** Carpeta propia de la app: se puede llenar con adb o con un explorador de archivos. */
    fun folder(ctx: Context): File =
        (ctx.getExternalFilesDir("wallpapers") ?: File(ctx.filesDir, "wallpapers")).also { it.mkdirs() }

    fun listFiles(ctx: Context): List<File> =
        folder(ctx).listFiles { f -> f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") }
            ?.sortedBy { it.name.lowercase() }.orEmpty()

    fun displayName(spec: String): String = when {
        spec.startsWith("grad:") -> gradients[(spec.removePrefix("grad:").toIntOrNull() ?: 0).coerceIn(0, gradients.lastIndex)].first
        spec.startsWith("file:") -> File(spec.removePrefix("file:")).name
        spec.startsWith("uri:") -> "Imagen elegida"
        else -> ""
    }

    /**
     * Decodifica reduciendo por potencias de 2 mientras el ancho siga siendo >= maxW.
     * Así una foto de 8K o 4K nunca ocupa más memoria de la necesaria.
     */
    suspend fun load(ctx: Context, spec: String, maxW: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            fun open(): InputStream? = when {
                spec.startsWith("file:") -> File(spec.removePrefix("file:")).inputStream()
                spec.startsWith("uri:") -> ctx.contentResolver.openInputStream(Uri.parse(spec.removePrefix("uri:")))
                else -> null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0) return@withContext null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxW) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            open()?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
        } catch (e: Throwable) {
            null
        }
    }
}
