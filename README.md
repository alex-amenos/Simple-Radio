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

### Android Auto

<table>
  <tr>
    <td align="center"><img src="docs/images/android-auto-favorites.png" width="260" alt="Favorites list in Android Auto"><br><sub>Favorites in the car</sub></td>
    <td align="center"><img src="docs/images/android-auto-player.png" width="260" alt="Android Auto player with previous, pause and next"><br><sub>Car player</sub></td>
    <td align="center"><img src="docs/images/android-auto-empty.png" width="260" alt="Android Auto message asking to add favorites in the phone app"><br><sub>No favorites yet</sub></td>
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
    <td align="center"><img src="docs/images/tablet-country-selector.png" width="420" alt="Country selector centered on a tablet"><br><sub>Country selector on a tablet</sub></td>
  </tr>
</table>

## ✨ Features

See the [app features and use cases](./docs/FEATURES.md) for a guide to searching, listening, and personalizing the app.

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
  * [ADR 0005: Encrypted Preferences with a Keystore-backed Tink Cipher](./docs/adr/0005-encrypted-preferences.md)
  * [ADR 0006: UiState Default Values Live in `initialState`](./docs/adr/0006-ui-state-defaults-in-initial-state.md)
  * [ADR 0007: R8 Keep Rules We Must Not Remove](./docs/adr/0007-r8-keep-rules.md)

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
