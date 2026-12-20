package com.alxnophis.simpleradio.core.crash

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.getSystemService
import com.alxnophis.simpleradio.core.BuildConfig

/** What happened when the user chose to send a report. */
enum class CrashReportSendOutcome {
    /** The email or browser app was opened with the report in it. */
    OPENED,

    /** The browser was opened, but the report did not fit in the address: the full text is on the clipboard to paste. */
    OPENED_WITH_FULL_REPORT_COPIED,

    /** There is no app that can handle it. */
    NO_APP_AVAILABLE,
}

/**
 * Hands a [CrashReport] to the user's own email or browser app. The app never sends anything itself: the user sees the
 * message in their app and decides whether to send it, so no network permission or third party service is involved.
 */
class CrashReportSender(
    private val context: Context,
    private val emailAddress: String = BuildConfig.CRASH_REPORT_EMAIL,
) {
    /** The address is set at build time with the `crashReportEmail` Gradle property. */
    val canSendByEmail: Boolean get() = emailAddress.isNotBlank()

    fun sendByEmail(report: CrashReport): CrashReportSendOutcome {
        if (!canSendByEmail) return CrashReportSendOutcome.NO_APP_AVAILABLE
        val intent =
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(emailAddress))
                .putExtra(Intent.EXTRA_SUBJECT, CrashReportLinks.emailSubject(report))
                .putExtra(Intent.EXTRA_TEXT, report.text)
        return if (start(intent)) CrashReportSendOutcome.OPENED else CrashReportSendOutcome.NO_APP_AVAILABLE
    }

    fun openGithubIssue(report: CrashReport): CrashReportSendOutcome {
        val link = CrashReportLinks.githubIssue(report)
        // Copy first: the browser takes the screen and the user comes back to paste.
        if (link.isTruncated) copy(report)
        val opened = start(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
        return when {
            !opened -> CrashReportSendOutcome.NO_APP_AVAILABLE
            link.isTruncated -> CrashReportSendOutcome.OPENED_WITH_FULL_REPORT_COPIED
            else -> CrashReportSendOutcome.OPENED
        }
    }

    fun copy(report: CrashReport) {
        context.getSystemService<ClipboardManager>()?.setPrimaryClip(ClipData.newPlainText("Simple Radio crash report", report.text))
    }

    private fun start(intent: Intent): Boolean =
        try {
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
}
