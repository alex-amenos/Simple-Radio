package com.alxnophis.simpleradio.root.ui.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alxnophis.simpleradio.core.crash.CrashReport
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.root.R

/**
 * Offers the report of the last crash. It shows exactly what would be sent, and nothing leaves the device
 * until the user picks one of the actions.
 */
@Composable
internal fun CrashReportDialog(
    report: CrashReport,
    canSendByEmail: Boolean,
    onSendByEmail: () -> Unit,
    onOpenGithubIssue: () -> Unit,
    onCopy: () -> Unit,
    onDiscard: () -> Unit,
    onPostpone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onPostpone,
        title = { Text(text = stringResource(R.string.root_crash_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.root_crash_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.root_crash_preview_label),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = report.text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState()),
                )
            }
        },
        confirmButton = {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (canSendByEmail) {
                    TextButton(onClick = onSendByEmail) { Text(text = stringResource(R.string.root_crash_action_email)) }
                }
                TextButton(onClick = onOpenGithubIssue) { Text(text = stringResource(R.string.root_crash_action_github)) }
                TextButton(onClick = onCopy) { Text(text = stringResource(R.string.root_crash_action_copy)) }
                TextButton(onClick = onDiscard) { Text(text = stringResource(R.string.root_crash_action_discard)) }
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun CrashReportDialogPreview() {
    AppTheme {
        CrashReportDialog(
            report =
                CrashReport(
                    id = "crash_1.txt",
                    timestampMillis = 1L,
                    text =
                        "Simple Radio crash report\nApp: com.alxnophis.simpleradio 1.0.0-beta04 (1000) release\n\n" +
                            "Stack trace:\njava.lang.IllegalStateException: Boom\n\tat a.b.c(SourceFile:1)",
                ),
            canSendByEmail = true,
            onSendByEmail = {},
            onOpenGithubIssue = {},
            onCopy = {},
            onDiscard = {},
            onPostpone = {},
        )
    }
}
