# ADR 0006: Crash Reporting without a Third-party Service

- **Status:** Accepted
- **Date:** 2026-12-20
- **Deciders:** Architecture Team

---

## Context

Release builds crash on some devices and nobody can see why: there is no remote logging, and Firebase Crashlytics and similar services are not an option (a closed SDK, a Google dependency, data leaving the device without the user's say). The release stack traces are also obfuscated by R8, so even a pasted trace is hard to read.

The goal is a way for a crash to reach the maintainer, by email or as an issue in this repository, with what is needed to fix it, and without a server or an SDK of our own.

## Decision

- **Save the crash locally, send nothing by itself.** `CrashReporter.install` (`:shared:core`, `core/crash`) sets the default uncaught exception handler as the first thing `BaseApp.onCreate` does, before Koin. The handler writes a text report and then calls the handler that was installed before, so the system still logs the crash, shows its dialog and ends the process. Saving never throws, and a crash while saving goes straight to the previous handler.
- **`CrashReportStore` keeps the last 5 reports** as files in `filesDir/crash_reports`, newest first. It is plain Kotlin on `java.io.File`, does not use Koin, and is tested on the JVM. The report is a file, not a preference, so ADR 0005 does not apply to it: it sits in the private app storage, and the user reads it before it leaves the device.
- **The user decides.** On the next launch `RootActivity` shows `CrashReportDialog` with the full text of the report and four actions: send by email, open a GitHub issue, copy, discard. Closing the dialog keeps the report for the next launch. Sending by email or opening the issue removes it, because the text is already in the draft.
- **Email** uses an `ACTION_SENDTO` `mailto:` intent, so the user's own mail app sends it. The address comes from the `crashReportEmail` Gradle property (`BuildConfig.CRASH_REPORT_EMAIL`). When it is empty the option is hidden. In CI it is the `CRASH_REPORT_EMAIL` repository variable.
- **GitHub issue** opens `issues/new?template=crash_report.yml&title=...&report=...` in the browser. The issue form `.github/ISSUE_TEMPLATE/crash_report.yml` has a `report` field that the address prefills. An address is limited (about 8 KB), so the link is kept under 7,000 characters. A longer report keeps the start (the header) and the end (the root cause) of the stack trace, and the full text is copied to the clipboard so the user can paste it.
- **What a report has:** time, application id, version name, version code, build type, Android release and API level, device manufacturer and model, locale, thread name and the stack trace with its causes. A trace over 24,000 characters loses its middle.
- **Readable release traces:** `app/proguard-rules.pro` keeps `SourceFile` and `LineNumberTable` and renames the source file attribute. Class and method names stay obfuscated, so CI uploads the `mapping.txt` of every push build as the artifact `R8 mapping <sha>`. The version code and build type in the report tell which build to use. To read a trace: `retrace mapping.txt trace.txt` (from the Android SDK command-line tools).

## Consequences

- A stack trace can contain data (a station name or a URL in an exception message). That is why the dialog shows exactly what would be sent and nothing is sent without a tap.
- Only uncaught exceptions on the JVM are saved. A native crash, an ANR or the system killing the app for memory leave no report.
- A crash during `Application.onCreate` is saved, but the dialog needs the activity to start, so the user sees it only once the app starts again. A crash on every launch never shows it. The report is still in the app storage.
- The user has to take two steps (open the dialog, press send) and have a mail app or a browser. That is the cost of not having a backend, and the reason the report is also easy to copy.
- Nothing here needs a server, a key or a new permission.
