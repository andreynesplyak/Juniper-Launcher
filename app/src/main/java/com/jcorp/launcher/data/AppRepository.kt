package com.jcorp.launcher.data

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.jcorp.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

class AppRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val bannerCache = ConcurrentHashMap<String, ImageBitmap>()
    private val accentCache = ConcurrentHashMap<String, Long>()
    private val pm: PackageManager = context.packageManager

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val standardIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }

        val resolveInfos = buildList {
            addAll(queryActivities(standardIntent))
            addAll(queryActivities(leanbackIntent))
        }

        val ownPackage = context.packageName
        val seen = HashSet<String>()
        val loaded = mutableListOf<AppInfo>()

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage || !seen.add(pkg)) continue

            val label = try {
                info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            } catch (_: Exception) {
                pkg
            }

            val iconBitmap = iconCache[pkg] ?: try {
                val drawable = info.loadIcon(pm)
                val bmp = drawableToBitmap(drawable, 128)
                val img = bmp.asImageBitmap()
                iconCache[pkg] = img
                accentCache[pkg] = extractAccentColor(bmp, pkg)
                img
            } catch (_: Exception) {
                null
            }

            val bannerBitmap = bannerCache[pkg] ?: try {
                val bannerDrawable = info.activityInfo?.loadBanner(pm)
                    ?: pm.getApplicationBanner(pkg)
                if (bannerDrawable != null) {
                    val bmp = drawableToBannerBitmap(bannerDrawable, 320, 180)
                    val img = bmp.asImageBitmap()
                    bannerCache[pkg] = img
                    img
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }

            val accent = accentCache[pkg] ?: fallbackColorForPackage(pkg)

            loaded.add(
                AppInfo(
                    packageName = pkg,
                    label = label,
                    icon = iconBitmap,
                    banner = bannerBitmap,
                    accentColor = accent,
                    isBuiltIn = false
                )
            )
        }

        loaded.sortBy { it.label.lowercase() }
        loaded
    }

    private fun queryActivities(intent: Intent) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun clearCacheForPackage(packageName: String) {
        iconCache.remove(packageName)
        bannerCache.remove(packageName)
        accentCache.remove(packageName)
    }

    fun launchApp(
        packageName: String,
        useFreeform: Boolean,
        windowIndex: Int = 0
    ): Boolean {
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            if (useFreeform && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val options = ActivityOptions.makeBasic()
                val metrics = context.resources.displayMetrics
                val screenW = metrics.widthPixels
                val screenH = metrics.heightPixels
                val winW = (screenW * 0.56f).toInt().coerceAtLeast(480)
                val winH = (screenH * 0.68f).toInt().coerceAtLeast(400)
                val offset = (windowIndex % 5) * 44
                val left = ((screenW - winW) / 2 + offset).coerceIn(24, max(24, screenW - winW - 24))
                val top = ((screenH - winH) / 2 - 20 + offset).coerceIn(24, max(24, screenH - winH - 72))
                options.launchBounds = Rect(left, top, left + winW, top + winH)

                try {
                    val method = options.javaClass.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType
                    )
                    // WindowConfiguration.WINDOWING_MODE_FREEFORM = 5
                    method.invoke(options, 5)
                } catch (_: Exception) {
                    // Device/API may disallow direct reflection; launchBounds still passed.
                }
                context.startActivity(launchIntent, options.toBundle())
            } else {
                context.startActivity(launchIntent)
            }
            true
        } catch (_: Exception) {
            try {
                context.startActivity(launchIntent)
                true
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.toast_launch_failed), Toast.LENGTH_SHORT).show()
                false
            }
        }
    }

    fun openAppInfo(packageName: String) {
        if (packageName.startsWith("jcorp://")) return
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_app_info_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    fun requestUninstall(packageName: String) {
        if (packageName.startsWith("jcorp://")) return
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_uninstall_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    fun openSystemSettings() {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_settings_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    fun openDefaultLauncherChooser() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Intent(Settings.ACTION_HOME_SETTINGS)
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openSystemSettings()
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == sizePx && src.height == sizePx) return src
            return Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun drawableToBannerBitmap(drawable: Drawable, widthPx: Int, heightPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == widthPx && src.height == heightPx) return src
            return Bitmap.createScaledBitmap(src, widthPx, heightPx, true)
        }
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun extractAccentColor(bitmap: Bitmap, pkg: String): Long {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val step = (bitmap.width / 12).coerceAtLeast(1)

        for (x in 0 until bitmap.width step step) {
            for (y in 0 until bitmap.height step step) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha < 180) continue
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                // Skip near-white and near-black pixels to find vibrant dominant tone
                if (maxC - minC < 24 || maxC < 40) continue
                rSum += r
                gSum += g
                bSum += b
                count++
            }
        }

        if (count < 4) return fallbackColorForPackage(pkg)
        val r = ((rSum / count).toInt() * 0.78f).toInt().coerceIn(20, 210)
        val g = ((gSum / count).toInt() * 0.78f).toInt().coerceIn(20, 210)
        val b = ((bSum / count).toInt() * 0.78f).toInt().coerceIn(20, 210)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    private fun fallbackColorForPackage(pkg: String): Long {
        val index = (pkg.hashCode() and 0x7FFFFFFF) % METRO_TILE_PALETTE.size
        return METRO_TILE_PALETTE[index]
    }
}
