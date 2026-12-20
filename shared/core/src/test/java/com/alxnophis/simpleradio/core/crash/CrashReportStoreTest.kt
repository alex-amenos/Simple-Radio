package com.alxnophis.simpleradio.core.crash

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

internal class CrashReportStoreTest {
    @TempDir
    lateinit var tempDir: File

    private val store by lazy { CrashReportStore(tempDir) }

    @Test
    fun `GIVEN a saved report WHEN read THEN the same text comes back`() {
        store.save("boom")

        store.read() shouldBeEqualTo "boom"
    }

    @Test
    fun `GIVEN two saves WHEN read THEN only the last one remains`() {
        store.save("first")
        store.save("second")

        store.read() shouldBeEqualTo "second"
    }

    @Test
    fun `GIVEN a saved report WHEN clear THEN read returns null`() {
        store.save("boom")

        store.clear()

        store.read().shouldBeNull()
    }

    @Test
    fun `GIVEN a blank file WHEN read THEN null`() {
        store.save("  \n ")

        store.read().shouldBeNull()
    }

    @Test
    fun `GIVEN nothing saved WHEN read or clear THEN null and nothing is thrown`() {
        store.clear()

        store.read().shouldBeNull()
    }

    @Test
    fun `GIVEN a directory that does not exist WHEN save THEN nothing is thrown and read is null`() {
        val missing = CrashReportStore(File(tempDir, "missing/nested"))

        missing.save("boom")

        missing.read().shouldBeNull()
    }
}
