package com.droidspaces.app.ui.component

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.droidspaces.app.R
import com.droidspaces.app.ui.theme.JetBrainsMono
import com.droidspaces.app.util.ArchiveFormat

/**
 * Asked before every export: which archive format to write, and, for a container that has
 * environment variables, whether to include them. Those often hold passwords and tokens and exports
 * get shared, so the archive leaves them out unless the user turns this on.
 */
@Composable
fun ExportContainerDialog(
    containerName: String,
    isRunning: Boolean,
    envCount: Int,
    onConfirm: (format: ArchiveFormat, includeEnv: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    // gz stays the default: it is what exports have always been, and any tool opens it
    var format by remember { mutableStateOf(ArchiveFormat.GZIP) }
    var includeEnv by remember { mutableStateOf(false) }

    DsDialog(
        onDismiss = onDismiss,
        footer = {
            DialogFooterRow(
                dismissLabel = stringResource(R.string.cancel),
                confirmLabel = stringResource(R.string.export_action),
                onDismiss = onDismiss,
                onConfirm = { onConfirm(format, includeEnv) }
            )
        }
    ) {
        Text(
            text = stringResource(R.string.export_container_title, containerName),
            style = MaterialTheme.typography.titleLarge
        )
        RowGroup(Modifier.selectableGroup()) {
            ArchiveFormat.exportable.forEach { option ->
                // The label is the file suffix itself, machine text, so it is set in the mono face
                RadioRow(
                    title = option.suffix,
                    description = stringResource(
                        if (option == ArchiveFormat.ZSTD) R.string.export_format_zstd_desc else R.string.export_format_gzip_desc
                    ),
                    selected = option == format,
                    fontFamily = JetBrainsMono,
                    onClick = { format = option }
                )
            }
        }
        // Only the format that has a catch explains it
        if (format == ArchiveFormat.ZSTD) {
            Text(
                text = stringResource(R.string.export_format_zstd_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (envCount > 0) {
            Text(
                text = pluralStringResource(R.plurals.export_env_body, envCount, envCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RowGroup {
                SwitchItem(
                    title = stringResource(R.string.export_env_include),
                    summary = stringResource(R.string.export_env_include_desc),
                    checked = includeEnv,
                    onCheckedChange = { includeEnv = it }
                )
            }
        }
        NoLeavingLine(containerName, isRunning)
    }
}

/** What a long operation costs, said in the dialog before it: nobody leaves it, and it stops the container. */
@Composable
fun NoLeavingLine(containerName: String, isRunning: Boolean) {
    Text(
        if (isRunning) stringResource(R.string.operation_stops_container, containerName) else stringResource(R.string.operation_no_leaving),
        style = MaterialTheme.typography.bodyMedium
    )
}
