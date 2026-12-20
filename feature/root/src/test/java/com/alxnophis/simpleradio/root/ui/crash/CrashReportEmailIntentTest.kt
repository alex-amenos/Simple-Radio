package com.alxnophis.simpleradio.root.ui.crash

import android.content.Intent
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class CrashReportEmailIntentTest {
    @Test
    fun `GIVEN a crash email WHEN converted to an intent THEN it targets mail apps with recipient, subject and body`() {
        val intent = CrashReportEmail(recipient = "to@example.com", subject = "Subject", body = "Body").toIntent()

        intent.action shouldBeEqualTo Intent.ACTION_SENDTO
        intent.data.toString() shouldBeEqualTo "mailto:"
        intent.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.toList() shouldBeEqualTo listOf("to@example.com")
        intent.getStringExtra(Intent.EXTRA_SUBJECT) shouldBeEqualTo "Subject"
        intent.getStringExtra(Intent.EXTRA_TEXT) shouldBeEqualTo "Body"
    }
}
