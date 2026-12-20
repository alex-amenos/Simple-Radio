package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class CrashReportTest {
    @Test
    fun `GIVEN a formatted report WHEN reading the summary THEN it is the exception line`() {
        CrashReportMother.create(IllegalStateException("Boom")).summary shouldBeEqualTo "java.lang.IllegalStateException: Boom"
    }

    @Test
    fun `GIVEN a formatted report WHEN reading the app info THEN it has the version and the build type`() {
        CrashReportMother.create().appInfo shouldBeEqualTo "com.alxnophis.simpleradio 1.0.0-beta04 (1000) release"
    }

    @Test
    fun `GIVEN a text without the expected fields WHEN reading them THEN they are empty and nothing fails`() {
        val report = CrashReport(id = "crash_1.txt", timestampMillis = 1L, text = "")

        report.summary shouldBeEqualTo ""
        report.appInfo shouldBeEqualTo ""
    }

    @Test
    fun `GIVEN a very long exception message WHEN reading the summary THEN it is cut`() {
        val report = CrashReportMother.create(IllegalStateException("m".repeat(500)))

        report.summary.length shouldBeEqualTo 120
    }
}
