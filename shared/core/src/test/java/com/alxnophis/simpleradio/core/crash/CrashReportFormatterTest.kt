package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeLessOrEqualTo
import org.amshove.kluent.shouldContain
import org.junit.jupiter.api.Test

internal class CrashReportFormatterTest {
    private val environment = CrashEnvironmentMother.create()

    @Test
    fun `GIVEN a crash WHEN formatted THEN the report has the build, the device and the thread`() {
        val text = CrashReportFormatter.format(environment, "main", IllegalStateException("Boom"), CrashReportMother.TIMESTAMP)

        text shouldContain "App: com.alxnophis.simpleradio 1.0.0-beta04 (1000) release"
        text shouldContain "Android: 16 (API 36)"
        text shouldContain "Device: Google Pixel 8"
        text shouldContain "Locale: es-ES"
        text shouldContain "Thread: main"
        text shouldContain "Time: 2025-12-17T"
    }

    @Test
    fun `GIVEN a crash WHEN formatted THEN the stack trace follows its header`() {
        val text = CrashReportFormatter.format(environment, "main", IllegalStateException("Boom"), CrashReportMother.TIMESTAMP)

        text shouldContain "Stack trace:\njava.lang.IllegalStateException: Boom\n"
    }

    @Test
    fun `GIVEN an exception with a cause WHEN formatted THEN the root cause is in the report`() {
        val throwable = RuntimeException("outer", IllegalArgumentException("inner"))

        val text = CrashReportFormatter.format(environment, "main", throwable, CrashReportMother.TIMESTAMP)

        text shouldContain "Caused by: java.lang.IllegalArgumentException: inner"
    }

    @Test
    fun `GIVEN a huge stack trace WHEN formatted THEN it is shortened and both ends are kept`() {
        val text = CrashReportFormatter.format(environment, "main", hugeThrowable(), CrashReportMother.TIMESTAMP)

        text.substringAfter("Stack trace:").length shouldBeLessOrEqualTo CrashReportFormatter.MAX_STACK_TRACE_LENGTH + 1
        text shouldContain "wrapper"
        text shouldContain "characters omitted"
        text shouldContain "Caused by: java.lang.IllegalArgumentException"
    }

    @Test
    fun `GIVEN an exception whose message throws WHEN formatted THEN the crash is still reported`() {
        val throwable =
            object : RuntimeException() {
                override val message: String get() = error("broken message")

                override fun toString(): String = error("broken toString")
            }

        val text = CrashReportFormatter.format(environment, "main", throwable, CrashReportMother.TIMESTAMP)

        text shouldContain "the stack trace could not be printed"
    }

    @Test
    fun `GIVEN a short text WHEN abbreviated THEN it is unchanged`() {
        "short".abbreviate(10) shouldBeEqualTo "short"
    }

    @Test
    fun `GIVEN a long text WHEN abbreviated THEN it fits and keeps its start and its end`() {
        val text = "START" + "-".repeat(1_000) + "END"

        val result = text.abbreviate(200)

        result.length shouldBeLessOrEqualTo 200
        result shouldContain "START"
        result shouldContain "END"
        result shouldContain "omitted"
    }
}
