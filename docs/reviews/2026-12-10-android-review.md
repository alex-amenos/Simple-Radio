# Android code review: whole project (2026-12-10)

A whole-project review of Simple Radio on branch `docs/android-review-findings`, covering architecture, Compose UI, performance and memory, and security. This single report replaces and merges two earlier ones (`2026-12-09-android-review.md` and `2026-12-09-android-review-full.md`, see "How this was produced"). The suggestions are for you to triage: nothing in the code was changed.

## Summary

- **32 findings: 10 Important and 22 Suggestions; none is Blocking.** Findings 14, 28, 29, and 32 group several small items.
- **No exploitable vulnerability or data leak was found.** Security basics are sound (see "Checked and fine"). One crash-on-launch path exists for a corrupt settings file (finding 3). No other Important finding is a crash.
- **Status:** the findings were open when this report was written. They are now addressed in pull request [#68](https://github.com/alex-amenos/Simple-Radio/pull/68), one commit per finding; the PR description lists what is only partly done. Findings 24 and 26 ended differently from the fix proposed here, and finding 3 was reworked (see the **Outcome** notes under each). The text of each finding below is kept as written on 2026-12-10.
- **Top findings:**
  1. Unselected bottom-bar and rail tabs are drawn in `primaryContainer`: 2.27:1 (light) and 1.85:1 (dark) against the surface. A clear accessibility failure (finding 1).
  2. The settings DataStore has no corruption handler. A corrupt file, or a legacy encrypted file that can no longer be decrypted, would crash the app at every launch until the user clears its data (finding 3).
  3. `okhttp-profiler` and `logging-interceptor` are bundled into release builds although no source file uses them (finding 2).
  4. `:feature:search` depends on two other features, against a written rule (finding 4).
  5. The player screen ignores the side-layout rule and applies no insets beyond the status bar (findings 5 and 10).
  6. The "open player" intent is re-handled after Activity recreation (finding 6).
- **One judgment call:** `:feature:search` depending on other features was rated Blocking in the first pass and Important in the second, because `AGENTS.md` says features "generally" should not depend on each other and nothing breaks today. It is listed as Important here. You may decide it is an accepted exception.

## How this was produced

- **Two independent passes, now merged:**
  - **Pass 1 (2026-12-09, at `9bb66df`):** the `android-pr-reviewer` agent from [android-review-plugin](https://github.com/alex-amenos/android-review-plugin) 0.4.0. It ran the architecture, Compose UI, and performance and memory reviews and merged them. Each of its findings was re-checked against the cited lines afterwards.
  - **Pass 2 (2026-12-09, re-run 2026-12-10 at `d004622`):** the `droidlens-reviewer` agent, written without reading pass 1, covering architecture, Compose UI, performance and memory, and security. The re-run re-read every production file and every cited line. It added findings 3, 26 to 31 and extended several others.
  - Findings found by both passes are listed once. Where pass 1 and pass 2 differed, the difference is stated in the finding.
- **Scope:** all modules (`:app`, `:feature:*`, `:shared:*`): every production Kotlin file under `src/main`, the manifests, Gradle build files, version catalog, `lint.xml`, proguard files, the data-extraction rules, and the CI workflows. Tests, generated code, and screenshots were not reviewed.
- **Rules applied:** the project's `AGENTS.md` (MVI, Arrow `Either`, Koin, internal-by-default, no feature-to-feature dependencies, adaptive layout rule) and the ADRs in `docs/adr`. Formatting that ktlint and Android Lint already catch is not repeated.
- **Verification:** nothing was built, run, linted, or profiled. **Confirmed** means the whole problem is visible in the cited lines. **Likely** means it depends on runtime, device, or library behavior that reading the code cannot show. Library behavior claims (Media3, Coil, Radio Browser, Android notifications) come from memory and were not checked against current docs. Unused-dependency and dead-code claims come from text search, not from a build.
- **Severity:** Important means likely to cause trouble or breaks a written rule. Suggestion means an improvement.

## Findings (ranked)

### Important

#### 1. Unselected tabs have very low contrast
**Confirmed** (colour values), ratios computed by script · `feature/home/.../ui/composable/HomeScreen.kt:155`, `:157`, `:165`, `:167`; colours in `shared/core/.../ui/theme/Color.kt:10`, `:41`

`unselectedIconColor` and `unselectedTextColor` are `MaterialTheme.colorScheme.primaryContainer` for both the bar and the rail. Light: `#7FB5A3` on `#FBFDF8` is 2.27:1. Dark: `#005235` on `#191C1A` is 1.85:1. WCAG asks for 4.5:1 for the label text and 3:1 for the icons. In dark theme the unselected tabs are close to invisible. The bar's own container colour differs a little from the surface, so check the exact number with a contrast tool.

**Fix:** use `onSurfaceVariant` for unselected icon and text, and keep `primary` for the selected state. Add a screenshot test for both themes.

#### 2. Debug and profiling libraries ship in release builds
**Confirmed** · `shared/api/build.gradle:9`, `gradle/libs.versions.toml:201-206`

`implementation libs.bundles.retrofit` includes `okhttp`, `okhttp-logging-interceptor`, `okhttp-profiler`, `retrofit`, and the serialization converter. A search of all Kotlin and Gradle files found no use of `HttpLoggingInterceptor` or the OkHttp profiler. The project already splits Chucker properly (`debugImplementation libs.chucker`, `releaseImplementation libs.chucker.release`), so these two look like leftovers. The profiler is a debugging tool and does not belong in a release APK. The `-keep class com.alxnophis.simpleradio.api.** { *; }` and `-keep class arrow.core.** { *; }` rules in `shared/api/proguard-rules.pro`, and `-keep class com.alxnophis.simpleradio.storage.** { *; }` in `shared/storage/proguard-rules.pro`, also stop R8 from shrinking those packages. Library modules ship these as consumer rules, so they apply to the app build.

**Fix:** remove both artifacts from the bundle, or move the profiler to `debugImplementation` if you want it. Narrow the keep rules to the model classes that need them.

#### 3. Settings DataStore has no corruption handler, so a bad file crashes the app at launch
**Confirmed** (no handler in the code), **Likely** (trigger) · `feature/settings/.../data/repository/SettingsRepositoryImpl.kt:24-43`, `:51-52`; `data/model/SettingsPreferences.kt:61-84`; `feature/root/.../viewmodel/RootViewModel.kt:19-32`; `feature/settings/.../viewmodel/SettingsViewModel.kt:21-36`

`SettingsPreferencesSerializer.readFrom` throws `CorruptionException` when the file is neither valid JSON nor decryptable legacy data (`SettingsPreferences.kt:81-83`). The `dataStore(fileName, serializer, produceMigrations)` delegate sets no `corruptionHandler`, and `getSettingsFlow()` has no `.catch`. `RootViewModel` collects that flow with `SharingStarted.Eagerly` inside `viewModelScope`, which has no exception handler, so the exception reaches the uncaught-exception handler and the app crashes at startup. The same file is read again on the next launch, so the crash repeats until the user clears app data. The most likely trigger is the legacy path: an upgrade from an older build that stored encrypted settings, where the Keystore entry is gone. `Crypto.getKey()` then creates a new key and `decrypt` fails (see finding 24). The app is at `1.0.0-beta04` and backup is disabled, so how many installs still hold legacy data is not known. For comparison, `StorageModule.kt:19-28` shows the favorites-sort store handled correctly.

**Fix:** pass `corruptionHandler = ReplaceFileCorruptionHandler { SettingsPreferences.default }` to `dataStore(...)`, and add `.catch` for `IOException` in `getSettingsFlow()` as `FavoritesSortPreferencesRepositoryImpl.kt:23-27` does. Add a test that feeds the serializer garbage bytes.

**Outcome:** fixed with the corruption handler. The legacy decrypt path this finding mentions was later removed altogether (finding 24), and the settings file is now encrypted JSON that any unreadable content resets to the defaults, see [ADR 0005](../adr/0005-encrypted-preferences.md).

#### 4. `:feature:search` depends on two other feature modules
**Confirmed** · `feature/search/build.gradle:9-10`, `SearchModule.kt:19`, `SearchViewModel.kt:14`, `:41`, `:52-62`

`AGENTS.md` says feature modules should generally not depend on other features, and the rest of the codebase follows it: `HomeFeature.kt:12` says so explicitly, and `:feature:settings` avoids a country-selector dependency by taking a `Pair<String?, String?>` at `SettingsNavGraph.kt:14`.

`:feature:search` uses `:feature:settings` only for `SettingsRepository`, and `:feature:country-selector` only for the `Country` type through a typealias (`search/data/model/Country.kt:3`, also `SearchContract.kt:9`, `SearchRequest.kt:4`, `SearchScreen.kt:111`). `SearchModule.kt:19` passes `getOrNull()` for the repository and `SearchViewModel.kt:41` makes it nullable, so if the settings DI module were missing, the default-country feature would turn off silently instead of failing. `SearchViewModel` also reads settings once in `init` with `firstOrNull()`, so a default country changed in Settings later is never applied to a live Search screen.

**Fix:** move `Country` and a small default-country read interface to `:shared:core` or `:shared:storage` and have both features depend on that, or let `:feature:root` pass the default country into Search the way it already passes country results. Then drop the two `project()` lines and make the ViewModel dependency non-null.

#### 5. Player screen uses its own orientation check
**Confirmed** · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:117`

`AGENTS.md` says to use `rememberShouldUseSideLayout()` and not to compare orientation directly. `val isLandscape = maxWidth > maxHeight` is half of that rule, so a tablet in portrait (width of 600dp or more) gets the phone layout while Home and Search (`HomeScreen.kt:73`, `SearchScreen.kt:87`) show the rail and two-pane layout.

**Fix:** `val useSideLayout = rememberShouldUseSideLayout()` and branch on it. Keep `maxHeight` only for the icon size.

#### 6. The "open player" intent may be handled again after Activity recreation
**Likely** · `feature/root/.../ui/RootActivity.kt:43`, `:81-88`; `feature/root/src/main/AndroidManifest.xml:6`

`handleIntent(intent)` runs on every `onCreate`, and `getIntent()` survives recreation. The Activity is `singleInstance` and its `configChanges` omit `uiMode`, `locale`, and `fontScale`. After the user opens the app from the media notification, goes back to Home, and then changes the theme (`SettingsRepositoryImpl.kt:73` calls `AppNightModeManager.apply`, which recreates the Activity on API 31+) or the system font size, the player screen may be pushed again. Depends on runtime Activity behavior that was not run.

**Fix:** handle the intent only when `savedInstanceState == null`, or replace it with `setIntent(Intent())` once handled.

#### 7. Favorites: 36dp remove control, and the confirm overlay has no semantics
**Confirmed** · `feature/favorites/.../ui/composable/FavoritesScreen.kt:216-232`, `:235-260`

The delete control is a `Box` with `.clickable(...).size(36.dp)` and an 18dp icon. That is below the 48dp minimum and has no `Role.Button`. It sits on a card that also starts playback, so a miss can play the station. The confirmation overlay (the `AnimatedVisibility` block) has a full-card `clickable` with `indication = null` and no role or label, so TalkBack users get a silent, invisible dismiss target covering the card, and the "Remove" prompt is not announced when it appears.

**Fix:** `IconButton` (48dp target) for the delete control; give the overlay `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` or move the confirmation to an `AlertDialog`.

#### 8. Several places write the status-bar icon colour
**Likely** · `shared/core/.../ui/theme/Theme.kt:25`, `feature/root/.../ui/composable/OfflineIndicator.kt:46-69`, `HomeScreen.kt:74`, `SettingsScreen.kt:45`

`AppTheme` sets `isAppearanceLightStatusBars = !darkTheme` in a `SideEffect`. `HomeScreen` and `SettingsScreen` wrap themselves in `AppTheme` again below `RootActivity`'s, so those writes can run after `OfflineIndicator`'s "force light icons while offline" writes. In light theme, when offline at launch or after `HomeScreen` recomposes, the icons may be reset to dark on the dark-green banner. The extra `SideEffect` at `OfflineIndicator.kt:64-69` looks like an earlier patch for this. The ordering depends on runtime composition order.

**Fix:** one owner of status-bar appearance, for example `RootActivity` computing it from `isDarkTheme && isOnline`, and remove the nested `AppTheme {}` wrappers in `HomeScreen` and `SettingsScreen`, since the other screens do not have them.

#### 9. "Live" chip animation recomposes every frame, in every state
**Confirmed** · `RadioPlayerScreen.kt:332-338`

`pulseAlpha` is read while composing (`val dotAlpha = if (status == Playing) pulseAlpha else 1f`), so while a station plays the chip recomposes every frame for as long as the screen is open. It is wider than that: `rememberInfiniteTransition` is created unconditionally, and `pulseAlpha` is read in composition even when `status` is `Paused` or `Buffering` (the value is just ignored), so the chip recomposes every frame in all three states. For a radio app that stays open for hours that is constant CPU and battery cost for an 8dp dot. A benchmark would give the number; the read location is the cause.

**Fix:** read the animated value in a layer lambda, for example `Modifier.graphicsLayer { alpha = if (playing) pulseAlpha else 1f }`, and create the infinite transition only while `Playing`.

#### 10. Player screen applies only status-bar insets, and has no wake mode
**Likely** · `RadioPlayerScreen.kt:111-173` (`statusBarsPadding()` at `:140`, `:151`, `:157`, `:185`, `:213`); `playback/PlaybackService.kt:42-48`; `playback/RadioSleepTimer.kt:27-33`

- **Insets:** every other screen uses `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` according to `AGENTS.md`, but this one only uses `statusBarsPadding()` with the app drawing edge to edge. Nothing above it consumes or applies the navigation-bar or display-cutout insets (`RootActivity.kt:53-76` consumes the top inset only). In landscape, with a side navigation bar or a camera cutout, the back button and controls could sit under them. **Fix:** `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` on the root layout, or wrap the screen in a `Scaffold` like its siblings.
- **Wake mode:** this is a streaming radio app that plays with the screen off. Neither `setWakeMode(C.WAKE_MODE_NETWORK)` nor the `WAKE_LOCK` permission appears anywhere in the project (a search of all Kotlin and XML files found none). Without a wake mode, the CPU or Wi-Fi may sleep during background playback on some devices and cause dropouts. **Fix:** `.setWakeMode(C.WAKE_MODE_NETWORK)` on the builder and `<uses-permission android:name="android.permission.WAKE_LOCK" />` in the radio-player manifest.
- **Sleep timer:** it loops with `delay` (an uptime-based clock) but compares against `SystemClock.elapsedRealtime()`. It stays correct when the loop wakes, but with the screen off and no wake mode the timer can fire late.

None of this was run on a device. Test background playback and the sleep timer with the screen off before adding the wake lock.

### Suggestions

#### 11. The media controller is never released, and Retry cannot reconnect
**Likely** · `RadioPlayerController.kt:39-91`, `:116-123`, `:132-138`; `RadioPlayer.kt:30`

`RadioPlayer.release()` has no caller in production code, so the `MediaController` stays bound to `PlaybackService` for the life of the process (it is a Koin `single`). If the first connection fails, `connect()` sets `connected = false` but leaves the old `scope` running, and the next `connect()` overwrites it without cancelling, which leaks the scope. `retry()` goes through `withController`, which awaits the deferred that was completed exceptionally, so Retry from the player screen can only report the error again. Only a new `RadioPlayback.play(...)` from Search or Favorites reconnects.

**Fix:** release on a clear signal, such as when playback stops and nothing is observing, and have `withController` call `connect()` when `!connected` after cancelling the old scope.

#### 12. Lint errors never fail CI
**Likely** · `buildSystem/gradle/common-android-base.gradle:72`, `common-app-base.gradle:46`; `.github/workflows/android_ci.yml`, `android_build.yml:36`

`lint.xml` sets nine structured-coroutines rules to `severity="error"` and `AGENTS.md` lists `lintDebug` as CI validation, but `abortOnError = false` and `checkReleaseBuilds = false` mean no lint rule can block either workflow. `android_ci.yml` only runs lint and uploads the reports. `android_build.yml` does run `app:assembleRelease`, so R8 is exercised on release builds. `BaseApp.kt:58` (`CoroutineScope(SupervisorJob() + ioDispatcher).launch`) looks like the pattern `InlineCoroutineScope` targets with no suppression, while `CoreModule.kt:15` and `PlaybackService.kt:31` do suppress it. Branch protection and how the team reads the reports were not visible.

**Fix:** set `abortOnError = true`, or add a lint baseline so existing errors are suppressed or fixed and new ones fail the build.

#### 13. The settings data model carries UI string resources and a triplicated enum
**Confirmed** · `feature/settings/.../data/model/SettingsPreferences.kt:24-31`, `.../ui/contract/SettingsContract.kt:52-66`

`ThemeOptions(@StringRes val label)` puts `R.string` in the data layer, and `ThemeOptions.label` is never read: the UI uses `Theme.label` (`SettingsThemeItem.kt:51`, `:67`). The same three-value enum then exists as `ThemeOptions`, `Theme`, and `AppNightMode`, with a mapper between each pair.

**Fix:** remove `label` from `ThemeOptions`. Optionally let the UI use `ThemeOptions` directly and keep only the label mapping in the settings UI.

#### 14. Public types used only inside their own module, and a transport type leaking out of the data layer
**Confirmed** · `shared/api/.../radiobrowser/RadioBrowserRetrofitFactory.kt:18`, `shared/api/.../interceptor/CountryCacheInterceptor.kt:6`, `feature/search/.../ui/model/SearchStationUiModel.kt:7`, `feature/settings/.../data/model/SettingsPreferencesError.kt:3`, `feature/radio-player/.../ui/composable/RadioPlayerBarTags.kt:3`; `feature/country-selector/.../data/repository/CountrySelectorRepository.kt:7-8`

`AGENTS.md` defaults to `internal`. A search of all modules found each of the first five used only inside its own module. `NetworkStatusInterceptor` in the same package is already `internal`. `CountrySelectorRepository` is a public interface, which `AGENTS.md` allows, but it returns arrow-retrofit's `CallError`, so a transport type leaks out of the data layer. Search maps to its own `SearchError` instead.

**Fix:** mark these `internal`, and map country-selector failures to a small domain error like Search does.

#### 15. Favorites grid: `SubcomposeAsyncImage` per item, and mapping plus sorting on the main thread
**Confirmed** (code), **Likely** (impact) · `FavoritesScreen.kt:167`; `FavoritesViewModel.kt:24-30`; `domain/usecase/ObserveFavoriteStationsUseCase.kt:15`; `domain/sort/FavoritesSort.kt:14-15`; `FavoriteStationsRepositoryImpl.kt:12`

`SubcomposeAsyncImage` subcomposes each cell, which Coil's docs warn is costly in lazy layouts. A plain `AsyncImage` with `placeholder` and `error` painters would be cheaper. `CoreStationIcon` already uses `AsyncImage`. Separately, the Room flow's `.map { toModel() }`, the sort, and a `lowercase()` allocation per comparison run in the collector's context, which is `viewModelScope` (main). Fine for a few dozen favorites, but it grows with the list.

**Fix:** `flowOn(Dispatchers.Default)` on the combined flow, and precompute `Collator` sort keys once per item.

#### 16. The station model carries about 30 API fields everywhere
**Confirmed** · `shared/storage/.../model/FavoriteStation.kt:3-35`, `data/FavoriteStationEntity.kt:8-41`, `search/data/mapper/SearchMappers.kt:11-42`

Every search result (up to 100 per request) is mapped into a 30-field `FavoriteStation`, and the whole thing is written to Room when favorited. Fields such as `geoLat`, `clickTrend`, `lastLocalCheckTime`, and `hasExtendedInfo` are never read by any screen. That costs memory in `SearchUiState` and disk in `storage.db`, and any future column change needs a migration (the database is at version 1 with `exportSchema = true`, which is good).

**Fix:** keep only the fields the UI or player reads, and add the rest later with a migration if needed.

#### 17. One hardcoded Radio Browser mirror
**Likely** · `shared/api/.../RadioBrowserRetrofitFactory.kt:64`

`BASE_URL = "https://de1.api.radio-browser.info/"`. As I recall, the Radio Browser docs ask clients to discover servers (DNS lookup of `all.api.radio-browser.info`) and spread load, because individual mirrors go down. I did not re-check the docs. With a single host, one mirror outage makes Search and the country list fail for everyone.

**Fix:** resolve the server list at startup, or at least fall back to a second host on `IOError`.

#### 18. Exported browsable deep link that nothing handles
**Confirmed** · Security, low · `feature/root/src/main/AndroidManifest.xml:15-24`, `RootActivity.kt:87`

The Activity declares an `ACTION_VIEW` + `BROWSABLE` filter for `app://simpleradio`, but `handleIntent` only checks for `ACTION_OPEN_PLAYER` and ignores the URI. A web page or another app can launch the app through that scheme and nothing useful happens. It is not exploitable today, but it is exposed surface with no purpose. Any app can also send `ACTION_OPEN_PLAYER` to the exported Activity, which only opens the player screen (harmless).

**Fix:** remove the filter unless a feature needs it, or implement and validate it.

#### 19. `PlaybackService` is not exported
**Likely** · `feature/radio-player/src/main/AndroidManifest.xml:9-16`

The service has `exported="false"` while also declaring the `MediaSessionService` intent filter. In-process controllers and the media notification work, but I believe external controllers (Android Auto, Assistant, and a headset button that restarts a dead process) need the service to be reachable. I did not verify this against current Media3 docs.

**Fix:** if the app does not intend to support external controllers, remove the unused intent filter. If it does, test headset-button resume after the process is killed.

#### 20. Country-selection results live in non-saveable state
**Confirmed** · `feature/root/.../ui/navigation/Navigation.kt:60-63`, `FavoritesScreen.kt:78`

`searchCountryResult`, `hasNewSearchCountry`, `settingsCountryResult`, and `hasNewSettingsCountry` use `remember`, while the back stack is restorable (`rememberNavBackStack`, `@Serializable` routes). After recreation or process death the selected country can be lost, or a pending "new selection" flag can be dropped before the receiving screen consumes it. The "Boolean flag plus value" handshake is also easy to get wrong, and the settings result is an untyped `Pair<String?, String?>`. The same applies to `stationIdToConfirm` in Favorites (`rememberSaveable` would fix it).

**Fix:** return results through a Navigation 3 result mechanism or an event channel held in a ViewModel.

#### 21. Search country field is a disabled text field inside a clickable box
**Confirmed** · `search/.../ui/composable/SearchScreen.kt:219-249`

TalkBack reads this as a disabled edit field, with no button role and no hint that it opens a selector. The Settings country item (`SettingsCountryItem.kt:26-30`) uses `clickable` with an `onClickLabel` and plain `Text`, so it does not have this problem, though it also has no `Role`.

**Fix:** give the `Box` `role = Role.Button` and an `onClickLabel`, merge descendants, and set `clearAndSetSemantics` for the inner field.

#### 22. Error and buffering states are not announced, and the mini player shows no error
**Confirmed** · `RadioPlayerScreen.kt:144-161`, `:364-395`, `:463-468`; `RadioPlayerBar.kt:143-148`

`ErrorBanner` appears without a live region, so TalkBack users will not hear it. In the mini player, `Error` is rendered as a normal play button (`isPlaying` false), so a failed stream looks like a paused one, and tapping it silently retries via `TogglePlayPause`. While buffering, the 108dp play/pause button is still clickable but shows only a spinner with no label for TalkBack.

**Fix:** `liveRegion = Polite` on the banner, an error icon or label in the mini player, and a content description on the buffering state.

#### 23. Offline banner and request gating disagree
**Likely** · `shared/core/.../connectivity/ConnectivityNetworkMonitor.kt:45-47`, `shared/api/.../interceptor/NetworkStatusInterceptor.kt:71-81`

The monitor requires `NET_CAPABILITY_VALIDATED` (ADR 0003 says this is deliberate) and the interceptor does not (its Javadoc says that is intentional for VPN kill switches). On a captive portal or an unvalidated Wi-Fi the banner says offline while requests are still attempted and then time out.

**Fix:** pick one definition, or document the difference in the banner copy.

#### 24. Legacy AES/CBC decryption path stays in the app
**Confirmed** · Security, low · `shared/core/.../crypto/Crypto.kt:16-17`, `feature/settings/.../data/model/SettingsPreferences.kt:59`, `:72-84`

`Crypto` is only used to read old encrypted settings. AES/CBC with PKCS7 has no integrity check, and the key is created on first use. The data is only a theme and a country, so the risk is low. But the dead path adds Keystore access on a decode failure and a catch-all that turns any read error into a `CorruptionException`, which is what makes finding 3 a crash.

**Fix:** set a version after which the migration is removed, and delete `Crypto` then. Until then, handle the failure as described in finding 3.

**Outcome:** the first release is not out yet, so there is nothing to migrate. `Crypto`, its `APP_CRYPTO_KEY_ALIAS` build field, the decrypt fallback in the serializer and the DataStore migration were deleted. Preferences are now written encrypted from the start with Tink AES-256-GCM, see [ADR 0005](../adr/0005-encrypted-preferences.md).

#### 25. Navigation-bar icon colour is not tied to the in-app theme on API 26-30
**Likely** · `Theme.kt:25`, `RootActivity.kt:41`, `shared/core/.../ui/theme/AppNightMode.kt:42-46`

`RootActivity` is a `ComponentActivity`. Below API 31 the night mode is applied with `AppCompatDelegate`, which only affects `AppCompatActivity`, and `AppTheme` only sets the status-bar appearance. If the user forces Light while the system is Dark (or the reverse), `enableEdgeToEdge()` styles the navigation bar from the system setting, so three-button navigation icons can be unreadable. Not run on a device.

**Fix:** also set `isAppearanceLightNavigationBars` in the single owner proposed in finding 8.

#### 26. `POST_NOTIFICATIONS` is declared but never requested, and lives in the wrong module
**Confirmed** (code), **Likely** (impact) · `shared/api/src/main/AndroidManifest.xml:6`; no `requestPermission` or `rememberLauncherForActivityResult` anywhere in the repository

On Android 13+ the permission needs a runtime grant. Nothing asks for it, so the user would have to enable notifications in system settings. Playback keeps working in the foreground service, but from memory I believe the Media3 notification and its lock-screen controls can be hidden when the permission is denied. I did not verify this against current Android or Media3 docs. The manifest entry also sits in `:shared:api`, a networking module that never posts a notification; it belongs in `:feature:radio-player`.

**Fix:** ask for the permission when the user first starts playback (with a short rationale), and move the entry. Test on an API 33+ device with the permission denied.

**Outcome:** the prompt was added and then reverted. Android 13 exempts notifications that belong to a media session from the runtime permission, and the test this finding asks for showed it: with the permission denied on an API 34 emulator, playback runs and the media controls show in the quick-settings media card. The lock screen and Android Auto were not checked. The finding's claim about hidden controls came from memory and was wrong. The manifest entry is back in `:shared:api`.

#### 27. Startup work: the player service and ExoPlayer are created on every launch, and there is no baseline profile
**Confirmed** (code), **Likely** (cost) · `feature/radio-player/.../viewmodel/RadioPlayerBarViewModel.kt:19-21`, `playback/PlaybackService.kt:34-59`, `shared/core/.../application/BaseApp.kt:26-32`, `shared/core/.../ui/theme/AppNightMode.kt:28-36`

`RadioPlayerBarViewModel` calls `player.connect()` in `init`. The mini-player ViewModel is created as soon as `Home` composes, so every launch binds `PlaybackService`, builds an `ExoPlayer` and a `MediaSession` on the main thread, even if the user never presses play. `BaseApp.onCreate` also reads SharedPreferences synchronously through `AppNightModeManager.applySaved`, before `initStrictMode()` runs, so StrictMode would not flag it. The repository has no `profileinstaller` dependency and no Macrobenchmark or baseline-profile module (text search of all Gradle files), so there are no startup numbers to say how much this costs.

**Fix:** connect on the first `play(...)` or when a saved session exists; move the theme read behind the splash or into the DataStore flow that already exists; add a baseline profile and one startup benchmark before tuning further.

#### 28. Module and dependency hygiene
**Confirmed** (text search, no build) · `shared/core/build.gradle:11` with `shared/core/.../di/CoreModules.kt:6-10`; `feature/radio-player/build.gradle:9`, `:13`; `buildSystem/gradle/common-android-feature.gradle`; `gradle/libs.versions.toml`

- `:shared:core` (theme, base classes, UI helpers) depends on `:shared:api` only so that `CoreModules.kt` can list `apiModule`. That ties the UI foundation to the networking module. Listing `apiModule` in `:feature:root` or `:app` would remove the edge.
- `:feature:radio-player` depends on `:shared:api` and `libs.retrofit`, but no file in the module imports from either.
- Every feature module and `:shared:core` use `androidx.lifecycle:lifecycle-extensions:2.2.0` and `lifecycle-common-java8`. As I recall, both artifacts are deprecated, and the first one has had no updates since 2.2.0. No source file uses them (no `ViewModelProviders`).
- `constraintlayout-compose` is in the `androidx-compose` bundle, so every Compose module pulls it in, but no Kotlin file uses `ConstraintLayout`.
- Catalog entries with no reference in any build file: `google-maps-compose`, `androidx-paging-*`, `androidx-work`, `koin-android-work-manager`, `androidx-room-testing`. Dependabot still opens updates for them.
- Coil is `2.7.0` (`io.coil-kt:coil-compose`). From memory Coil 3 is the current major line; I did not check release notes. Also OkHttp 5.x is on the classpath next to Coil 2, which was built against OkHttp 4. Not seen failing, only worth a look at the next upgrade.

#### 29. Dead code and template leftovers
**Confirmed** (text search) · `shared/core/...` and `shared/kotlin/...`

No caller outside their own files and previews was found for: `CoreButtonMajor`, `CoreButtonMinor`, `CoreTopBar`, `CoreErrorDialog`, `CoreLoadingDialog`, `shimmerBrush`/`ShimmerColors`, `String.isValidUrl` (`StringExtensions.kt:6`), `Context.showNotification` and `appPendingIntent` (`ContextExtensions.kt:33`, `:63`), `hasPermission`, `doNothing`, `immutableListParceler`, `BaseDateFormatter` and `BaseRandomProvider` (only registered in `CoreModule.kt:18-19`), the `applicationScope` Koin definition (`CoreModule.kt:23`), and `Crypto.encrypt`. `CoreTags.kt:17-26` still has "Posts" and "Movies" tags from a template, and constants are duplicated in `shared/kotlin/.../Constants.kt` and `core/base/constants/BaseConstants.kt`. `buildSystem/gradle/common-app-signing.gradle` is applied by no module and refers to `ALX_*` properties that no `gradle.properties` file defines (CI signs after the build with a separate action). Dead code is harmless at runtime, but it widens the public API of `:shared:core` and lets old patterns look current.

**Fix:** delete what has no caller, or keep it behind a `@Suppress("unused")` comment that says why.

#### 30. CI: third-party actions that see secrets are pinned to mutable tags
**Confirmed** · Security, low · `.github/workflows/android_build.yml:18`, `:39-46`, `android_ci.yml:18`, `claude_review.yml:28`, `trivy_scan.yml:19`

`android_build.yml` runs on every pull request and passes the signing key and passwords to `ilharp/sign-android-release@v2`. Secrets are not given to fork PRs, but they are available to any same-repo branch, and the action is referenced by tag, not by commit SHA. `n1hility/cancel-previous-runs@v3` gets the `GITHUB_TOKEN` with `actions: write`. Checkout versions differ (`@v7`, `@v4`). Good: `claude_review.yml` only reacts to a comment from the repository owner and limits its tools to read and comment commands.

**Fix:** pin third-party actions to full commit SHAs (Dependabot can keep them current), and consider signing only on pushes to `main`/`develop`, not on pull requests.

#### 31. Search: the first request ignores the default country, and error types are dropped
**Likely** · `SearchViewModel.kt:44-64`, `:66-93`, `:121-123`; `SearchStationsRepositoryImpl.kt:35-40`; `feature/search/src/main/res/values/strings.xml:8`

On first launch the ViewModel starts the search with no country straight away, then `init` reads settings and sets the default country, which restarts the search through `flatMapLatest`. If the DataStore read finishes after the first subscriber appears, the user sees a worldwide top-100 request go out and be cancelled, and may see a brief flash of unfiltered results. This is a timing guess I did not run. The repository maps errors to `SearchError.NetworkUnavailable` or `ServerError`, but the ViewModel discards the value (`fold({ SearchResults(SearchStatus.Error) }, ...)`), so the screen shows "Check your connection" for server errors too.

**Fix:** combine the settings flow into the request pipeline so the first search waits for the default country, and carry the error type into `SearchUiState` if the copy should differ.

#### 32. Minor items
**Confirmed** unless noted

- `HomeScreen.kt:80`: `HomeTab.entries.associateWith { stringResource(...) }` is rebuilt every recomposition (cheap, but avoidable with `remember`).
- `ConsumeInsetsOutsideBounds.kt:63-73` writes state from `onGloballyPositioned`, so the first frame is laid out with zero consumed insets and then corrected (the KDoc already says so). Check for a one-frame jump in rail mode.
- `BaseApp.kt:63-70` creates an `IMPORTANCE_HIGH` default channel that no code posts to (`showNotification` has no callers), and the Media3 notification uses its own channel.
- `RadioPlayerScreen.kt:585`: `listOf(15, 30, 60)` is allocated on each sheet composition; hoist it to a constant.
- `CountrySelectorViewModel.kt:49-63`: `Retry` does not cancel an in-flight `loadCountries()`, so two loads can race. Sorting uses `lowercase()` (`CountrySelectorRepositoryImpl.kt:19`) where Favorites uses a `Collator`, so accented names sort differently between the two screens. State is updated at `:65-69` with a plain `MutableStateFlow` and `copy` while the state class is `@optics`; `AGENTS.md` prefers Optics `updateCopy`, or `BaseViewModel` / `stateIn`.
- `SearchViewModel.kt:89-93` uses `SharingStarted.Lazily`, so upstream collection never stops while the ViewModel lives, unlike the other ViewModels that use `WhileSubscribed(5_000)`.
- `FavoritesScreen.kt:202` builds `"$it kbps"` in code on every recomposition, while Search localizes the same text (`SearchScreen.kt:397`, `search_bitrate_kbps`, `rememberTechnicalInfo`).
- `RadioStationMediaItemMapper.kt:8` sets the artist of every station to the fixed string `"Radio Browser"`, which the media notification and lock screen then show. It is not localized and says nothing about the station. The country or codec would be more useful.
- `BaseViewModel.kt:71` and `:84` call `Timber.d("... $state")`. The string, including `toString()` of the whole state, is built in release builds too, because Timber is not planted there. Only `HomeViewModel` uses `BaseViewModel` today and its state is tiny, so the impact is nil now, but it becomes costly if a ViewModel with a large state adopts the class. Use the lambda or guard with `BuildConfig.DEBUG`.
- `ContextExtensions.kt:27` uses `e.printStackTrace()` instead of Timber.
- `SettingsRepositoryImpl.kt:51-52`: `getSettingsFlow()` calls `AppNightModeManager.save` (SharedPreferences) on every emission for every collector (Root, Search, and Settings ViewModels), and `updateThemeOption` saves again at `:72`. `apply()` makes this cheap.
- `AGENTS.md` convention (not enforced by ktlint): multi-call modifier chains kept inline at `CountrySelectorScreen.kt:128`, `FavoritesScreen.kt:87`, `:103`, `:268`, `SettingsFavoritesSortSection.kt:68` (not re-verified); `RadioPlayerBar.kt:36` puts an `org.koin` import before the project imports (confirmed).

## Checked and fine

- **Network:** only `https://` stream and favicon URLs are accepted (`SearchMappers.kt:10`, `:15`), which avoids cleartext traffic. Timeouts are set. The HTTP cache is in `cacheDir`. No custom `TrustManager` or `HostnameVerifier`, and no `usesCleartextTraffic` or WebView in the repository.
- **Backup:** `allowBackup="false"` and `data_extraction_rules.xml` excludes every domain from cloud backup and device transfer.
- **Build:** release has `debuggable = false`, `minifyEnabled = true`, and `shrinkResources = true`. Chucker uses the no-op artifact in release. Timber is planted only in debug builds.
- **Components:** `PlaybackService` is not exported. Foreground-service permissions and type are declared. Both `PendingIntent`s use `FLAG_IMMUTABLE`.
- **Secrets:** no keystore, `.env`, or `google-services` file names are tracked, and signing values come from CI secrets. File contents were not scanned for secrets.
- **Storage:** Room has an exported schema and no destructive fallback. The favorites-sort DataStore has a corruption handler (`StorageModule.kt:19-28`). The settings DataStore does not (finding 3).
- **Compose and flows:** lazy lists (Search, Favorites, CountrySelector) use stable keys, and Search sets `contentType`. All screens collect with `collectAsStateWithLifecycle`. The network callback is unregistered in `awaitClose`. Strong skipping is enabled (`common-android-compose.gradle`, Kotlin 2.4.20), so stability was not flagged.
- **Coroutines and threads:** no `GlobalScope`, `runBlocking`, or `android.util.Log` calls in production code. The service and controller scopes are cancelled where they are owned. DataStore and Room calls go through suspend APIs.
- **Visibility:** ViewModels, use cases, and repository implementations are `internal`.
- **Translations:** every module's `values/strings.xml` has the same string, plural, and array names in `values-es` and `values-ca` (names compared by script; the translated text was not read).

## Limits

- Two reading passes by two agents. Nothing was built, run, linted, profiled, or tried on a device, so every runtime claim is marked Likely. Gradle, ktlint, and lint were not run.
- Line numbers were read at `d004622`, whose production code is identical to `9bb66df`. Findings are "open" in the sense that the cited code is still as described, not that a test was re-run.
- Contrast ratios in finding 1 were computed by script from the hex values.
- Claims about Radio Browser (17), Media3 export and notification behavior (19, 26), Coil and library versions (15, 28), and deprecated artifacts (28) come from memory and were not checked against current documentation.
- Unused-code and unused-dependency claims (28, 29) come from text search; reflection, XML references, and generated code were not searched.
- Branch protection and how CI reports are read were not visible. How many installs still hold legacy encrypted settings (finding 3) is not known.
- This is a starting point for triage, not a decision about what to merge.
