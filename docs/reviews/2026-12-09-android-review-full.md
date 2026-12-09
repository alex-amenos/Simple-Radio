# Android code review: full independent pass (updated 2026-12-10)

An independent whole-project review of Simple Radio on branch `docs/android-review-findings`. This version re-reviews the code at `d004622`. That commit and `726ac30` only add docs on top of `9bb66df`, so the production code is byte-identical to the code the 2026-12-09 version of this report read. The review covers architecture, Compose UI, performance and memory, and security. It was written without editing `docs/reviews/2026-12-09-android-review.md` (the "existing report"), so the two reports can be compared. Nothing in the code was changed and nothing was committed.

## Changelog since the 2026-12-09 version

- **Fixed: 0.** `git diff --stat 9bb66df HEAD -- . ':!docs'` is empty: no source, Gradle, manifest, or CI file changed since the last version. Every cited line was re-read at the current revision.
- **Still open: 23 of 23.** Line numbers are unchanged. Four of them were extended with details found in this pass (findings 2, 9, 15, and the minor group 23). No finding changed severity.
- **New: 7** (findings 24 to 30): 1 Important and 6 Suggestions. IDs are stable across versions, so new findings continue from 24 and sit in their severity section.
- **Correction to the previous version:** "Checked and fine" said "DataStore has corruption handling". That is true only for the favorites-sort store. The settings store has none (finding 24). The line below was corrected.
- **Totals now:** 30 findings: 10 Important, 20 Suggestions. No Blocking finding.

### Status of the previous findings

| # | Finding | Status |
|---|---|---|
| 1 | Unselected tabs have very low contrast | Open (ratios re-computed: 2.27:1 light, 1.85:1 dark) |
| 2 | Debug and profiling libraries ship in release builds | Open, extended (storage keep rule) |
| 3 | `:feature:search` depends on two other features | Open |
| 4 | Player screen uses its own orientation check | Open |
| 5 | "Open player" intent handled again after recreation | Open |
| 6 | Favorites: 36dp remove control, overlay without semantics | Open |
| 7 | Several places write the status-bar icon colour | Open |
| 8 | "Live" chip animation runs in every state | Open |
| 9 | Player screen: only status-bar insets, no wake mode | Open, extended (sleep timer) |
| 10 | Favorites grid: `SubcomposeAsyncImage`, main-thread sort | Open |
| 11 | Station model carries about 30 API fields | Open |
| 12 | One hardcoded Radio Browser mirror | Open |
| 13 | Exported browsable deep link that nothing handles | Open |
| 14 | `PlaybackService` is not exported | Open |
| 15 | Media controller never released, Retry cannot reconnect | Open, extended (leaked scope) |
| 16 | Country-selection results in non-saveable state | Open |
| 17 | Search country field is a disabled text field in a clickable box | Open |
| 18 | Error states not announced, mini player shows no error | Open |
| 19 | Offline banner and request gating disagree | Open (ADR 0003 documents the banner side as intentional) |
| 20 | Legacy AES/CBC decryption path stays in the app | Open (also see 24) |
| 21 | Navigation-bar icon colour not tied to in-app theme on API 26-30 | Open |
| 22 | Lint errors never fail CI | Open |
| 23 | Minor items | Open, 4 bullets added |

## Summary

