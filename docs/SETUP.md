# Project Setup

Follow these steps to configure, build, and run the Simple Radio app locally.

## Prerequisites

- Git
- Android Studio
- JDK 21 (Android Studio's bundled JDK is suitable if it is version 21)
- An Android emulator or a physical Android device running API 26 or newer

The project includes the Gradle wrapper, so you do not need to install Gradle separately. Android Studio can install the Android SDK components required by the project when you sync.

## 1. Get the project

Clone the repository and open its root directory in Android Studio:

```shell
git clone https://github.com/alex-amenos/Simple-Radio.git
cd Simple-Radio
```

In Android Studio, choose **Open** and select the `Simple-Radio` directory. If prompted, trust the project and sync it with Gradle. In **Settings > Build, Execution, Deployment > Build Tools > Gradle**, set **Gradle JDK** to JDK 21.

## 2. API credentials

The application communicates with public Radio Browser servers and does not require any third-party API credentials.

## 3. Build the debug app

From the project root, build the debug APK:

```shell
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat :app:assembleDebug`. The Android Gradle Plugin may prompt you to install missing SDK components; accept the licenses and install the requested components.

## 4. Launch the app

In Android Studio, start an emulator or connect an Android device with USB debugging enabled. Select the **app** run configuration and click **Run**.

Alternatively, install and launch the debug app on a running emulator or connected device:

```shell
./gradlew :app:installDebug
```

The debug application ID is `com.alxnophis.simpleradio.debug`.

## Crash reports

When the app crashes it saves a report on the device, and the next time it opens it offers to send it. Nothing is sent without a tap. The report can be opened as a GitHub issue in this repository, or sent by email when an address is configured:

```shell
./gradlew :app:assembleRelease -PcrashReportEmail=crashes@example.com
```

The property can also go in `~/.gradle/gradle.properties`. Without it the "send by email" option is hidden. In CI the address is the `CRASH_REPORT_EMAIL` repository variable. See [ADR 0006](./adr/0006-crash-reporting-without-third-party.md), including how to read a release stack trace with the `mapping.txt` that CI uploads.

## Useful checks

Run the project's CI checks from the repository root:

```shell
./gradlew ktlintCheck
./gradlew lintDebug
./gradlew koverHtmlReportDebug
```
