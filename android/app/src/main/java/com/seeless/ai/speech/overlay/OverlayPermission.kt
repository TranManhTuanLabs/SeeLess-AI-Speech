package com.seeless.ai.speech.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

object OverlayPermission {
    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
    }

    fun settingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isXiaomi()) {
                // HyperOS ignores the package: URI on the overlay
                // intent and shows the app list (verified Xiaomi 17
                // Pro) — open the app-info page instead, where the
                // overlay toggle is one tap away.
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                )
            } else {
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
            }
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }
    }

    // Xiaomi (incl. Redmi/POCO) reports MANUFACTURER "Xiaomi".
    private fun isXiaomi(): Boolean =
        Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)
}
