package com.droidspaces.app.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.ui.platform.LocalConfiguration
import com.droidspaces.app.R
import com.droidspaces.app.util.AnsiColorParser
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The log viewer, a sheet the user drags down to close. Closing it only hides the log:
 * [isProcessing] says the command still runs, which keeps the shimmer going and the
 * log from being cleared, so whoever starts that command must keep it alive without
 * this sheet and offer a way back to it.
 */
@Composable
fun TerminalDialog(
    title: String,
    logs: List<Pair<Int, String>>,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
    isProcessing: Boolean = false
) {
    val context = LocalContext.current
    val consoleHeight = LocalConfiguration.current.screenHeightDp.dp * 0.5f

    DsBottomSheet(onDismiss = onDismiss, title = title, scrollableContent = false) {
        // Action buttons row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onClear != null) {
                TerminalDialogButton(
                    icon = Icons.Default.Delete,
                    label = context.getString(R.string.clear_logs),
                    enabled = logs.isNotEmpty() && !isProcessing,
                    fill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    border = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                    content = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    onClick = onClear
                )
            }

            TerminalDialogButton(
                icon = Icons.Default.ContentCopy,
                label = context.getString(R.string.copy_logs),
                enabled = logs.isNotEmpty(),
                fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                content = MaterialTheme.colorScheme.primary
            ) {
                val logText = logs.joinToString("\n") { AnsiColorParser.stripAnsi(it.second) }
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.terminal_logs), logText))
                Toast.makeText(context, R.string.logs_copied, Toast.LENGTH_SHORT).show()
            }
        }

        // Terminal Console. The weight lets it give up height on a short screen, where
        // half of it plus the rows above would not fit.
        TerminalConsole(
            logs = logs,
            isProcessing = isProcessing,
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .height(consoleHeight)
                .nestedScroll(remember { LogScrollStaysInLog() })
        )
    }
}

/**
 * Keeps a drag or fling that scrolled the log from moving the sheet. Without it, flinging
 * back to the first line hands what is left of the fling to the sheet, which closes. A
 * drag that starts with nothing to scroll, a short log or its top, still pulls the sheet.
 */
private class LogScrollStaysInLog : NestedScrollConnection {
    private var scrolledLog = false

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y != 0f) scrolledLog = true
        return if (scrolledLog) available else Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val keep = scrolledLog
        scrolledLog = false
        return if (keep) available else Velocity.Zero
    }
}

/**
 * One of the two 38dp buttons over the console. Enabled, it wears the colours the
 * caller gives it; disabled, both buttons share the same faint grey.
 */
@Composable
private fun RowScope.TerminalDialogButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    fill: Color,
    border: Color,
    content: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (enabled) content else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Surface(
        modifier = Modifier
            .height(38.dp)
            .weight(1f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick, indication = ripple(bounded = true), interactionSource = remember { MutableInteractionSource() }),
        shape = shape,
        color = if (enabled) fill else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f),
        border = BorderStroke(1.dp, if (enabled) border else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor)
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = contentColor)
        }
    }
}
