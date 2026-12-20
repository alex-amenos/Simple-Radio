package com.alxnophis.simpleradio.root.ui.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alxnophis.simpleradio.core.ui.composable.CoreDecisionDialog
import com.alxnophis.simpleradio.core.ui.composable.CoreDecisionDialogContent
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.root.R

@Composable
internal fun CrashReportDialog(
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    CoreDecisionDialog(
        title = R.string.root_crash_dialog_title,
        message = R.string.root_crash_dialog_message,
        confirmText = R.string.root_crash_dialog_send,
        dismissText = R.string.root_crash_dialog_dismiss,
        onConfirm = onSend,
        onDismiss = onDismiss,
    )
}

// The dialog window is not drawn in previews, so this shows the same texts through the dialog body.
@PreviewLightDark
@Composable
private fun CrashReportDialogPreview() {
    AppTheme {
        CoreDecisionDialogContent(
            title = R.string.root_crash_dialog_title,
            message = R.string.root_crash_dialog_message,
            confirmText = R.string.root_crash_dialog_send,
            dismissText = R.string.root_crash_dialog_dismiss,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
