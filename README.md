<h1 align="center">
  <img src="docs/images/app-logo.png" width="420" alt="Simple Radio">
</h1>

[![Android CI](https://github.com/alex-amenos/Simple-Radio/actions/workflows/android_ci.yml/badge.svg?branch=main)](https://github.com/alex-amenos/Simple-Radio/actions/workflows/android_ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.20-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-blue)

Simple Radio is a lightweight internet radio app for Android. Search thousands of stations from the public [Radio Browser](https://www.radio-browser.info/) directory by name and country, save your favorites, and keep listening in the background with a sleep timer. It is built with modern Android practices: Kotlin, Jetpack Compose, an MVI presentation layer, Koin for dependency injection, and Arrow for functional error handling.

## 📸 Visuals

### Search

<table>
  <tr>
    <td align="center"><img src="docs/images/search-default-country.png" width="260" alt="Search screen with the default country"><br><sub>Search with default country</sub></td>
    <td align="center"><img src="docs/images/search-by-name.png" width="260" alt="Search results for the word jazz"><br><sub>Search by station name (all countries)</sub></td>
    <td align="center"><img src="docs/images/country-selector.png" width="260" alt="Country selector screen"><br><sub>Country selector</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/country-filter.png" width="260" alt="Country selector filtered by Italy"><br><sub>Country search</sub></td>
    <td align="center"><img src="docs/images/search-by-country.png" width="260" alt="Search results for jazz in Italy"><br><sub>Results filtered by country</sub></td>
    <td></td>
  </tr>
</table>

### Favorites

<table>
  <tr>
    <td align="center"><img src="docs/images/favorites-dark.png" width="260" alt="Favorites screen in dark theme"><br><sub>Favorites (dark theme)</sub></td>
    <td align="center"><img src="docs/images/favorites-light.png" width="260" alt="Favorites screen in light theme"><br><sub>Favorites (light theme)</sub></td>
    <td></td>
  </tr>
</table>

### Player

<table>
  <tr>
    <td align="center"><img src="docs/images/player.png" width="260" alt="Full-screen radio player"><br><sub>Full-screen player</sub></td>
    <td align="center"><img src="docs/images/mini-player.png" width="260" alt="Floating mini player over the search results"><br><sub>Floating mini player</sub></td>
    <td align="center"><img src="docs/images/media-notification.png" width="260" alt="Media notification playing LOS40 Classic with its controls"><br><sub>Media notification while playing</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/sleep-timer-menu.png" width="260" alt="Sleep timer options"><br><sub>Sleep timer options</sub></td>
    <td align="center"><img src="docs/images/sleep-timer-active.png" width="260" alt="Player with an active sleep timer"><br><sub>Active sleep timer</sub></td>
    <td></td>
  </tr>
</table>

### Settings

<table>
  <tr>
    <td align="center"><img src="docs/images/settings-dark.png" width="260" alt="Settings screen in dark theme"><br><sub>Settings (dark theme)</sub></td>
    <td align="center"><img src="docs/images/settings-light.png" width="260" alt="Settings screen in light theme"><br><sub>Settings (light theme)</sub></td>
    <td></td>
  </tr>
</table>

### Adaptive layouts

The navigation bar becomes a rail on the left in landscape and on tablets or Chromebooks, and Search shows the form and the results side by side.

<table>
  <tr>
    <td align="center"><img src="docs/images/landscape-favorites.png" width="420" alt="Favorites in landscape with the navigation rail on the left"><br><sub>Favorites in landscape</sub></td>
    <td align="center"><img src="docs/images/landscape-search.png" width="420" alt="Search in landscape with the form on the left and the results on the right"><br><sub>Search in landscape</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/landscape-player.png" width="420" alt="Full-screen player in landscape"><br><sub>Player in landscape</sub></td>
    <td align="center"><img src="docs/images/tablet-favorites.png" width="420" alt="Favorites on a tablet"><br><sub>Favorites on a tablet</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/tablet-search.png" width="420" alt="Search on a tablet with a floating mini player"><br><sub>Search on a tablet</sub></td>
    <td></td>
  </tr>
</table>

## ✨ Features

See the [app features and use cases](./docs/FEATURES.md) for a guide to searching, listening, and personalizing the app.

## 🔄 Dependency updates

Last batch: **2026-12-20**, from the five open Dependabot PRs (#62 to #66), applied together in `gradle/libs.versions.toml`. All of them are **minor or patch** updates, so none breaks the API. Nothing could be compiled or tested where this batch was prepared, so run the CI checks before merging.

| Dependency | Update | Type | Used for |
| --- | --- | --- | --- |
| [Roborazzi](https://github.com/takahirom/roborazzi) | 1.76.0 → 1.81.0 | Minor (5 releases) | Screenshot tests (plugin and library) |
| [Chucker](https://github.com/ChuckerTeam/chucker) | 4.3.1 → 4.4.0 | Minor | HTTP inspector, debug builds only (`library-no-op` in release) |
| [Kotest](https://github.com/kotest/kotest) | 6.2.5 → 6.2.7 | Patch (2 releases) | Assertions in the `:feature:radio-player` tests |
| [Structured Coroutines](https://github.com/santimattius/structured-coroutines) | 1.2.1 → 1.2.2 | Patch | Lint rules and annotations for coroutines |
| [Version Catalog Update](https://github.com/littlerobots/version-catalog-update-plugin) | 1.1.1 → 1.1.2 | Patch | Gradle plugin that formats the version catalog |

### What each update brings

**Roborazzi 1.76.0 → 1.81.0**
- 1.77: `verifyRoborazzi*` and `compareRoborazzi*` reuse the configuration cache after `clean`, and the plugin no longer creates directories at configuration time.
- 1.78: opaque screenshots are written as RGB PNGs without alpha, and the canvases are reused, so recording is faster. The decoded pixels are the same.
- 1.79: new experimental `AccessibilityLegend` capture type (Robolectric only). Screenshot bitmaps are recycled right after their pixels are copied (bitmaps you pass to `Bitmap.captureRoboImage()` are not). Fixes an `ExceptionInInitializerError` in Compose Preview tests.
- 1.80: new experimental `roborazzi.problemSeverity.<id>` setting. Fewer class reloads in warm runs of the Robolectric daemon.
- 1.81: two opt-in options for faster recording, `roborazzi.record.image.png.writer=roborazzi` (multithreaded PNG writer) and `roborazzi.record.skipSavingUnchangedImage`.

**Chucker 4.3.1 → 4.4.0**
- Long-press the copy button to choose between the raw and the formatted body, and the connected peer IP in the transaction details.
- New translations: Arabic, Hindi, Japanese, Kazakh, Korean, Urdu and Uzbek.
- Fixes: the published AAR targets Java 17 bytecode again (it had been compiled with Java 21, which broke JDK 17 builds), a broken "Share as cURL" command when the body or headers have a backslash, a quote, `$` or a backtick, a Gson `NullPointerException` on cold start, and a memory leak in the transaction screen.
- Built with Kotlin 2.4.21, AGP 9.4.1, OkHttp 5.4.0 and Material 1.14.0.

**Kotest 6.2.5 → 6.2.7**
- 6.2.6: `kotestVersion` on the Gradle plugin extension, class-based type assertions return a typed instance, data class fields with different subtypes are reported, and the coroutine context propagates through `TestCoroutineInterceptor`.
- 6.2.7: `shouldHaveConcreteType` as an alias of `shouldBeTypeOf`, support for `com.android.kotlin.multiplatform.library`, faster `contain` matcher, compatibility with Gradle 9.9.0, and the original error is kept as the cause of a failed permutation.

**Structured Coroutines 1.2.1 → 1.2.2**
- Fewer false positives in `SCOPE_003`, `AsyncWithoutAwait`, `LifecycleAwareScope` and `ViewModelScopeLeak`: `launch` or `async` that are not from `kotlinx.coroutines` (for example `ActivityResultLauncher.launch`) and application scope factories are no longer reported.
- `SCOPE_003` now handles a `rememberCoroutineScope()` captured by local functions and honors `@Suppress` on them.

**Version Catalog Update 1.1.1 → 1.1.2**
- New setting to disable version grouping. No fixes or breaking changes are listed.

### Changes needed in the project

| Dependency | Change needed | Details |
| --- | --- | --- |
| Roborazzi | **None to merge.** Optional follow-up | `verifyRoborazziDebug` compares pixels, so the 26 baselines in `*/screenshot/` still pass. 1.78 changes the bytes of opaque PNGs, so the next `recordRoborazziDebug` will rewrite them and git will show them as modified. Run it once in a separate commit if you want clean diffs later. The project uses the same version for the plugin and the library, as 1.80 requires, and uses none of the new experimental options. 1.81 says `png.writer=roborazzi` will become the default in the next release. If the byte changes are a problem then, set `roborazzi.record.image.png.writer=imageio` in `gradle.properties`. |
| Chucker | None | `ChuckerInterceptor(context)` in `RadioBrowserRetrofitFactory` is unchanged. Chucker is built with Material 1.14.0 and the catalog has 1.12.0, so Gradle may resolve the newer Material in debug builds, where Chucker is present. Release builds use `library-no-op` and are not affected. Check the debug UI once. |
| Kotest | None | The `kotest` bundle is used only by the `:feature:radio-player` tests. `coroutines-test` is now part of the engine API, and the project already uses `kotlinx-coroutines-test`. |
| Structured Coroutines | None | `lint.xml` sets these rules as errors. The project has no suppressions for the fixed false positives, so nothing to remove. Run `./gradlew lintDebug` in case new rules or fixes change the report. |
| Version Catalog Update | None | The plugin is applied with the default settings. |

## 📚 Documentation

All project documentation lives in the [`docs`](./docs) folder.

* **[Project Setup Guide](./docs/SETUP.md):** Step-by-step instructions for configuring and running the app.
* **[End-to-End Testing Guide](./docs/E2E_TESTING.md):** How the E2E test suite is structured, how to run it, and the screen robot pattern.
* **[GitHub Guide](./docs/github.md):** Repository, CI workflows and the GitHub Actions used by the project.
* **Architecture Decision Records:**
  * [ADR 0001: Structured Coroutines Lint Integration](./docs/adr/0001-structured-coroutines.md)
  * [ADR 0002: End-to-End Testing Strategy & Architecture](./docs/adr/0002-end-to-end-testing-strategy.md)
  * [ADR 0003: Reactive Theming, Connectivity Monitoring, and ViewModel Patterns](./docs/adr/0003-reactive-theming-and-connectivity.md)
  * [ADR 0004: Deriving UiState with `stateIn` in ViewModels](./docs/adr/0004-ui-state-with-statein.md)

## ⚖️ Disclaimer

Simple Radio does not host, store or retransmit any audio of its own. The app only plays streams that broadcasters publish and that are listed in the public Radio Browser directory. All rights to station names, logos and audio belong to each radio station or its rights holders. This project is not affiliated with, endorsed by or sponsored by any of them.

## 🔗 Useful Links for Development

- [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html)
- [Compose Lint Rules by Slack](https://slackhq.github.io/compose-lints/rules/)
- [Ktlint Rules by Pinterest](https://pinterest.github.io/ktlint/rules/standard/)
- [AndroidX Libraries Versions](https://developer.android.com/jetpack/androidx/versions)
- [Compose BOM Version Mapping](https://developer.android.com/jetpack/compose/bom/bom-mapping)
- [Jetpack Compose to Kotlin Compatibility Map](https://developer.android.com/jetpack/androidx/releases/compose-kotlin)
- [Google App Architecture](https://developer.android.com/topic/architecture/intro)
