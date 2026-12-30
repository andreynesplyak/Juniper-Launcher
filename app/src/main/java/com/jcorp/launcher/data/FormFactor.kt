package com.jcorp.launcher.data

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

/**
 * Detects the host device form factor for [LauncherMode.AUTO] and exposes
 * platform capability helpers (e.g. AAOS display compatibility mode).
 */
object FormFactor {

    private const val FEATURE_XR_API_SPATIAL = "android.software.xr.api.spatial"
    private const val FEATURE_XR_IMMERSIVE = "android.software.xr.immersive"
    private const val FEATURE_XR_HEADSET = "android.hardware.xr.headset"
    private const val FEATURE_PC = "android.hardware.type.pc"
    private const val FEATURE_CAR_DISPLAY_COMPAT = "android.software.car.display_compatibility"

    fun resolveEffectiveMode(
        context: Context,
        config: Configuration,
        selectedMode: LauncherMode
    ): LauncherMode {
        if (selectedMode != LauncherMode.AUTO) return selectedMode
        return detectDeviceMode(context, config)
    }

    fun detectDeviceMode(context: Context, config: Configuration): LauncherMode {
        val pm = context.packageManager
        val uiModeType = config.uiMode and Configuration.UI_MODE_TYPE_MASK

        // 1. Android XR
        if (
            pm.hasSystemFeature(FEATURE_XR_API_SPATIAL) ||
            pm.hasSystemFeature(FEATURE_XR_IMMERSIVE) ||
            pm.hasSystemFeature(FEATURE_XR_HEADSET)
        ) {
            return LauncherMode.XR
        }

        // 2. Android TV
        @Suppress("DEPRECATION")
        if (
            uiModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
        ) {
            return LauncherMode.TV
        }

        // 3. Wear OS
        if (
            uiModeType == Configuration.UI_MODE_TYPE_WATCH ||
            pm.hasSystemFeature(PackageManager.FEATURE_WATCH)
        ) {
            return LauncherMode.WEAR
        }

        // 4. Android Auto / Automotive OS
        if (
            uiModeType == Configuration.UI_MODE_TYPE_CAR ||
            pm.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
        ) {
            return LauncherMode.CAR
        }

        // 5. Desktop / PC / Large Landscape Tablet
        val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (
            uiModeType == Configuration.UI_MODE_TYPE_DESK ||
            pm.hasSystemFeature(FEATURE_PC) ||
            config.screenWidthDp >= 720 ||
            (isLandscape && config.screenWidthDp >= 600)
        ) {
            return LauncherMode.DESKTOP
        }

        return LauncherMode.PHONE
    }

    /**
     * Per AAOS guidelines, when `android.software.car.display_compatibility` is declared
     * in AndroidManifest.xml and supported by the vehicle, the system provides a back affordance.
     */
    fun hasCarDisplayCompatibility(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(FEATURE_CAR_DISPLAY_COMPAT)
    }

    fun isRoundScreen(config: Configuration): Boolean {
        return config.isScreenRound
    }
}