- **No crash on a normal path, data leak, or exploitable vulnerability was found.** Security basics are sound (see "Checked and fine"). One crash-on-launch path exists for a corrupt settings file (finding 24).
- **Top findings:**
  1. Unselected bottom-bar and rail tabs are drawn in `primaryContainer`, which is about 2.3:1 (light) and 1.8:1 (dark) against the surface. This is a clear accessibility failure.
  2. **New:** the settings DataStore has no corruption handler. A corrupt file, or a legacy encrypted file that can no longer be decrypted, would crash the app at every launch until the user clears its data.
  3. `okhttp-profiler` and `logging-interceptor` are bundled into release builds although no source file uses them.
  4. `:feature:search` depends on two other features (overlaps the existing report #1).
  5. The player screen ignores the side-layout rule and has no insets beyond the status bar (overlaps #2 and #7).
  6. The "open player" intent is re-handled after Activity recreation (overlaps #3).
- **Counts:** 10 Important and 20 Suggestions (findings 23 and 28 group several minor items). Of the 30, 9 overlap the existing report (some extend it) and 21 are new to this report (14 in the 2026-12-09 version, 7 in this update). Two more existing findings (#10, #11) were checked, agree, and are not repeated.
- **Differences from the existing report:** it called the search dependency Blocking. This report ranks it Important, because `AGENTS.md` says "generally" and nothing breaks today. It also found no new Blocking item, and neither does this update.

## How this was produced

- **Scope:** all modules (`:app`, `:feature:*`, `:shared:*`): every production Kotlin file under `src/main` (re-read in full in this update), the manifests, Gradle build files, version catalog, `lint.xml`, proguard files, the data-extraction rules, and the CI workflows. Tests, generated code, and screenshots were not reviewed.
- **Rules applied:** the project's `AGENTS.md` (MVI, Arrow `Either`, Koin, internal-by-default, no feature-to-feature dependencies, adaptive layout rule) and the ADRs in `docs/adr`.
- **Verification:** nothing was built, run, linted, or profiled. "Confirmed" means the whole problem is visible in the cited lines. "Likely" means it depends on runtime, device, or library behaviour I could not see. Library behaviour claims (Media3, Coil, Radio Browser, Android notification behaviour) were not checked against current docs and are marked as such. Unused-dependency and dead-code claims come from text search over the repository, not from a build.
- **Severity:** Important means likely to cause trouble or breaks a written rule. Suggestion means an improvement. No finding is Blocking.

## Findings (ranked)

### Important

#### 1. Unselected tabs have very low contrast
**Confirmed** (colour values), contrast ratios computed by script from the hex values · Status: Open · `feature/home/.../ui/composable/HomeScreen.kt:155`, `:157`, `:165`, `:167`; colours in `shared/core/.../ui/theme/Color.kt:10`, `:41`

`unselectedIconColor` and `unselectedTextColor` are `MaterialTheme.colorScheme.primaryContainer` for both the bar and the rail. Light: `#7FB5A3` on `#FBFDF8` is 2.27:1. Dark: `#005235` on `#191C1A` is 1.85:1. WCAG asks for 4.5:1 for the label text and 3:1 for the icons. In dark theme the unselected tabs are close to invisible. The bar's own container colour differs a little from the surface, so check the exact number with a contrast tool.

**Fix:** use `onSurfaceVariant` for unselected icon and text, and keep `primary` for the selected state. Add a screenshot test for both themes.

#### 2. Debug and profiling libraries ship in release builds
**Confirmed** · Status: Open (extended) · `shared/api/build.gradle:9`, `gradle/libs.versions.toml:201-206`

`implementation libs.bundles.retrofit` includes `okhttp`, `okhttp-logging-interceptor`, `okhttp-profiler`, `retrofit`, and the serialization converter. A search of all Kotlin and Gradle files found no use of `HttpLoggingInterceptor` or the OkHttp profiler. The project already splits Chucker properly (`debugImplementation libs.chucker`, `releaseImplementation libs.chucker.release`), so these two look like leftovers. The profiler is a debugging tool and does not belong in a release APK. The `-keep class com.alxnophis.simpleradio.api.** { *; }` and `-keep class arrow.core.** { *; }` rules in `shared/api/proguard-rules.pro`, and `-keep class com.alxnophis.simpleradio.storage.** { *; }` in `shared/storage/proguard-rules.pro` (added in this update), also stop R8 from shrinking those packages. Library modules ship these as consumer rules, so they apply to the app build.

**Fix:** remove both artifacts from the bundle, or move the profiler to `debugImplementation` if you want it. Narrow the keep rules to the model classes that need them.

#### 3. `:feature:search` depends on two other features
**Confirmed** · Status: Open · Overlaps existing #1 · `feature/search/build.gradle:9-10`, `SearchModule.kt:19`, `SearchViewModel.kt:41`, `:53-62`

It uses `:feature:settings` only for `SettingsRepository` and `:feature:country-selector` only for the `Country` type (`search/data/model/Country.kt:3`). Independent check agrees with the existing report, including that `getOrNull()` plus a nullable `settingsRepository` hides a missing binding by silently turning off the default-country feature. One addition: `SearchViewModel` reads settings once in `init` with `firstOrNull()`, so a default country changed in Settings later is never applied to a live Search screen. Moving to a shared interface in `:shared:*` or passing the value in from `:feature:root` would fix both problems.

#### 4. Player screen uses its own orientation check
**Confirmed** · Status: Open · Overlaps existing #2 · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:117`

`val isLandscape = maxWidth > maxHeight` leaves out the `width >= 600.dp` half of `rememberShouldUseSideLayout()`. A tablet in portrait gets the phone layout here while Home and Search switch to the side layout. **Fix:** use `rememberShouldUseSideLayout()`.

#### 5. "Open player" intent can be handled again after recreation
**Likely** · Status: Open · Overlaps existing #3 · `feature/root/.../ui/RootActivity.kt:43`, `:81-88`; `feature/root/src/main/AndroidManifest.xml:6`

Agreed with the existing report. The Activity is `singleInstance` and `configChanges` omits `uiMode`, so a theme change recreates it, `getIntent()` still carries `ACTION_OPEN_PLAYER`, and `handleIntent(intent)` runs again from `onCreate`. **Fix:** handle the intent only when `savedInstanceState == null`, or replace the intent with `setIntent(Intent())` once handled.

#### 6. Favorites: 36dp remove control, and the confirm overlay has no semantics
**Confirmed** · Status: Open · Overlaps existing #5, extended · `feature/favorites/.../ui/composable/FavoritesScreen.kt:216-232`, `:235-260`

Agreed with the existing report on the 36dp target with no `Role.Button`. The confirmation overlay (the `AnimatedVisibility` block) has a full-card `clickable` with `indication = null` and no role or label, so TalkBack users get a silent, invisible dismiss target covering the card. The "Remove" prompt is not announced when it appears. **Fix:** `IconButton` for the delete control; give the overlay `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` or move the confirmation to an `AlertDialog`.

#### 7. Several places write the status-bar icon colour
**Likely** · Status: Open · Overlaps existing #6 · `shared/core/.../ui/theme/Theme.kt:25`, `feature/root/.../ui/composable/OfflineIndicator.kt:46-69`, `HomeScreen.kt:74`, `SettingsScreen.kt:45`

Agreed. `HomeScreen` and `SettingsScreen` re-wrap content in `AppTheme`, and each `AppTheme` runs a `SideEffect` that writes `isAppearanceLightStatusBars`. The ordering against `OfflineIndicator` depends on runtime composition order. **Fix:** one owner for system-bar appearance, and remove the nested `AppTheme {}` calls.

#### 8. "Live" chip animation runs in every state
**Confirmed** · Status: Open · Overlaps existing #4, extended · `RadioPlayerScreen.kt:332-338`

The existing report describes the per-frame recomposition while playing. It is wider than that: `rememberInfiniteTransition` is created unconditionally, and `pulseAlpha` is read in composition at `:338` even when `status` is `Paused` or `Buffering` (the value is just ignored). So the chip recomposes every frame in all three states for as long as the screen is open. **Fix:** read the value in a `graphicsLayer {}` lambda and create the transition only while `Playing`.

#### 9. Player screen applies only status-bar insets, and no wake mode
**Likely** · Status: Open (extended) · Overlaps existing #7 and #8 · `RadioPlayerScreen.kt:140`, `:151`, `:157`, `:185`, `:213`; `playback/PlaybackService.kt:42-48`; `playback/RadioSleepTimer.kt:27-33`

Both agreed with the existing report. In landscape with a side navigation bar or a cutout, the back button and controls can sit under them. `setWakeMode(C.WAKE_MODE_NETWORK)` and the `WAKE_LOCK` permission are absent (a search of all Kotlin and XML files found none). Added in this update: the sleep timer loops with `delay` (an uptime-based clock) but compares against `SystemClock.elapsedRealtime()`. It stays correct when the loop wakes, but with the screen off and no wake mode the timer can fire late. Not run on a device. Test background playback and the sleep timer with the screen off before adding the wake lock.

#### 24. Settings DataStore has no corruption handler, so a bad file crashes the app at launch
**Confirmed** (no handler in the code), **Likely** (trigger) · Status: **New** · `feature/settings/.../data/repository/SettingsRepositoryImpl.kt:24-43`, `:51-52`; `data/model/SettingsPreferences.kt:61-84`; `feature/root/.../viewmodel/RootViewModel.kt:19-32`; `feature/settings/.../viewmodel/SettingsViewModel.kt:21-36`

`SettingsPreferencesSerializer.readFrom` throws `CorruptionException` when the file is neither valid JSON nor decryptable legacy data (`SettingsPreferences.kt:81-83`). The `dataStore(fileName, serializer, produceMigrations)` delegate sets no `corruptionHandler`, and `getSettingsFlow()` has no `.catch`. `RootViewModel` collects that flow with `SharingStarted.Eagerly` inside `viewModelScope`, which has no exception handler, so the exception reaches the uncaught-exception handler and the app crashes at startup. The same file is read again on the next launch, so the crash repeats until the user clears app data. The most likely trigger is the legacy path: an upgrade from an older build that stored encrypted settings, where the Keystore entry is gone. `Crypto.getKey()` then creates a new key and `decrypt` fails (see finding 20). The app is at `1.0.0-beta04` and backup is disabled, so how many installs still hold legacy data is not known. For comparison, `StorageModule.kt:19-28` shows the favorites-sort store handled correctly.

**Fix:** pass `corruptionHandler = ReplaceFileCorruptionHandler { SettingsPreferences.default }` to `dataStore(...)`, and add `.catch` for `IOException` in `getSettingsFlow()` as `FavoritesSortPreferencesRepositoryImpl.kt:23-27` does. Add a test that feeds the serializer garbage bytes.

### Suggestions

#### 10. Favorites grid: `SubcomposeAsyncImage` per item, and mapping plus sorting on the main thread
**Confirmed** (code), **Likely** (impact) · Status: Open · `FavoritesScreen.kt:167`; `FavoritesViewModel.kt:24-30`; `domain/usecase/ObserveFavoriteStationsUseCase.kt:15`; `domain/sort/FavoritesSort.kt:14-15`; `FavoriteStationsRepositoryImpl.kt:12`

`SubcomposeAsyncImage` subcomposes each cell, which Coil's docs warn is costly in lazy layouts. A plain `AsyncImage` with `placeholder` and `error` painters would be cheaper. `CoreStationIcon` already uses `AsyncImage`. Separately, the Room flow's `.map { toModel() }`, the sort, and a `lowercase()` allocation per comparison run in the collector's context, which is `viewModelScope` (main). That is fine for a few dozen favorites but grows with the list. **Fix:** `flowOn(Dispatchers.Default)` on the combined flow, and precompute `Collator` sort keys once per item.

#### 11. The station model carries about 30 API fields everywhere
**Confirmed** · Status: Open · `shared/storage/.../model/FavoriteStation.kt:3-35`, `data/FavoriteStationEntity.kt:8-41`, `search/data/mapper/SearchMappers.kt:11-42`

Every search result (up to 100 per request) is mapped into a 30-field `FavoriteStation`, and the whole thing is written to Room when favorited. Fields such as `geoLat`, `clickTrend`, `lastLocalCheckTime`, and `hasExtendedInfo` are never read by any screen. That costs memory in `SearchUiState` and disk in `storage.db`, and any future column change needs a migration (the database is at version 1 with `exportSchema = true`, which is good). **Fix:** keep only fields the UI or player reads, and add the rest later with a migration if needed.

#### 12. One hardcoded Radio Browser mirror
**Likely** · Status: Open · `shared/api/.../RadioBrowserRetrofitFactory.kt:64`

`BASE_URL = "https://de1.api.radio-browser.info/"`. As I recall, the Radio Browser docs ask clients to discover servers (DNS lookup of `all.api.radio-browser.info`) and spread load, because individual mirrors go down. I did not re-check the docs. With a single host, one mirror outage makes Search and the country list fail for everyone. **Fix:** resolve the server list at startup, or at least fall back to a second host on `IOError`.

#### 13. Exported browsable deep link that nothing handles
**Confirmed** · Status: Open · Security, low · `feature/root/src/main/AndroidManifest.xml:15-24`, `RootActivity.kt:87`

The Activity declares an `ACTION_VIEW` + `BROWSABLE` filter for `app://simpleradio`, but `handleIntent` only checks for `ACTION_OPEN_PLAYER` and ignores the URI. So a web page or another app can launch the app through that scheme and nothing useful happens. It is not exploitable today, but it is exposed surface with no purpose. Any app can also send `ACTION_OPEN_PLAYER` to the exported Activity, which only opens the player screen (harmless). **Fix:** remove the filter unless a feature needs it, or implement and validate it.

#### 14. `PlaybackService` is not exported
**Likely** · Status: Open · `feature/radio-player/src/main/AndroidManifest.xml:9-16`

The service has `exported="false"` while also declaring the `MediaSessionService` intent filter. In-process controllers and the media notification work, but I believe external controllers (Android Auto, Assistant, and a headset button that restarts a dead process) need the service to be reachable. I did not verify this against current Media3 docs. If the app does not intend to support those, remove the unused intent filter. If it does, test headset-button resume after the process is killed.

#### 15. Media controller never released, and Retry cannot reconnect
**Likely** · Status: Open (extended) · Overlaps existing #9 · `RadioPlayerController.kt:39-91`, `:116-123`, `:132-138`

Agreed. A search for `.release()` shows the controller's `release()` is never called outside the class itself. Added in this update: after a failed connection, `connect()` sets `connected = false` but leaves the old `scope` running, and the next `connect()` overwrites it without cancelling. `retry()` goes through `withController`, which awaits the deferred that was completed exceptionally, so Retry from the player screen can only report the error again. Only a new `RadioPlayback.play(...)` from Search or Favorites reconnects.

#### 16. Country-selection results live in non-saveable state
**Confirmed** · Status: Open · `feature/root/.../ui/navigation/Navigation.kt:60-63`, `FavoritesScreen.kt:78`

`searchCountryResult`, `hasNewSearchCountry`, `settingsCountryResult`, and `hasNewSettingsCountry` use `remember`, while the back stack is restorable (`rememberNavBackStack`, `@Serializable` routes). After recreation or process death the selected country can be lost, or a pending "new selection" flag can be dropped before the receiving screen consumes it. The "Boolean flag plus value" handshake is also easy to get wrong, and the settings result is an untyped `Pair<String?, String?>`. The same applies to `stationIdToConfirm` in Favorites (`rememberSaveable` would fix it). **Fix:** return results through a Navigation 3 result mechanism or an event channel held in a ViewModel.

#### 17. Search country field is a disabled text field inside a clickable box
**Confirmed** · Status: Open · `search/.../ui/composable/SearchScreen.kt:219-249`

TalkBack reads this as a disabled edit field, with no button role and no hint that it opens a selector. **Fix:** give the `Box` `role = Role.Button` and an `onClickLabel`, merge descendants, and set `clearAndSetSemantics` for the inner field. The Settings country item (`SettingsCountryItem.kt:26-30`) was checked in this update: it uses `clickable` with an `onClickLabel` and plain `Text`, so it does not have this problem, though it also has no `Role`.

#### 18. Error states are not announced, and the mini player shows no error
**Confirmed** · Status: Open · Partly overlaps the "buffering" bullet in the existing report · `RadioPlayerScreen.kt:144-161`, `:364-395`; `RadioPlayerBar.kt:143-148`

`ErrorBanner` appears without a live region, so TalkBack users will not hear it. In the mini player, `Error` is rendered as a normal play button (`isPlaying` false), so a failed stream looks like a paused one, and tapping it silently retries via `TogglePlayPause`. **Fix:** `liveRegion = Polite` on the banner, and an error icon or label in the mini player.

#### 19. Offline banner and request gating disagree
**Likely** · Status: Open · `shared/core/.../connectivity/ConnectivityNetworkMonitor.kt:45-47`, `shared/api/.../interceptor/NetworkStatusInterceptor.kt:71-81`

The monitor requires `NET_CAPABILITY_VALIDATED` (ADR 0003 says this is deliberate) and the interceptor does not (and its Javadoc says that is intentional for VPN kill switches). On a captive portal or an unvalidated Wi-Fi the banner says offline while requests are still attempted and then time out. **Fix:** pick one definition, or document the difference in the banner copy.

#### 20. Legacy AES/CBC decryption path stays in the app
**Confirmed** · Status: Open · Security, low · `shared/core/.../crypto/Crypto.kt:16-17`, `feature/settings/.../data/model/SettingsPreferences.kt:59`, `:72-84`

`Crypto` is only used to read old encrypted settings. AES/CBC with PKCS7 has no integrity check, and the key is created on first use. The data is only a theme and a country, so the risk is low. But the dead path adds Keystore access on a decode failure and a catch-all that turns any read error into a `CorruptionException`, which is what makes finding 24 a crash. **Fix:** set a version after which the migration is removed, and delete `Crypto` then. Until then, handle the failure as described in finding 24.

#### 21. Navigation-bar icon colour is not tied to the in-app theme on API 26-30
**Likely** · Status: Open · `Theme.kt:25`, `RootActivity.kt:41`, `shared/core/.../ui/theme/AppNightMode.kt:42-46`

`RootActivity` is a `ComponentActivity`. Below API 31 the night mode is applied with `AppCompatDelegate`, which only affects `AppCompatActivity`, and `AppTheme` only sets the status-bar appearance. If the user forces Light while the system is Dark (or the reverse), `enableEdgeToEdge()` styles the navigation bar from the system setting, so three-button navigation icons can be unreadable. Not run on a device. **Fix:** also set `isAppearanceLightNavigationBars` in the single owner proposed in finding 7.

#### 22. Lint errors never fail CI
**Likely** · Status: Open · Overlaps existing #12 · `buildSystem/gradle/common-android-base.gradle:72`, `common-app-base.gradle:46`

Agreed. One extra detail: `android_build.yml:36` does run `app:assembleRelease`, so R8 is exercised on release builds, but `checkReleaseBuilds = false` and `abortOnError = false` mean no lint rule can block either workflow. `lint.xml` sets nine rules to `severity="error"`, which has no effect on the exit code.

#### 23. Minor items
**Confirmed** unless noted · Status: Open (bullets marked "added" are new in this update)

- `HomeScreen.kt:80`: `HomeTab.entries.associateWith { stringResource(...) }` is rebuilt every recomposition (cheap, but avoidable with `remember`).
- `ConsumeInsetsOutsideBounds.kt:63-73` writes state from `onGloballyPositioned`, so the first frame is laid out with zero consumed insets and then corrected (the KDoc already says so). Check for a one-frame jump in rail mode.
- `BaseApp.kt:63-70` creates an `IMPORTANCE_HIGH` default channel that no code posts to (`showNotification` has no callers), and the Media3 notification uses its own channel.
- `RadioPlayerScreen.kt:585`: `listOf(15, 30, 60)` is allocated on each sheet composition; hoist it to a constant.
- `CountrySelectorViewModel.kt:49-63`: `Retry` does not cancel an in-flight `loadCountries()`, so two loads can race. Sorting uses `lowercase()` (`CountrySelectorRepositoryImpl.kt:19`) where Favorites uses a `Collator`, so accented names sort differently between the two screens. State updates use `copy` where `AGENTS.md` prefers Arrow optics `updateCopy`.
- `SearchViewModel.kt:89-93` uses `SharingStarted.Lazily`, so upstream collection never stops while the ViewModel lives, unlike the other ViewModels that use `WhileSubscribed(5_000)`.
- *Added:* `FavoritesScreen.kt:202` builds `"$it kbps"` in code, while Search localizes the same text (`SearchScreen.kt:397`, `search_bitrate_kbps`).
- *Added:* `RadioStationMediaItemMapper.kt:8` sets the artist of every station to the fixed string `"Radio Browser"`, which the media notification and lock screen then show. It is not localized and says nothing about the station. The country or codec would be more useful.
- *Added:* `BaseViewModel.kt:71` and `:84` call `Timber.d("... $state")`. The string, including `toString()` of the whole state, is built in release builds too, because Timber is not planted there. Only `HomeViewModel` uses `BaseViewModel` today and its state is tiny, so the impact is nil now, but it becomes costly if a ViewModel with a large state adopts the class. Use the lambda or guard with `BuildConfig.DEBUG`.
- *Added:* `ContextExtensions.kt:27` uses `e.printStackTrace()` instead of Timber.

#### 25. `POST_NOTIFICATIONS` is declared but never requested, and lives in the wrong module
**Confirmed** (code), **Likely** (impact) · Status: **New** (listed under "smaller" in the existing report, now verified) · `shared/api/src/main/AndroidManifest.xml:6`; no `requestPermission` or `rememberLauncherForActivityResult` anywhere in the repository

On Android 13+ the permission needs a runtime grant. Nothing asks for it, so the user would have to enable notifications in system settings. Playback keeps working in the foreground service, but from memory I believe the Media3 notification and its lock-screen controls can be hidden when the permission is denied. I did not verify this against current Android or Media3 docs. The manifest entry also sits in `:shared:api`, a networking module that never posts a notification; it belongs in `:feature:radio-player`. **Fix:** ask for the permission when the user first starts playback (with a short rationale), and move the entry. Test on an API 33+ device with the permission denied.

#### 26. Startup work: the player service and ExoPlayer are created on every launch, and there is no baseline profile
**Confirmed** (code), **Likely** (cost) · Status: **New** · `feature/radio-player/.../viewmodel/RadioPlayerBarViewModel.kt:19-21`, `playback/PlaybackService.kt:34-59`, `shared/core/.../application/BaseApp.kt:26-32`, `shared/core/.../ui/theme/AppNightMode.kt:28-36`

`RadioPlayerBarViewModel` calls `player.connect()` in `init`. The mini-player ViewModel is created as soon as `Home` composes, so every launch binds `PlaybackService`, builds an `ExoPlayer` and a `MediaSession` on the main thread, even if the user never presses play. `BaseApp.onCreate` also reads SharedPreferences synchronously through `AppNightModeManager.applySaved`, before `initStrictMode()` runs, so StrictMode would not flag it. The repository has no `profileinstaller` dependency and no Macrobenchmark or baseline-profile module (text search of all Gradle files), so there are no startup numbers to say how much this costs. **Fix:** connect on the first `play(...)` or when a saved session exists; move the theme read behind the splash or into the DataStore flow that already exists; add a baseline profile and one startup benchmark before tuning further.

#### 27. Module and dependency hygiene
**Confirmed** (text search, no build) · Status: **New** · `shared/core/build.gradle:11` with `shared/core/.../di/CoreModules.kt:6-10`; `feature/radio-player/build.gradle:9`, `:13`; `buildSystem/gradle/common-android-feature.gradle`; `gradle/libs.versions.toml`

- `:shared:core` (theme, base classes, UI helpers) depends on `:shared:api` only so that `CoreModules.kt` can list `apiModule`. That ties the UI foundation to the networking module. Listing `apiModule` in `:feature:root` or `:app` would remove the edge.
- `:feature:radio-player` depends on `:shared:api` and `libs.retrofit`, but no file in the module imports from either.
- Every feature module and `:shared:core` use `androidx.lifecycle:lifecycle-extensions:2.2.0` and `lifecycle-common-java8`. As I recall, both artifacts are deprecated, and the first one has had no updates since 2.2.0. No source file uses them (no `ViewModelProviders`).
- `constraintlayout-compose` is in the `androidx-compose` bundle, so every Compose module pulls it in, but no Kotlin file uses `ConstraintLayout`.
- Catalog entries with no reference in any build file: `google-maps-compose`, `androidx-paging-*`, `androidx-work`, `koin-android-work-manager`, `androidx-room-testing`. Dependabot still opens updates for them.
- Coil is `2.7.0` (`io.coil-kt:coil-compose`). From memory Coil 3 is the current major line; I did not check release notes. Also OkHttp 5.x is on the classpath next to Coil 2, which was built against OkHttp 4. Not seen failing, only worth a look at the next upgrade.

#### 28. Dead code and template leftovers
**Confirmed** (text search) · Status: **New** · `shared/core/...` and `shared/kotlin/...`

No caller outside their own files and previews was found for: `CoreButtonMajor`, `CoreButtonMinor`, `CoreTopBar`, `shimmerBrush`/`ShimmerColors`, `String.isValidUrl` (`StringExtensions.kt:6`), `Context.showNotification` and `appPendingIntent` (`ContextExtensions.kt:33`, `:63`), `immutableListParceler`, `BaseDateFormatter` and `BaseRandomProvider` (only registered in `CoreModule.kt:18-19`), the `applicationScope` Koin definition (`CoreModule.kt:23`), and `Crypto.encrypt`. `CoreTags.kt:17-26` still has "Posts" and "Movies" tags from a template, and constants are duplicated in `shared/kotlin/.../Constants.kt` and `core/base/constants/BaseConstants.kt`. `buildSystem/gradle/common-app-signing.gradle` is applied by no module and refers to `ALX_*` properties that no `gradle.properties` file defines (CI signs after the build with a separate action). Dead code is harmless at runtime, but it widens the public API of `:shared:core` and lets old patterns look current. **Fix:** delete what has no caller, or move it behind a `@Suppress("unused")` comment that says why.

#### 29. CI: third-party actions that see secrets are pinned to mutable tags
**Confirmed** · Status: **New** · Security, low · `.github/workflows/android_build.yml:18`, `:39-46`, `android_ci.yml:18`, `claude_review.yml:28`, `trivy_scan.yml:19`

`android_build.yml` runs on every pull request and passes the signing key and passwords to `ilharp/sign-android-release@v2`. Secrets are not given to fork PRs, but they are available to any same-repo branch, and the action is referenced by tag, not by commit SHA. `n1hility/cancel-previous-runs@v3` gets the `GITHUB_TOKEN` with `actions: write`. Checkout versions differ (`@v7`, `@v4`). Good: `claude_review.yml` only reacts to a comment from the repository owner and limits its tools to read and comment commands. **Fix:** pin third-party actions to full commit SHAs (Dependabot can keep them current), and consider signing only on pushes to `main`/`develop`, not on pull requests.

#### 30. Search: the first request ignores the default country, and error types are dropped
**Likely** · Status: **New** · `SearchViewModel.kt:44-64`, `:66-93`, `:121-123`; `SearchStationsRepositoryImpl.kt:35-40`; `feature/search/src/main/res/values/strings.xml:8`

On first launch the ViewModel starts the search with no country straight away, then `init` reads settings and sets the default country, which restarts the search through `flatMapLatest`. If the DataStore read finishes after the first subscriber appears, the user sees a worldwide top-100 request go out and be cancelled, and may see a brief flash of unfiltered results. This is a timing guess I did not run. The repository maps errors to `SearchError.NetworkUnavailable` or `ServerError`, but the ViewModel discards the value (`fold({ SearchResults(SearchStatus.Error) }, ...)`), so the screen shows "Check your connection" for server errors too. **Fix:** combine the settings flow into the request pipeline so the first search waits for the default country, and carry the error type into `SearchUiState` if the copy should differ.

## Overlap with the existing report

| Existing report | This report | Status |
|---|---|---|
| #1 Search depends on two features | 3 | Agrees. Severity lowered to Important. Added: default country read once. |
| #2 Player ignores side-layout rule | 4 | Agrees. |
| #3 Open-player intent handled again | 5 | Agrees (Likely). |
| #4 Pulse animation read in composition | 8 | Agrees. Extended: it runs in every status, not only Playing. |
| #5 36dp remove control | 6 | Agrees. Extended: overlay has no semantics. |
| #6 Status-bar writers | 7 | Agrees (Likely). |
| #7 Player only applies status-bar insets | 9 | Agrees (Likely). |
| #8 No wake mode | 9 | Agrees (Likely). Extended in this update: sleep timer. |
| #9 Controller never released, Retry cannot reconnect | 15 | Agrees (Likely). Extended in this update: leaked scope. |
| #12 Lint never fails CI | 22 | Agrees. Added the release-build detail. |
| #10 Settings model carries UI strings, triplicated enum | not re-listed | Checked: `ThemeOptions(@StringRes label)` at `SettingsPreferences.kt:25-31` is as described. The enum is repeated as `Theme` (`SettingsContract.kt:52-66`) and `AppNightMode`. |
| #11 Public types used only in their module | not re-listed | Checked: `RadioBrowserRetrofitFactory.kt:18` and `CountryCacheInterceptor.kt:6` are public. `NetworkStatusInterceptor` is `internal`. |
| Smaller: country-selector state style | 23 | Verified in this update (`CountrySelectorViewModel.kt` uses `copy`, not `updateCopy`). |
| Smaller: `kbps` string | 23 | Verified in this update (`FavoritesScreen.kt:202`). |
| Smaller: unused core code | 28 | Verified in this update; list expanded. |
| Smaller: `POST_NOTIFICATIONS` | 25 | Verified in this update; nothing requests it at runtime. |
| Smaller: `SettingsRepositoryImpl` writes | not re-listed | Verified: `getSettingsFlow()` calls `AppNightModeManager.save` on every emission (`SettingsRepositoryImpl.kt:52`), and `updateThemeOption` saves again (`:72`). SharedPreferences `apply()` makes this cheap, but three collectors share it (Root, Settings, Search). |
| Smaller: modifier chains, buffering button | not re-listed | Style and one-line UI items; not re-verified. |

**New in the 2026-12-09 version (14):** findings 1, 2, 10, 11, 12, 13, 14, 16, 17, 18, 19, 20, 21, and 23 (a group of minor items).
**New in this update (7):** findings 24, 25, 26, 27, 28, 29, and 30.

## Checked and fine

- **Network:** only `https://` stream and favicon URLs are accepted (`SearchMappers.kt:10`, `:15`), which avoids cleartext traffic. Timeouts are set. The HTTP cache is in `cacheDir`. No custom `TrustManager` or `HostnameVerifier`, and no `usesCleartextTraffic` or WebView in the repository.
- **Backup:** `allowBackup="false"` and `data_extraction_rules.xml` excludes every domain from cloud backup and device transfer.
- **Build:** release has `debuggable = false`, `minifyEnabled = true`, and `shrinkResources = true`. Chucker uses the no-op artifact in release. Timber is planted only in debug builds.
- **Components:** `PlaybackService` is not exported. Foreground-service permissions and type are declared. Both `PendingIntent`s use `FLAG_IMMUTABLE`.
- **Secrets:** no keystore, `.env`, or `google-services` file names are tracked, and signing values come from CI secrets. File contents were not scanned for secrets.
- **Storage:** Room has an exported schema and no destructive fallback. The favorites-sort DataStore has a corruption handler (`StorageModule.kt:19-28`). **The settings DataStore does not (finding 24); the 2026-12-09 version said "DataStore has corruption handling" without that distinction.**
- **Compose and flows:** lazy lists use stable keys, screens collect with `collectAsStateWithLifecycle`, and the network callback is unregistered in `awaitClose`. No `GlobalScope`, `runBlocking`, or `android.util.Log` calls were found in production code.
- **Visibility:** ViewModels, use cases, and repository implementations are `internal`.
- **Translations:** every module's `values/strings.xml` has the same string, plural, and array names in `values-es` and `values-ca` (names compared by script; the translated text was not read).

## Limits

- One reading pass by one agent. Nothing was built, run, linted, profiled, or tried on a device, so every runtime claim is marked Likely.
- Line numbers were read at `d004622`. Because the production code did not change, "Open" here means "the cited code is still as described", not that a test was re-run.
- Contrast ratios in finding 1 were computed by script from the hex values.
- Claims about Radio Browser (finding 12), Media3 export and notification behaviour (14, 25), Coil and library versions (10, 27), and deprecated artifacts (27) come from memory and were not checked against current documentation.
- Unused-code and unused-dependency claims (27, 28) come from text search; reflection, XML references, and generated code were not searched.
- Branch protection and how CI reports are read were not visible.
- This is a starting point for triage, not a decision about what to merge.
