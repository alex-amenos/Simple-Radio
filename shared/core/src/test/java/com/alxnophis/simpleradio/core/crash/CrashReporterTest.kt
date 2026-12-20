package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldContain
import org.amshove.kluent.shouldNotBeNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

internal class CrashReporterTest {
    @TempDir
    lateinit var tempDir: File

    private val environment =
        CrashEnvironment(
            versionName = "1.0",
            versionCode = 1L,
            buildType = "release",
            androidRelease = "15",
            sdkInt = 35,
            device = "Test Device",
        )

    @Test
    fun `GIVEN a previous handler WHEN uncaught THEN the report is saved and the previous handler gets the same thread and error`() {
        val store = CrashReportStore(tempDir)
        var receivedThread: Thread? = null
        var receivedError: Throwable? = null
        val handler =
            CrashUncaughtExceptionHandler(store, environment) { thread, error ->
                receivedThread = thread
                receivedError = error
            }
        val error = RuntimeException("boom")

        handler.uncaughtException(Thread.currentThread(), error)

        store
            .read()
            .shouldNotBeNull() shouldContain "boom"
        receivedThread shouldBeEqualTo Thread.currentThread()
        receivedError shouldBeEqualTo error
    }

    @Test
    fun `GIVEN no previous handler WHEN an exception is uncaught THEN the report is saved and nothing is thrown`() {
        val store = CrashReportStore(tempDir)
        val handler = CrashUncaughtExceptionHandler(store, environment, previous = null)

        handler.uncaughtException(Thread.currentThread(), RuntimeException("boom"))

        store
            .read()
            .shouldNotBeNull() shouldContain "boom"
    }

    @Test
    fun `GIVEN a store that cannot write WHEN an exception is uncaught THEN the previous handler is still called`() {
        val notADirectory = File(tempDir, "file").apply { writeText("x") }
        val store = CrashReportStore(notADirectory)
        var previousCalled = false
        val handler = CrashUncaughtExceptionHandler(store, environment) { _, _ -> previousCalled = true }

        handler.uncaughtException(Thread.currentThread(), RuntimeException("boom"))

        previousCalled shouldBeEqualTo true
        store
            .read()
            .shouldBeNull()
    }
}
