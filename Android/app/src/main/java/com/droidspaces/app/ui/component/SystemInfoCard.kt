package com.droidspaces.app.ui.component

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.droidspaces.app.R
import com.droidspaces.app.util.PreferencesManager
import com.droidspaces.app.util.SystemInfoManager

/** This device's facts. SELinux can change while the app runs, so it is read again with every [refreshTrigger]. */
@Composable
fun SystemInfoCard(refreshTrigger: Int) {
    val context = LocalContext.current
    // Start with the last known value so a fresh launch never shows a loading
    // row; the background read corrects it silently if it changed.
    val selinuxStatus by SystemInfoManager.selinuxStatus.collectAsState()
    LaunchedEffect(refreshTrigger) { SystemInfoManager.refreshSELinuxStatus() }

    GroupHeader(context.getString(R.string.this_device))
    SettingsGroup {
        FactRow(null, context.getString(R.string.kernel), SystemInfoManager.kernelVersion, mono = true)
        FactRow(null, context.getString(R.string.selinux),
            selinuxStatus ?: PreferencesManager.getInstance(context).cachedSelinuxStatus ?: context.getString(R.string.loading), mono = false)
        FactRow(null, context.getString(R.string.android_version), SystemInfoManager.androidVersion, mono = false)
        FactRow(null, context.getString(R.string.architecture), SystemInfoManager.architecture, mono = true)
        FactRow(null, context.getString(R.string.supported_abis), Build.SUPPORTED_ABIS.joinToString(", "), mono = true)
    }
}
