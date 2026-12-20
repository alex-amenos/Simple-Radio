package com.alxnophis.simpleradio.root.ui.viewmodel

import app.cash.turbine.test
import com.alxnophis.simpleradio.core.crash.CrashReportStore
import com.alxnophis.simpleradio.testing.base.BaseUnitTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@ExperimentalCoroutinesApi
internal class CrashReportViewModelUnitTests : BaseUnitTest() {
    @TempDir
    lateinit var tempDir: File

    private val store by lazy { CrashReportStore(File(tempDir, "crash_reports")) }

    private fun viewModel() = CrashReportViewModel(store, ioDispatcher = testDispatcher)

    @Test
    fun `GIVEN no saved crash WHEN initialize viewmodel THEN there is no report to show`() {
        runTest(testDispatcher) {
            val viewModel = viewModel()

            viewModel.report.test {
                awaitItem().shouldBeNull()
                runCurrent()
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN a saved crash WHEN initialize viewmodel THEN the report is shown`() {
        runTest(testDispatcher) {
            store.save("old", 1_000L)
            store.save("last crash", 2_000L)
            val viewModel = viewModel()

            viewModel.report.test {
                awaitItem().shouldBeNull()
                runCurrent()
                awaitItem()?.text shouldBeEqualTo "last crash"
            }
        }
    }

    @Test
    fun `GIVEN a shown report WHEN postponed THEN it is hidden but still saved for the next launch`() {
        runTest(testDispatcher) {
            store.save("last crash", 2_000L)
            val viewModel = viewModel()
            runCurrent()

            viewModel.postpone()
            runCurrent()

            viewModel.report.value.shouldBeNull()
            store.latest()?.text shouldBeEqualTo "last crash"
        }
    }

    @Test
    fun `GIVEN a shown report WHEN removed THEN it is hidden and deleted from the store`() {
        runTest(testDispatcher) {
            store.save("last crash", 2_000L)
            val viewModel = viewModel()
            runCurrent()

            viewModel.remove()
            runCurrent()

            viewModel.report.value.shouldBeNull()
            store.latest().shouldBeNull()
        }
    }

    @Test
    fun `GIVEN two saved crashes WHEN the shown one is removed THEN the older one is offered next launch`() {
        runTest(testDispatcher) {
            store.save("older", 1_000L)
            store.save("last crash", 2_000L)
            val viewModel = viewModel()
            runCurrent()

            viewModel.remove()
            runCurrent()

            val nextLaunch = viewModel()
            runCurrent()
            nextLaunch.report.value?.text shouldBeEqualTo "older"
        }
    }

    @Test
    fun `GIVEN no report WHEN removed THEN nothing happens`() {
        runTest(testDispatcher) {
            val viewModel = viewModel()
            runCurrent()

            viewModel.remove()
            runCurrent()

            viewModel.report.value.shouldBeNull()
        }
    }
}
