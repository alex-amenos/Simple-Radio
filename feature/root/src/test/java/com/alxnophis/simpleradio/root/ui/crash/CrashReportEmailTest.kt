package com.alxnophis.simpleradio.root.ui.crash

import com.alxnophis.simpleradio.root.BuildConfig
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class CrashReportEmailTest {
    @Test
    fun `GIVEN a report WHEN building the email with defaults THEN recipient is the project constant and body equals the report`() {
        val email = CrashReportEmail.from("boom")

        email.recipient shouldBeEqualTo BuildConfig.CRASH_REPORT_EMAIL
        email.recipient shouldBeEqualTo "simpleradio.barometer195@passmail.com"
        email.body shouldBeEqualTo "boom"
        email.subject shouldBeEqualTo "Simple Radio crash report"
    }

    @Test
    fun `GIVEN a custom recipient WHEN building the email THEN that recipient is used`() {
        val email = CrashReportEmail.from("boom", recipient = "someone@example.com")

        email.recipient shouldBeEqualTo "someone@example.com"
    }
}
