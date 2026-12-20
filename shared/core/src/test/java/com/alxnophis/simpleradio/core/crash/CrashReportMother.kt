package com.alxnophis.simpleradio.core.crash

internal object CrashEnvironmentMother {
    fun create(
        versionName: String = "1.0.0-beta04",
        versionCode: Long = 1000L,
        buildType: String = "release",
    ): CrashEnvironment =
        CrashEnvironment(
            applicationId = "com.alxnophis.simpleradio",
            versionName = versionName,
            versionCode = versionCode,
            buildType = buildType,
            androidRelease = "16",
            sdkInt = 36,
            manufacturer = "Google",
            model = "Pixel 8",
            locale = "es-ES",
        )
}

internal object CrashReportMother {
    const val TIMESTAMP = 1_766_000_000_000L

    fun create(
        throwable: Throwable = IllegalStateException("Boom"),
        timestampMillis: Long = TIMESTAMP,
        threadName: String = "main",
    ): CrashReport =
        CrashReport(
            id = "crash_$timestampMillis.txt",
            timestampMillis = timestampMillis,
            text = CrashReportFormatter.format(CrashEnvironmentMother.create(), threadName, throwable, timestampMillis),
        )
}

/** A throwable with a very long, very deep stack trace and a root cause at the end. */
internal fun hugeThrowable(): Throwable {
    val cause = IllegalArgumentException("root cause")
    return RuntimeException("wrapper " + "y".repeat(40_000), cause)
}
