package com.alxnophis.simpleradio.core.crash

import java.net.URLEncoder

/** The address to open a GitHub issue with the report, and whether the report had to be shortened to fit in it. */
data class GithubIssueLink(
    val url: String,
    val isTruncated: Boolean,
)

/** Builds the texts and addresses used to send a [CrashReport]. They only use the JVM, so they are tested without Android. */
object CrashReportLinks {
    const val ISSUES_NEW_URL = "https://github.com/alex-amenos/Simple-Radio/issues/new"

    /** Issue form in `.github/ISSUE_TEMPLATE` that receives the report in its `report` field. */
    const val ISSUE_TEMPLATE = "crash_report.yml"

    /** Browsers and GitHub accept longer addresses, but proxies and some servers refuse more than about 8 KB. */
    const val MAX_URL_LENGTH = 7_000

    fun emailSubject(report: CrashReport): String {
        val build = report.appInfo.substringAfter(' ', missingDelimiterValue = report.appInfo)
        return listOf("Simple Radio crash", build)
            .filter(String::isNotBlank)
            .joinToString(" ")
            .let { prefix -> if (report.summary.isBlank()) prefix else "$prefix: ${report.summary}" }
    }

    /**
     * An issue form can be prefilled from the address, but the address has a limit. A report that does not fit keeps the
     * start and the end of the stack trace, and [GithubIssueLink.isTruncated] tells the caller to put the full text
     * somewhere the user can paste it from.
     */
    fun githubIssue(
        report: CrashReport,
        baseUrl: String = ISSUES_NEW_URL,
        maxUrlLength: Int = MAX_URL_LENGTH,
    ): GithubIssueLink {
        val title = "[Crash]: ${report.summary}".trimEnd()
        val prefix = "$baseUrl?template=$ISSUE_TEMPLATE&title=${encode(title)}&report="
        val budget = maxUrlLength - prefix.length
        if (encode(report.text).length <= budget) return GithubIssueLink(prefix + encode(report.text), isTruncated = false)

        // The longest text that still fits. The encoded length grows with the text, so a binary search finds it.
        var low = 0
        var high = report.text.length
        while (low < high) {
            val middle = (low + high + 1) / 2
            if (encode(report.text.abbreviate(middle)).length <= budget) low = middle else high = middle - 1
        }
        return GithubIssueLink(prefix + encode(report.text.abbreviate(low)), isTruncated = true)
    }

    // URLEncoder writes a space as '+', which a query string reads as a space but a form field would keep.
    // The overload that takes a Charset needs API 33, and the app supports API 26.
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
