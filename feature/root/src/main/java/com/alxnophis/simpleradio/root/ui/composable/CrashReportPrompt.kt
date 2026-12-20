package com.alxnophis.simpleradio.root.ui.composable

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alxnophis.simpleradio.core.crash.CrashReportSendOutcome
import com.alxnophis.simpleradio.core.crash.CrashReportSender
import com.alxnophis.simpleradio.root.R
import com.alxnophis.simpleradio.root.ui.viewmodel.CrashReportViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** Shows [CrashReportDialog] when the previous run left a crash report, and carries out what the user chooses. */
@Composable
internal fun CrashReportPrompt(
    viewModel: CrashReportViewModel = koinViewModel(),
    sender: CrashReportSender = koinInject(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val current = report ?: return
    CrashReportDialog(
        report = current,
        canSendByEmail = sender.canSendByEmail,
        onSendByEmail = { context.handle(sender.sendByEmail(current), viewModel) },
        onOpenGithubIssue = { context.handle(sender.openGithubIssue(current), viewModel) },
        onCopy = {
            sender.copy(current)
            context.toast(R.string.root_crash_copied)
        },
        onDiscard = viewModel::remove,
        onPostpone = viewModel::postpone,
    )
}

private fun Context.handle(
    outcome: CrashReportSendOutcome,
    viewModel: CrashReportViewModel,
) {
    when (outcome) {
        CrashReportSendOutcome.OPENED -> viewModel.remove()
        CrashReportSendOutcome.OPENED_WITH_FULL_REPORT_COPIED -> {
            toast(R.string.root_crash_github_copied)
            viewModel.remove()
        }
        CrashReportSendOutcome.NO_APP_AVAILABLE -> toast(R.string.root_crash_no_app)
    }
}

private fun Context.toast(
    @StringRes message: Int,
) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
