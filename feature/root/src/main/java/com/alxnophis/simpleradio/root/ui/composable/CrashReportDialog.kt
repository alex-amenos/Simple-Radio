package com.alxnophis.simpleradio.root.ui.composable

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alxnophis.simpleradio.root.R

@Composable
internal fun CrashReportDialog(
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.root_crash_dialog_title)) },
        text = { Text(text = stringResource(R.string.root_crash_dialog_message)) },
        confirmButton = {
            TextButton(onClick = onSend) { Text(text = stringResource(R.string.root_crash_dialog_send)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.root_crash_dialog_dismiss)) }
        },
    )
}
