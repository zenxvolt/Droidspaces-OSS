package com.droidspaces.app.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.droidspaces.app.R
import com.droidspaces.app.service.TerminalSessionService
import com.droidspaces.app.ui.util.AnimatedListEntry
import com.droidspaces.app.ui.util.rememberAnimatedEntries
import com.droidspaces.app.util.ContainerOSInfoManager
import com.droidspaces.app.util.IconUtils

/**
 * A running container on the Panel: its address, what it uses, and the ways into it. [live] is its
 * latest reading, and null with [waiting] until the first one of this run is in.
 */
@Composable
fun RunningContainerCard(
    name: String,
    live: ContainerOSInfoManager.OSInfo?,
    waiting: Boolean,
    onOpen: (String) -> Unit,
    onTerminal: (String) -> Unit,
    onAnland: (name: String, socket: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val old = live?.isOld == true
    // Only what a new run does not change, for the icon
    val known = remember(name) { ContainerOSInfoManager.getCachedOSInfo(name, context) }
    val sessions by remember(name) {
        derivedStateOf { TerminalSessionService.globalSessionList.values.count { it.containerName == name } }
    }

    val distro = live?.prettyName ?: known?.prettyName ?: known?.name ?: name
    // One row, so the card has no hairlines
    SettingsGroup(modifier) { Column(Modifier.groupRow()) {
        GroupRow(
            title = name,
            modifier = Modifier.clickable(role = Role.Button) { onOpen(name) },
            titleStyle = MaterialTheme.typography.titleMedium,
            leading = { DistroIcon(IconUtils.getDistroIcon(distro), DistroIconState.Running, brand = IconUtils.getDistroColor(distro)) },
            // One reading fills the whole card, so its loading indicator stands here and nowhere else
            supporting = live?.runningFor(context) ?: stringResource(if (waiting) R.string.checking else R.string.running),
            supportingColor = if (waiting) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            live = !waiting,
            old = old
        ) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = rowInset()),
            contentAlignment = Alignment.CenterStart
        ) {
            FactLine(
                stringResource(R.string.ip_address),
                live?.ipAddress ?: stringResource(if (waiting || live?.isSettling == true) R.string.checking else R.string.unknown),
                mono = live?.ipAddress != null,
                live = !waiting && (live?.ipAddress != null || live?.isSettling != true),
                // All but the address has been read
                sign = !waiting,
                old = old
            )
        }
        Usage(live, waiting)
        // Only once the broker's socket is there, so a tap always has somewhere to go
        rememberAnimatedEntries(listOfNotNull(live?.anlandSocket)) { it }.forEach { entry ->
            AnimatedListEntry(entry) {
                DsTonalButton(
                    stringResource(R.string.anland_desktop),
                    onClick = { onAnland(name, entry.item) },
                    modifier = Modifier.fillMaxWidth().padding(start = rowInset(), end = rowInset(), bottom = 8.dp),
                    icon = Icons.Outlined.DesktopWindows,
                    neutral = true
                )
            }
        }
        DsTonalButton(
            if (sessions > 0) "${stringResource(R.string.terminal)} · ${pluralStringResource(R.plurals.notification_sessions_running, sessions, sessions)}"
            else stringResource(R.string.terminal),
            onClick = { onTerminal(name) },
            modifier = Modifier.fillMaxWidth().padding(start = rowInset(), end = rowInset(), bottom = 14.dp),
            icon = Icons.Outlined.Terminal,
            neutral = true
        )
    } }
}

@Composable
private fun Usage(live: ContainerOSInfoManager.OSInfo?, waiting: Boolean) {
    val context = LocalContext.current
    val old = live?.isOld == true
    val unread = stringResource(if (waiting) R.string.checking else R.string.unknown)
    val cpuText = live?.cpuLabel() ?: unread
    val memoryText = live?.ramLabel(context) ?: unread
    val cpuPart = ((live?.cpuUsage ?: 0.0) / 100).toFloat()
    val memoryPart = ((live?.ramPercent ?: 0.0) / 100).toFloat()

    Column(Modifier.fillMaxWidth().padding(rowInset(), 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isCompactWidth()) {
            UsageMeter(stringResource(R.string.cpu_label), cpuText, cpuPart, live = !waiting, old = old)
            UsageMeter(stringResource(R.string.property_memory), memoryText, memoryPart, live = !waiting, old = old, color = MaterialTheme.colorScheme.tertiary)
        } else {
            // From the bottom, so the bars stay on one line when a value takes two
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
                UsageMeter(stringResource(R.string.cpu_label), cpuText, cpuPart, Modifier.weight(1f), stacked = true, live = !waiting, old = old)
                UsageMeter(stringResource(R.string.property_memory), memoryText, memoryPart, Modifier.weight(1f), stacked = true, live = !waiting, old = old, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}
