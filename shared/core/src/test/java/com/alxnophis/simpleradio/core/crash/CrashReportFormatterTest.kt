package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeLessOrEqualTo
import org.amshove.kluent.shouldContain
import org.amshove.kluent.shouldNotBeEmpty
import org.junit.jupiter.api.Test

internal class CrashReportFormatterTest {
    private val environment =
        CrashEnvironment(
            versionName = "1.2.3",
            versionCode = 42L,
            buildType = "release",
            androidRelease = "15",
            sdkInt = 35,
            device = "Google Pixel 9",
        )

    @Test
    fun `GIVEN an exception with a cause WHEN formatted THEN header fields and both exception class names are present`() {
        val error = IllegalStateException("outer", IllegalArgumentException("inner"))

        val report: String = CrashReportFormatter.format(environment, threadName = "main", throwable = error)

        report shouldContain "1.2.3"
        report shouldContain "42"
        report shouldContain "release"
        report shouldContain "15"
        report shouldContain "35"
        report shouldContain "Google Pixel 9"
        report shouldContain "main"
        report shouldContain "IllegalStateException"
        report shouldContain "IllegalArgumentException"
    }

    @Test
    fun `GIVEN an exception with null message WHEN formatted THEN it does not throw`() {
        val report: String = CrashReportFormatter.format(environment, "main", RuntimeException())

        report shouldContain "RuntimeException"
    }

    @Test
    fun `GIVEN an exception whose toString throws WHEN formatted THEN a non-empty report is returned`() {
        val hostile =
            object : RuntimeException("hostile") {
                override fun toString(): String = throw IllegalStateException("toString failed")
            }

        val report: String =
            CrashReportFormatter
                .format(environment, "main", hostile)
                .also { it.shouldNotBeEmpty() }
        report shouldContain "1.2.3"
    }

    @Test
    fun `GIVEN a 50_000 char trace WHEN formatted THEN length is at most MAX_REPORT_CHARS`() {
        val huge = RuntimeException("x".repeat(50_000))

        val report: String = CrashReportFormatter.format(environment, "main", huge)

        report.length shouldBeLessOrEqualTo CrashReportFormatter.MAX_REPORT_CHARS
        report shouldContain "1.2.3"
    }

    @Test
    fun `GIVEN a short trace WHEN formatted THEN it is not truncated`() {
        val report: String = CrashReportFormatter.format(environment, "main", RuntimeException("short"))

        (report.length < CrashReportFormatter.MAX_REPORT_CHARS) shouldBeEqualTo true
        report shouldContain "short"
    }

    @Test
    fun `GIVEN a trace over the limit WHEN formatted THEN the header, the start and the root cause are kept`() {
        val rootCause = IllegalStateException("ROOT_CAUSE_MARKER")
        val error = RuntimeException("x".repeat(50_000), rootCause)

        val report = CrashReportFormatter.format(environment, "main", error)

        report.length shouldBeLessOrEqualTo CrashReportFormatter.MAX_REPORT_CHARS
        report shouldContain "1.2.3"
        report shouldContain "RuntimeException"
        report shouldContain "truncated"
        report shouldContain "ROOT_CAUSE_MARKER"
    }
}
