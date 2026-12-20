package com.alxnophis.simpleradio.core.crash

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
internal class CrashReportRepositoryTest {
    @TempDir
    lateinit var tempDir: File

    private fun TestScope.repository() = CrashReportRepositoryImpl(CrashReportStore(tempDir), UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `GIVEN a saved report WHEN observing pendingReport THEN the report is emitted`() =
        runTest {
            CrashReportStore(tempDir).save("boom")

            repository().pendingReport.test {
                awaitItem() shouldBeEqualTo "boom"
            }
        }

    @Test
    fun `GIVEN no saved report WHEN observing pendingReport THEN null is emitted`() =
        runTest {
            repository().pendingReport.test {
                awaitItem().shouldBeNull()
            }
        }

    @Test
    fun `GIVEN a saved report WHEN it is discarded while observed THEN null follows and the file is gone`() =
        runTest {
            CrashReportStore(tempDir).save("boom")
            val repository = repository()

            repository.pendingReport.test {
                awaitItem() shouldBeEqualTo "boom"

                repository.discardPendingReport()

                awaitItem().shouldBeNull()
            }
            CrashReportStore(tempDir).read().shouldBeNull()
        }

    @Test
    fun `GIVEN a discard before the first observation WHEN observing THEN null is emitted and the report never comes back`() =
        runTest {
            CrashReportStore(tempDir).save("boom")
            val repository = repository()

            repository.discardPendingReport()

            repository.pendingReport.test {
                awaitItem().shouldBeNull()
                expectNoEvents()
            }
        }

    @Test
    fun `GIVEN two observers WHEN a report exists THEN both see it and it is read once`() =
        runTest {
            CrashReportStore(tempDir).save("boom")
            val repository = repository()

            repository.pendingReport.test { awaitItem() shouldBeEqualTo "boom" }
            CrashReportStore(tempDir).clear()

            repository.pendingReport.test { awaitItem() shouldBeEqualTo "boom" }
        }

    @Test
    fun `GIVEN a discard WHEN the file delete has not run yet THEN null is already emitted`() =
        runTest {
            CrashReportStore(tempDir).save("boom")
            val repository = CrashReportRepositoryImpl(CrashReportStore(tempDir), StandardTestDispatcher(testScheduler))
            val emissions = mutableListOf<String?>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.pendingReport.collect { emissions += it } }
            runCurrent()
            emissions shouldBeEqualTo listOf("boom")

            val discard = launch(UnconfinedTestDispatcher(testScheduler)) { repository.discardPendingReport() }

            emissions shouldBeEqualTo listOf("boom", null)
            CrashReportStore(tempDir).read() shouldBeEqualTo "boom"
            runCurrent()
            discard.join()
            CrashReportStore(tempDir).read().shouldBeNull()
        }
}
