package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeFalse
import org.amshove.kluent.shouldBeLessOrEqualTo
import org.amshove.kluent.shouldBeTrue
import org.amshove.kluent.shouldContain
import org.amshove.kluent.shouldNotContain
import org.amshove.kluent.shouldStartWith
import org.junit.jupiter.api.Test
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

internal class CrashReportLinksTest {
    @Test
    fun `GIVEN a report WHEN building the email subject THEN it has the version and the exception`() {
        CrashReportLinks.emailSubject(CrashReportMother.create(IllegalStateException("Boom"))) shouldBeEqualTo
            "Simple Radio crash 1.0.0-beta04 (1000) release: java.lang.IllegalStateException: Boom"
    }

    @Test
    fun `GIVEN a report without fields WHEN building the email subject THEN it is still a subject`() {
        CrashReportLinks.emailSubject(CrashReport("crash_1.txt", 1L, "")) shouldBeEqualTo "Simple Radio crash"
    }

    @Test
    fun `GIVEN a short report WHEN building the issue link THEN it is complete and not truncated`() {
        val report = CrashReportMother.create()

        val link = CrashReportLinks.githubIssue(report)

        link.isTruncated.shouldBeFalse()
        link.url shouldStartWith "https://github.com/alex-amenos/Simple-Radio/issues/new?template=crash_report.yml&title="
        reportOf(link) shouldBeEqualTo report.text
    }

    @Test
    fun `GIVEN a report WHEN building the issue link THEN the title names the exception`() {
        val link = CrashReportLinks.githubIssue(CrashReportMother.create(IllegalStateException("Boom")))

        decode(link.url.substringAfter("&title=").substringBefore("&")) shouldBeEqualTo "[Crash]: java.lang.IllegalStateException: Boom"
    }

    @Test
    fun `GIVEN a report with spaces, newlines and accents WHEN building the issue link THEN nothing needs more escaping`() {
        val report = CrashReportMother.create(IllegalStateException("Estación & más = 100% #1"))

        val link = CrashReportLinks.githubIssue(report)

        link.url shouldNotContain " "
        link.url shouldNotContain "+"
        link.url shouldNotContain "\n"
        reportOf(link) shouldBeEqualTo report.text
    }

    @Test
    fun `GIVEN a huge report WHEN building the issue link THEN it fits the limit and says it was truncated`() {
        val report = CrashReportMother.create(hugeThrowable())

        val link = CrashReportLinks.githubIssue(report)

        link.isTruncated.shouldBeTrue()
        link.url.length shouldBeLessOrEqualTo CrashReportLinks.MAX_URL_LENGTH
    }

    @Test
    fun `GIVEN a huge report WHEN building the issue link THEN the header and the root cause are kept`() {
        val report = CrashReportMother.create(hugeThrowable())

        val text = reportOf(CrashReportLinks.githubIssue(report))

        text shouldContain "App: com.alxnophis.simpleradio 1.0.0-beta04 (1000) release"
        text shouldContain "characters omitted"
        text shouldContain "Caused by: java.lang.IllegalArgumentException"
    }

    @Test
    fun `GIVEN a limit just below the encoded size WHEN building the issue link THEN the result still fits`() {
        val report = CrashReportMother.create(IllegalStateException("Boom"))
        val full = CrashReportLinks.githubIssue(report).url

        val link = CrashReportLinks.githubIssue(report, maxUrlLength = full.length - 1)

        link.isTruncated.shouldBeTrue()
        link.url.length shouldBeLessOrEqualTo full.length - 1
    }

    private fun reportOf(link: GithubIssueLink): String = decode(link.url.substringAfter("&report="))

    private fun decode(value: String): String = URLDecoder.decode(value, StandardCharsets.UTF_8)
}
