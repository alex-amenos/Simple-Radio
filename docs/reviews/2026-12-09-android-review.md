# Android code review: findings (2026-12-09)

A whole-project review of Simple Radio at commit `9bb66df`, done with the `android-pr-reviewer` agent from [android-review-plugin](https://github.com/alex-amenos/android-review-plugin) (version 0.4.0). The agent runs the architecture, Compose UI, and performance and memory reviews and merges them into one ranked list. These are suggestions for you to triage: nothing in the code was changed.

## How this was produced

- **Scope:** the whole project, because there was no diff. The agent read production code under `src/main` in every module, the Gradle files, manifests, and `AGENTS.md`. Tests, generated code, and screenshots were out of scope.
- **Rules applied:** the project's own `AGENTS.md` (MVI feature slices, internal by default, features should not depend on each other, adaptive layout rule). Formatting and rules that ktlint and Android Lint already catch were not repeated.
- **Verification:** nothing was built, run, or profiled. Each finding below was re-checked against the cited lines after the review. Findings marked **Likely** depend on runtime behavior, device behavior, or configuration that reading the code cannot confirm.
- **Severity:** Blocking means it breaks a stated architecture rule or is costly to undo. Important means likely to cause trouble soon. Suggestion means an improvement. "Confirmed" means the whole problem is visible in the code that was read.

**Summary:** 1 blocking, 7 important, 4 suggestions shown, plus 7 smaller suggestions listed at the end. None of the Important findings is a crash.

## Blocking

### 1. `:feature:search` depends on two other feature modules
**Confirmed** · `feature/search/build.gradle:9-10`

`AGENTS.md` says feature modules should generally not depend on other features, and the rest of the codebase follows it: `HomeFeature.kt:12` says so explicitly, and `:feature:settings` avoids a country-selector dependency by taking a `Pair<String?, String?>` at `SettingsNavGraph.kt:14`.

`:feature:search` uses `:feature:settings` only for `SettingsRepository` (`SearchViewModel.kt:14`, `:41`, `:52-62`). It uses `:feature:country-selector` only for the `Country` type, through a typealias (`search/data/model/Country.kt:3`, also `SearchContract.kt:9`, `SearchRequest.kt:4`, `SearchScreen.kt:111`).

`SearchModule.kt:19` passes `getOrNull()` for the repository and `SearchViewModel.kt:41` makes it nullable, so if the settings DI module were missing, the default-country feature would turn off silently instead of failing.

**Fix:** move `Country` and a small default-country read interface to `:shared:core` or `:shared:storage` and have both features depend on that, or let `:feature:root` pass the default country into search the way it already passes country results. Then drop the two `project()` lines and make the ViewModel dependency non-null.

Note: `AGENTS.md` says "generally", so you may decide this is an accepted exception. The review treats it as Blocking because the rule is written down and the code otherwise follows it.

## Important

### 2. Player screen compares orientation instead of using the side-layout rule
**Confirmed** · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:117`

`AGENTS.md` says to use `rememberShouldUseSideLayout()` and not to compare orientation directly. `val isLandscape = maxWidth > maxHeight` is half of that rule, so a tablet in portrait (width of 600dp or more) gets the portrait player while Home and Search (`HomeScreen.kt:73`, `SearchScreen.kt:87`) show the rail and two-pane layout.

**Fix:** `val useSideLayout = rememberShouldUseSideLayout()` and branch on it. Keep `maxHeight` only for the icon size.

### 3. The "open player" intent may be handled again after the Activity is recreated
**Likely** · `feature/root/.../ui/RootActivity.kt:43` and `:86-88`

`handleIntent(intent)` runs on every `onCreate`, and `getIntent()` survives recreation. The manifest's `configChanges` (`feature/root/src/main/AndroidManifest.xml:6`) omit `uiMode`, `locale`, and `fontScale`. After the user opens the app from the media notification, goes back to Home, and then changes the theme (`SettingsRepositoryImpl.kt:73` calls `AppNightModeManager.apply`, which recreates the Activity on API 31+) or the system font size, the player screen may be pushed again. This depends on runtime Activity behavior that was not run.

**Fix:** call `handleIntent(intent)` only when `savedInstanceState == null`, or clear the action once handled.

### 4. The "Live" pulse animation is read during composition
**Confirmed** · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:332-338`

`pulseAlpha` is read while composing (`val dotAlpha = if (status == Playing) pulseAlpha else 1f`), so while a station plays, the chip recomposes every frame for as long as the screen is open. For a radio app that stays open for hours that is constant CPU and battery cost for an 8dp dot. A benchmark would give the number; the read location is the cause.

**Fix:** read the animated value in a layer lambda, for example `Modifier.graphicsLayer { alpha = if (playing) pulseAlpha else 1f }`, so only drawing is invalidated. Create the infinite transition only while playing.

### 5. The remove control on a favorite is a 36dp target with no role
**Confirmed** · `feature/favorites/.../ui/composable/FavoritesScreen.kt:216-232`

The delete control is a `Box` with `.clickable(...).size(36.dp)` and an 18dp icon. That is below the 48dp minimum and has no `Role.Button`. It sits on a card that also starts playback, so a miss can play the station.

**Fix:** use an `IconButton` (48dp target) anchored in the corner, or make the hit area 48dp while keeping the 36dp visual, and add `role = Role.Button`.

### 6. Several places write the status-bar icon color and can disagree
**Likely** · `shared/core/.../ui/theme/Theme.kt:25`, `feature/root/.../ui/composable/OfflineIndicator.kt:46-69`, `feature/home/.../HomeScreen.kt:74`, `feature/settings/.../SettingsScreen.kt:45`

`AppTheme` sets `isAppearanceLightStatusBars = !darkTheme` in a `SideEffect`. `HomeScreen` and `SettingsScreen` wrap themselves in `AppTheme` again below `RootActivity`'s, so those writes can run after `OfflineIndicator`'s "force light icons while offline" writes. In light theme, when offline at launch or after `HomeScreen` recomposes, the icons may be reset to dark on the dark-green banner. The extra `SideEffect` at `OfflineIndicator.kt:64-69` looks like an earlier patch for this. It depends on composition order at runtime.

**Fix:** keep one owner of status-bar appearance, for example `RootActivity` computing it from `isDarkTheme && isOnline`, and remove the nested `AppTheme {}` wrappers in `HomeScreen` and `SettingsScreen`, since the other screens do not have them.

### 7. The player screen applies only status-bar insets
**Likely** · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:111-173` (`statusBarsPadding()` at `:140`, `:151`, `:157`, `:185`, `:213`)

Every other screen uses `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` according to `AGENTS.md`, but this screen only uses `statusBarsPadding()` with the app drawing edge to edge. Nothing above it consumes or applies the navigation-bar or display-cutout insets (`RootActivity.kt:53-76` consumes the top inset only). In landscape, with a side navigation bar or a camera cutout, the back button and controls could sit under them. This was not run on a device.

**Fix:** put `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` on the root layout, or wrap the screen in a `Scaffold` like its siblings.

### 8. ExoPlayer is built without a wake mode
**Likely** · `feature/radio-player/.../playback/PlaybackService.kt:42-48`

This is a streaming radio app that plays with the screen off. Neither `setWakeMode(C.WAKE_MODE_NETWORK)` nor the `WAKE_LOCK` permission appears anywhere in the project (a search of all Kotlin and XML files found none). Without a wake mode, the CPU or Wi-Fi may sleep during background playback on some devices and cause dropouts. This was not tested on a device.

**Fix:** add `.setWakeMode(C.WAKE_MODE_NETWORK)` on the builder and `<uses-permission android:name="android.permission.WAKE_LOCK" />` in the radio-player manifest. Check on a device first that dropouts actually happen.

## Suggestions

### 9. The media controller is never released, and Retry cannot reconnect
**Likely** · `feature/radio-player/.../playback/RadioPlayerController.kt:60-67`, `:116-123`, `:132`

`RadioPlayer.release()` (`RadioPlayer.kt:30`) has no caller in production code, so the `MediaController` stays bound to `PlaybackService` for the life of the process (it is a Koin `single`). Separately, if the first connection fails, `connect()` marks `connected = false`, but `retry()` only goes through `withController`, which awaits the same failed deferred. The Retry button then republishes an error until something calls `connect()` again.

**Fix:** release on a clear signal, such as when playback stops and nothing is observing, and have `withController` call `connect()` when `!connected`.

### 10. The settings data model carries UI string resources and a triplicated enum
**Confirmed** · `feature/settings/.../data/model/SettingsPreferences.kt:24-31`, `.../ui/contract/SettingsContract.kt:52-66`

`ThemeOptions(@StringRes val label)` puts `R.string` in the data layer, and `ThemeOptions.label` is never read: the UI uses `Theme.label` (`SettingsThemeItem.kt:51`, `:67`). The same three-value enum then exists as `ThemeOptions`, `Theme`, and `AppNightMode`, with a mapper between each pair.

**Fix:** remove `label` from `ThemeOptions`. Optionally let the UI use `ThemeOptions` directly and keep only the label mapping in the settings UI.

### 11. Public types that are only used inside their own module
**Confirmed** · `shared/api/.../radiobrowser/RadioBrowserRetrofitFactory.kt:18`, `shared/api/.../interceptor/CountryCacheInterceptor.kt:6`, `feature/search/.../ui/model/SearchStationUiModel.kt:7`, `feature/settings/.../data/model/SettingsPreferencesError.kt:3`, `feature/radio-player/.../ui/composable/RadioPlayerBarTags.kt:3`

`AGENTS.md` defaults to `internal`. A search of all modules found each of these used only inside its own module. `NetworkStatusInterceptor` in the same package is already `internal`.

Related: `CountrySelectorRepository` (`data/repository/CountrySelectorRepository.kt:7-8`) is a public interface, which `AGENTS.md` allows, but it returns arrow-retrofit's `CallError`, so a transport type leaks out of the data layer. Search maps to its own `SearchError` instead.

**Fix:** mark these `internal`, and map country-selector failures to a small domain error like search does.

### 12. Lint errors never fail CI
**Likely** · `buildSystem/gradle/common-android-base.gradle:72`, `buildSystem/gradle/common-app-base.gradle:46`

`lint.xml` sets nine structured-coroutines rules to `severity="error"` and `AGENTS.md` lists `lintDebug` as CI validation, but `abortOnError = false` means nothing blocks, and `.github/workflows/android_ci.yml` only runs it and uploads the reports. `BaseApp.kt:58` (`CoroutineScope(SupervisorJob() + ioDispatcher).launch`) looks like the pattern `InlineCoroutineScope` targets with no suppression, while `CoreModule.kt:15` and `PlaybackService.kt:31` do suppress it. Branch protection and how the team reads the reports were not visible.

**Fix:** set `abortOnError = true`, or add a lint baseline so existing errors are suppressed or fixed and new ones fail the build.

## Smaller suggestions (not shown in the main list)

These were dropped from the main list to keep it short. They were not individually re-checked against the code, except where noted.

- `feature/country-selector/.../CountrySelectorViewModel.kt:65-69`: a third state style (plain `MutableStateFlow` with `copy`, while the state class is `@optics`). `AGENTS.md` prefers Optics, or `BaseViewModel` / `stateIn`.
- `feature/favorites/.../FavoritesScreen.kt:202`: a hardcoded, unlocalized `"$it kbps"` string rebuilt on every recomposition, while search has a string resource and `rememberTechnicalInfo`.
- `shared/core`: possibly unused production code: `CoreTopBar`, `CoreButtonMajor`, `CoreButtonMinor`, `CoreErrorDialog`, `CoreLoadingDialog`, `shimmerBrush`, `ImmutableListParceler`, `BaseDateFormatter`, `BaseRandomProvider`, the `"applicationScope"` binding (`CoreModule.kt:23`), and `showNotification`, `appPendingIntent`, `hasPermission`, `isValidUrl`, `doNothing`.
- `AGENTS.md` convention (not enforced by ktlint): multi-call modifier chains kept inline at `CountrySelectorScreen.kt:128`, `FavoritesScreen.kt:87`, `:103`, `:268`, `SettingsFavoritesSortSection.kt:68`; `RadioPlayerBar.kt:36` puts an `org.koin` import before the project imports (this one was confirmed).
- `SettingsRepositoryImpl.kt:51-52`: `getSettingsFlow()` writes SharedPreferences on every emission for every collector (Root, Search, and Settings ViewModels), and `updateThemeOption` writes again at `:72`.
- `shared/api/src/main/AndroidManifest.xml:6`: `POST_NOTIFICATIONS` is declared in the network module (it belongs with radio-player), and a search found no Kotlin code that requests it at runtime (Likely).
- `RadioPlayerScreen.kt:463-468`: while buffering, the 108dp play/pause button is still clickable but shows only a spinner with no label for TalkBack.

## Areas the review found fine

- **Lazy lists:** Search, Favorites, and CountrySelector use stable keys, and Search sets `contentType`.
- **Flows:** all screens collect with `collectAsStateWithLifecycle`.
- **Coroutines:** no `GlobalScope` or `runBlocking`, and the service and controller scopes are cancelled where they are owned.
- **Main-thread work:** DataStore and Room calls go through suspend APIs.
- **Cleanup:** the network callback is unregistered in `awaitClose`.
- **Visibility:** ViewModels, use cases, and repository implementations are all `internal`.
- **Compose stability:** strong skipping is enabled (`common-android-compose.gradle`, Kotlin 2.4.20), so stability was not flagged.

## Limits

- One review pass by one agent, reading the code only. Nothing was built, run, profiled, or tested on a device, and Gradle and lint were not run.
- Findings marked Likely may not reproduce. The review could see neither branch protection nor how reports are read in CI.
- The review is a starting point for triage, not a decision about what to merge.
