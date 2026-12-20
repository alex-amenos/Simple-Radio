package com.alxnophis.simpleradio.core.ui.composable

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.theme.AppTheme

/** A two-button alert dialog (confirm / dismiss). Tapping outside the dialog counts as dismiss. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoreDecisionDialog(
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes confirmText: Int,
    @StringRes dismissText: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        CoreDecisionDialogContent(
            title = title,
            message = message,
            confirmText = confirmText,
            dismissText = dismissText,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

/**
 * The dialog body, kept apart from the dialog window: Android Studio does not draw dialog windows in the preview pane,
 * but it does draw this, so callers use it in their own previews. It follows the Material 3 alert dialog layout.
 */
@Composable
fun CoreDecisionDialogContent(
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes confirmText: Int,
    @StringRes dismissText: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.headlineSmall,
                color = AlertDialogDefaults.titleContentColor,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                color = AlertDialogDefaults.textContentColor,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onDismiss) { Text(text = stringResource(dismissText)) }
                TextButton(onClick = onConfirm) { Text(text = stringResource(confirmText)) }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CoreDecisionDialogContentPreview() {
    AppTheme {
        CoreDecisionDialogContent(
            title = android.R.string.dialog_alert_title,
            message = android.R.string.untitled,
            confirmText = android.R.string.ok,
            dismissText = android.R.string.cancel,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
