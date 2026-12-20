package com.alxnophis.simpleradio.root.ui.crash

import android.content.Intent
import android.net.Uri
import com.alxnophis.simpleradio.root.BuildConfig

internal data class CrashReportEmail(
    val recipient: String,
    val subject: String,
    val body: String,
) {
    fun toIntent(): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body)

    companion object {
        private const val SUBJECT = "Simple Radio crash report"

        fun from(
            report: String,
            recipient: String = BuildConfig.CRASH_REPORT_EMAIL,
        ): CrashReportEmail = CrashReportEmail(recipient = recipient, subject = SUBJECT, body = report)
    }
}
