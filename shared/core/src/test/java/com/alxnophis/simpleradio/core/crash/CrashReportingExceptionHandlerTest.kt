package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldContain
import org.amshove.kluent.shouldNotBeNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

internal class CrashReportingExceptionHandlerTest {
    @TempDir
    lateinit var tempDir: File

    private val originalHandler = Thread.getDefaultUncaughtExceptionHandler()
    private val received = mutableListOf<Pair<Thread, Throwable>>()
    private val previous = Thread.UncaughtExceptionHandler { thread, throwable -> received += thread to throwable }
    private val environment = CrashEnvironmentMother.create()

    private fun store() = CrashReportStore(File(tempDir, "crash_reports"))

    @AfterEach
    fun restoreDefaultHandler() {
        Thread.setDefaultUncaughtExceptionHandler(originalHandler)
    }

    @Test
    fun `GIVEN a crash WHEN handled THEN the report is saved with the thread name`() {
        val store = store()
        val handler = CrashReportingExceptionHandler(store, environment, previous, clock = { 5_000L })

        handler.uncaughtException(Thread("worker-1"), IllegalStateException("Boom"))

        store.latest()?.text.shouldNotBeNull() shouldContain "Thread: worker-1"
        store.latest()?.summary shouldBeEqualTo "java.lang.IllegalStateException: Boom"
        store.latest()?.timestampMillis shouldBeEqualTo 5_000L
    }

    @Test
    fun `GIVEN a crash WHEN handled THEN the previous handler still gets it`() {
        val thread = Thread("main")
        val throwable = IllegalStateException("Boom")

        CrashReportingExceptionHandler(store(), environment, previous).uncaughtException(thread, throwable)

        received shouldBeEqualTo listOf(thread to throwable)
    }

    @Test
    fun `GIVEN no previous handler WHEN handled THEN the report is saved and nothing fails`() {
        val store = store()

        CrashReportingExceptionHandler(store, environment, previous = null).uncaughtException(Thread("main"), IllegalStateException("Boom"))

        store.latest().shouldNotBeNull()
    }

    @Test
    fun `GIVEN a store that cannot write WHEN handled THEN the previous handler still gets the crash`() {
        val blocker = File(tempDir, "blocker").apply { writeText("a file, not a directory") }
        val store = CrashReportStore(File(blocker, "crash_reports"))

        CrashReportingExceptionHandler(store, environment, previous).uncaughtException(Thread("main"), IllegalStateException("Boom"))

        received.size shouldBeEqualTo 1
    }

    @Test
    fun `GIVEN a clock that throws WHEN handled THEN the previous handler still gets the crash`() {
        val handler = CrashReportingExceptionHandler(store(), environment, previous, clock = { error("no clock") })

        handler.uncaughtException(Thread("main"), IllegalStateException("Boom"))

        received.size shouldBeEqualTo 1
        store().latest().shouldBeNull()
    }

    @Test
    fun `GIVEN two crashes WHEN handled THEN only the first is saved and both are passed on`() {
        val store = store()
        val handler = CrashReportingExceptionHandler(store, environment, previous, clock = { 1_000L })

        handler.uncaughtException(Thread("main"), IllegalStateException("first"))
        handler.uncaughtException(Thread("other"), IllegalStateException("second"))

        store.all().size shouldBeEqualTo 1
        store.latest()?.summary shouldBeEqualTo "java.lang.IllegalStateException: first"
        received.size shouldBeEqualTo 2
    }

    @Test
    fun `GIVEN the reporter installed twice WHEN a crash happens THEN it is saved and passed on once`() {
        val store = store()
        Thread.setDefaultUncaughtExceptionHandler(previous)

        CrashReporter.install(store, environment)
        CrashReporter.install(store, environment)
        Thread.getDefaultUncaughtExceptionHandler().uncaughtException(Thread("main"), IllegalStateException("Boom"))

        store.all().size shouldBeEqualTo 1
        received.size shouldBeEqualTo 1
    }
}
