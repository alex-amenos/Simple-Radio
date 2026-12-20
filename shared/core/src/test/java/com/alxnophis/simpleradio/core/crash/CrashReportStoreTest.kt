package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeFalse
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldBeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

internal class CrashReportStoreTest {
    @TempDir
    lateinit var tempDir: File

    private val directory get() = File(tempDir, "crash_reports")

    private fun store(maxReports: Int = 5) = CrashReportStore(directory, maxReports)

    @Test
    fun `GIVEN an empty store WHEN reading THEN there is no report`() {
        store().latest().shouldBeNull()
        store().all() shouldBeEqualTo emptyList()
    }

    @Test
    fun `GIVEN a saved report WHEN reading THEN the same text and time come back`() {
        val store = store()

        store.save("report text", 1_766_000_000_000L).shouldBeTrue()

        store.latest()?.text shouldBeEqualTo "report text"
        store.latest()?.timestampMillis shouldBeEqualTo 1_766_000_000_000L
    }

    @Test
    fun `GIVEN several reports WHEN reading THEN the newest is first`() {
        val store = store()
        store.save("first", 1_000L)
        store.save("second", 2_000L)
        store.save("third", 3_000L)

        store.all().map(CrashReport::text) shouldBeEqualTo listOf("third", "second", "first")
        store.latest()?.text shouldBeEqualTo "third"
    }

    @Test
    fun `GIVEN timestamps with a different number of digits WHEN reading THEN the order is still by time`() {
        val store = store()
        store.save("older", 999L)
        store.save("newer", 1_000L)

        store.all().map(CrashReport::text) shouldBeEqualTo listOf("newer", "older")
    }

    @Test
    fun `GIVEN more reports than the limit WHEN saving THEN only the newest are kept`() {
        val store = store(maxReports = 2)

        (1..4).forEach { store.save("report $it", it * 1_000L) }

        store.all().map(CrashReport::text) shouldBeEqualTo listOf("report 4", "report 3")
    }

    @Test
    fun `GIVEN a saved report WHEN deleting it THEN it is gone and the others stay`() {
        val store = store()
        store.save("keep", 1_000L)
        store.save("drop", 2_000L)

        store.delete(store.latest()!!.id)

        store.all().map(CrashReport::text) shouldBeEqualTo listOf("keep")
    }

    @Test
    fun `GIVEN an id that points outside the directory WHEN deleting THEN the other file is not touched`() {
        val outside = File(tempDir, "important.txt").apply { writeText("data") }
        val store = store()
        store.save("report", 1_000L)

        store.delete("../important.txt")

        outside.exists().shouldBeTrue()
    }

    @Test
    fun `GIVEN saved reports WHEN clearing THEN none is left`() {
        val store = store()
        store.save("one", 1_000L)
        store.save("two", 2_000L)

        store.clear()

        store.all() shouldBeEqualTo emptyList()
    }

    @Test
    fun `GIVEN files that are not reports in the directory WHEN reading THEN they are ignored`() {
        val store = store()
        store.save("report", 1_000L)
        File(directory, "notes.txt").writeText("not a report")
        File(directory, "crash_0000000002000.txt.tmp").writeText("half written")

        store.all().map(CrashReport::text) shouldBeEqualTo listOf("report")
    }

    @Test
    fun `GIVEN a leftover temporary file WHEN saving THEN it is cleaned up`() {
        val store = store()
        store.save("first", 1_000L)
        val leftover = File(directory, "crash_0000000002000.txt.tmp").apply { writeText("half written") }

        store.save("second", 3_000L)

        leftover.exists().shouldBeFalse()
    }

    @Test
    fun `GIVEN a path that is a file WHEN saving THEN it returns false instead of throwing`() {
        val blocker = File(tempDir, "blocker").apply { writeText("a file, not a directory") }

        CrashReportStore(File(blocker, "crash_reports")).save("report", 1_000L).shouldBeFalse()
    }

    @Test
    fun `GIVEN a limit of zero WHEN creating the store THEN it is rejected`() {
        assertThrows<IllegalArgumentException> { CrashReportStore(directory, maxReports = 0) }
    }
}
