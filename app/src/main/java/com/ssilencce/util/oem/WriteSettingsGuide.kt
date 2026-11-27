package com.ssilencce.util.oem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Entry points for the WRITE_SETTINGS special access. Android requires it before an app can change
 * the default ringtone, notification or alarm sound; normal apps cannot request it as a runtime
 * permission, so the system editor is opened instead.
 */
object WriteSettingsGuide {
    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun writeSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )

    fun openWriteSettingsSettings(context: Context): Boolean =
        startSafely(context, writeSettingsIntent(context)) ||
            PowerManagementGuide.openAppDetails(context)

    fun openSoundSettings(context: Context): Boolean =
        startSafely(context, Intent(Settings.ACTION_SOUND_SETTINGS)) ||
            PowerManagementGuide.openAppDetails(context)

    private fun startSafely(
        context: Context,
        intent: Intent,
    ): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
