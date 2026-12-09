# Android code review: full independent pass (2026-12-09)

An independent whole-project review of Simple Radio on branch `docs/android-review-findings` (code at `726ac30`, which only adds docs on top of `9bb66df`). It covers architecture, Compose UI, performance and memory, and security. It was written without editing `docs/reviews/2026-12-09-android-review.md` (the "existing report"). The code was read from scratch, so the two reports can be compared. Nothing in the code was changed and nothing was committed.

## Summary

- **No crash, data-leak, or exploitable vulnerability was found.** Security basics are sound (see "Checked and fine").
- **Top findings:**
  1. Unselected bottom-bar and rail tabs are drawn in `primaryContainer`, which is roughly 2.3:1 (light) and 1.8:1 (dark) against the surface. This is a clear accessibility failure and **new**.
  2. `okhttp-profiler` and `logging-interceptor` are bundled into release builds although no source file uses them. This is **new**.
  3. `:feature:search` depends on two other features (overlaps the existing report #1).
  4. The player screen ignores the side-layout rule and has no insets beyond the status bar (overlaps #2 and #7).
  5. The "open player" intent is re-handled after Activity recreation (overlaps #3).
- **Counts:** 9 Important and 14 Suggestions (finding 23 groups several minor items). Of the 23, 9 overlap the existing report (some extend it) and 14 are new. Two more existing findings (#10, #11) were checked, agree, and are not repeated.
- **Differences from the existing report:** it called the search dependency Blocking. This report ranks it Important, because `AGENTS.md` says "generally" and nothing breaks today. It also found no new Blocking item.

## How this was produced

- **Scope:** all modules (`:app`, `:feature:*`, `:shared:*`): every production Kotlin file under `src/main`, the manifests, Gradle build files, version catalog, `lint.xml`, proguard files, and the CI workflows. Tests, generated code, and screenshots were not reviewed.
- **Rules applied:** the project's `AGENTS.md` (MVI, Arrow `Either`, Koin, internal-by-default, no feature-to-feature dependencies, adaptive layout rule).
- **Verification:** nothing was built, run, linted, or profiled. "Confirmed" means the whole problem is visible in the cited lines. "Likely" means it depends on runtime, device, or library behaviour I could not see. Library behaviour claims (Media3, Coil, Radio Browser) were not checked against current docs and are marked as such.
- **Severity:** Important means likely to cause trouble or breaks a written rule. Suggestion means an improvement. No finding is Blocking.

## Findings (ranked)

### Important

#### 1. Unselected tabs have very low contrast
**Confirmed** (colour values), contrast ratios computed by hand · New · `feature/home/.../ui/composable/HomeScreen.kt:155`, `:157`, `:165`, `:167`; colours in `shared/core/.../ui/theme/Color.kt:10`, `:41`

`unselectedIconColor` and `unselectedTextColor` are `MaterialTheme.colorScheme.primaryContainer` for both the bar and the rail. Light: `#7FB5A3` on `#FBFDF8` is about 2.3:1. Dark: `#005235` on `#191C1A` is about 1.8:1. WCAG asks for 4.5:1 for the label text and 3:1 for the icons. In dark theme the unselected tabs are close to invisible. The bar's own container colour differs a little from the surface, so check the exact number with a contrast tool.

**Fix:** use `onSurfaceVariant` for unselected icon and text, and keep `primary` for the selected state. Add a screenshot test for both themes.

#### 2. Debug and profiling libraries ship in release builds
**Confirmed** · New · `shared/api/build.gradle:9`, `gradle/libs.versions.toml:201-206`

`implementation libs.bundles.retrofit` includes `okhttp`, `okhttp-logging-interceptor`, `okhttp-profiler`, `retrofit`, and the serialization converter. A search of all Kotlin and Gradle files found no use of `HttpLoggingInterceptor` or the OkHttp profiler. The project already splits Chucker properly (`debugImplementation libs.chucker`, `releaseImplementation libs.chucker.release`), so these two look like leftovers. The profiler is a debugging tool and does not belong in a release APK. The `-keep class com.alxnophis.simpleradio.api.** { *; }` and `-keep class arrow.core.** { *; }` rules in `shared/api/proguard-rules.pro` also stop R8 from shrinking those packages.

**Fix:** remove both artifacts from the bundle, or move the profiler to `debugImplementation` if you want it. Narrow the keep rules to the model classes that need them.

#### 3. `:feature:search` depends on two other features
**Confirmed** · Overlaps existing #1 · `feature/search/build.gradle:9-10`, `SearchModule.kt:19`, `SearchViewModel.kt:41`, `:53-62`

It uses `:feature:settings` only for `SettingsRepository` and `:feature:country-selector` only for the `Country` type (`search/data/model/Country.kt:3`). Independent check agrees with the existing report, including that `getOrNull()` plus a nullable `settingsRepository` hides a missing binding by silently turning off the default-country feature. One addition: `SearchViewModel` reads settings once in `init` with `firstOrNull()`, so a default country changed in Settings later is never applied to a live Search screen. Moving to a shared interface in `:shared:*` or passing the value in from `:feature:root` would fix both problems.

#### 4. Player screen uses its own orientation check
**Confirmed** · Overlaps existing #2 · `feature/radio-player/.../ui/composable/RadioPlayerScreen.kt:117`

`val isLandscape = maxWidth > maxHeight` leaves out the `width >= 600.dp` half of `rememberShouldUseSideLayout()`. A tablet in portrait gets the phone layout here while Home and Search switch to the side layout. **Fix:** use `rememberShouldUseSideLayout()`.

#### 5. "Open player" intent can be handled again after recreation
**Likely** · Overlaps existing #3 · `feature/root/.../ui/RootActivity.kt:43`, `:86-88`; `feature/root/src/main/AndroidManifest.xml:6`

Agreed with the existing report. The Activity is `singleInstance` and `configChanges` omits `uiMode`, so a theme change recreates it, `getIntent()` still carries `ACTION_OPEN_PLAYER`, and `handleIntent(intent)` runs again from `onCreate`. **Fix:** handle the intent only when `savedInstanceState == null`, or replace the intent with `setIntent(Intent())` once handled.

#### 6. Favorites: 36dp remove control, and the confirm overlay has no semantics
**Confirmed** · Overlaps existing #5, extended · `feature/favorites/.../ui/composable/FavoritesScreen.kt:216-232`, `:235-260`

Agreed with the existing report on the 36dp target with no `Role.Button`. The confirmation overlay (the `AnimatedVisibility` block) has a full-card `clickable` with `indication = null` and no role or label, so TalkBack users get a silent, invisible dismiss target covering the card. The "Remove" prompt is not announced when it appears. **Fix:** `IconButton` for the delete control; give the overlay `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` or move the confirmation to an `AlertDialog`.

#### 7. Several places write the status-bar icon colour
**Likely** · Overlaps existing #6 · `shared/core/.../ui/theme/Theme.kt:25`, `feature/root/.../ui/composable/OfflineIndicator.kt:46-69`, `HomeScreen.kt:74`, `SettingsScreen.kt:45`

Agreed. `HomeScreen` and `SettingsScreen` re-wrap content in `AppTheme`, and each `AppTheme` runs a `SideEffect` that writes `isAppearanceLightStatusBars`. The ordering against `OfflineIndicator` depends on runtime composition order. **Fix:** one owner for system-bar appearance, and remove the nested `AppTheme {}` calls.

#### 8. "Live" chip animation runs in every state
**Confirmed** · Overlaps existing #4, extended · `RadioPlayerScreen.kt:332-338`

The existing report describes the per-frame recomposition while playing. It is wider than that: `rememberInfiniteTransition` is created unconditionally, and `pulseAlpha` is read in composition at `:338` even when `status` is `Paused` or `Buffering` (the value is just ignored). So the chip recomposes every frame in all three states for as long as the screen is open. **Fix:** read the value in a `graphicsLayer {}` lambda and create the transition only while `Playing`.

#### 9. Player screen applies only status-bar insets, and no wake mode
**Likely** · Overlaps existing #7 and #8 · `RadioPlayerScreen.kt:140`, `:151`, `:157`, `:185`, `:213`; `playback/PlaybackService.kt:42-48`

Both agreed with the existing report. In landscape with a side navigation bar or a cutout, the back button and controls can sit under them. `setWakeMode(C.WAKE_MODE_NETWORK)` and the `WAKE_LOCK` permission are absent (a search of all Kotlin and XML files found none). Test background playback on a device with the screen off before adding the wake lock.

### Suggestions

#### 10. Favorites grid: `SubcomposeAsyncImage` per item, and mapping plus sorting on the main thread
**Confirmed** (code), **Likely** (impact) · New · `FavoritesScreen.kt:167`; `FavoritesViewModel.kt:24-30`; `domain/usecase/ObserveFavoriteStationsUseCase.kt:15`; `domain/sort/FavoritesSort.kt:14-15`; `FavoriteStationsRepositoryImpl.kt:12`

`SubcomposeAsyncImage` subcomposes each cell, which Coil's docs warn is costly in lazy layouts. A plain `AsyncImage` with `placeholder` and `error` painters would be cheaper. `CoreStationIcon` already uses `AsyncImage`. Separately, the Room flow's `.map { toModel() }`, the sort, and a `lowercase()` allocation per comparison run in the collector's context, which is `viewModelScope` (main). That is fine for a few dozen favorites but grows with the list. **Fix:** `flowOn(Dispatchers.Default)` on the combined flow, and precompute `Collator` sort keys once per item.

#### 11. The station model carries about 30 API fields everywhere
**Confirmed** · New · `shared/storage/.../model/FavoriteStation.kt:3-35`, `data/FavoriteStationEntity.kt:8-41`, `search/data/mapper/SearchMappers.kt:11-42`

Every search result (up to 100 per request) is mapped into a 30-field `FavoriteStation`, and the whole thing is written to Room when favorited. Fields such as `geoLat`, `clickTrend`, `lastLocalCheckTime`, and `hasExtendedInfo` are never read by any screen. That costs memory in `SearchUiState` and disk in `storage.db`, and any future column change needs a migration (the database is at version 1 with `exportSchema = true`, which is good). **Fix:** keep only fields the UI or player reads, and add the rest later with a migration if needed.

#### 12. One hardcoded Radio Browser mirror
**Likely** · New · `shared/api/.../RadioBrowserRetrofitFactory.kt:64`

`BASE_URL = "https://de1.api.radio-browser.info/"`. As I recall, the Radio Browser docs ask clients to discover servers (DNS lookup of `all.api.radio-browser.info`) and spread load, because individual mirrors go down. I did not re-check the docs. With a single host, one mirror outage makes Search and the country list fail for everyone. **Fix:** resolve the server list at startup, or at least fall back to a second host on `IOError`.

#### 13. Exported browsable deep link that nothing handles
**Confirmed** · New (security, low) · `feature/root/src/main/AndroidManifest.xml:15-24`, `RootActivity.kt:87`

The Activity declares an `ACTION_VIEW` + `BROWSABLE` filter for `app://simpleradio`, but `handleIntent` only checks for `ACTION_OPEN_PLAYER` and ignores the URI. So a web page or another app can launch the app through that scheme and nothing useful happens. It is not exploitable today, but it is exposed surface with no purpose. Any app can also send `ACTION_OPEN_PLAYER` to the exported Activity, which only opens the player screen (harmless). **Fix:** remove the filter unless a feature needs it, or implement and validate it.

#### 14. `PlaybackService` is not exported
**Likely** · New · `feature/radio-player/src/main/AndroidManifest.xml:9-16`

The service has `exported="false"` while also declaring the `MediaSessionService` intent filter. In-process controllers and the media notification work, but I believe external controllers (Android Auto, Assistant, and a headset button that restarts a dead process) need the service to be reachable. I did not verify this against current Media3 docs. If the app does not intend to support those, remove the unused intent filter. If it does, test headset-button resume after the process is killed.

#### 15. Media controller never released, and Retry cannot reconnect
**Likely** · Overlaps existing #9 · `RadioPlayerController.kt:39-67`, `:132-138`

Agreed. A search for `.release()` shows the controller's `release()` is never called outside the class itself.

#### 16. Country-selection results live in non-saveable state
**Confirmed** · New · `feature/root/.../ui/navigation/Navigation.kt:60-63`, `FavoritesScreen.kt:78`

`searchCountryResult`, `hasNewSearchCountry`, `settingsCountryResult`, and `hasNewSettingsCountry` use `remember`, while the back stack is restorable (`rememberNavBackStack`, `@Serializable` routes). After recreation or process death the selected country can be lost, or a pending "new selection" flag can be dropped before the receiving screen consumes it. The "Boolean flag plus value" handshake is also easy to get wrong. The same applies to `stationIdToConfirm` in Favorites (`rememberSaveable` would fix it). **Fix:** return results through a Navigation 3 result mechanism or an event channel held in a ViewModel.

#### 17. Search country field is a disabled text field inside a clickable box
**Confirmed** · New · `search/.../ui/composable/SearchScreen.kt:219-249`

TalkBack reads this as a disabled edit field, with no button role and no hint that it opens a selector. **Fix:** give the `Box` `role = Role.Button` and an `onClickLabel`, merge descendants, and set `clearAndSetSemantics` for the inner field. The same pattern applies to the Settings country item if it was built the same way (not re-checked).

#### 18. Error states are not announced, and the mini player shows no error
**Confirmed** · New (partly overlaps the "buffering" bullet in the existing report) · `RadioPlayerScreen.kt:144-161`, `:364-395`; `RadioPlayerBar.kt:143-148`

`ErrorBanner` appears without a live region, so TalkBack users will not hear it. In the mini player, `Error` is rendered as a normal play button (`isPlaying` false), so a failed stream looks like a paused one, and tapping it silently retries via `TogglePlayPause`. **Fix:** `liveRegion = Polite` on the banner, and an error icon or label in the mini player.

#### 19. Offline banner and request gating disagree
**Likely** · New · `shared/core/.../connectivity/ConnectivityNetworkMonitor.kt:45-47`, `shared/api/.../interceptor/NetworkStatusInterceptor.kt:71-81`

The monitor requires `NET_CAPABILITY_VALIDATED` and the interceptor does not (and its Javadoc says that is intentional for VPN kill switches). On a captive portal or an unvalidated Wi-Fi the banner says offline while requests are still attempted and then time out. **Fix:** pick one definition, or document the difference in the banner copy.

#### 20. Legacy AES/CBC decryption path stays in the app
**Confirmed** · New (security, low) · `shared/core/.../crypto/Crypto.kt:16-17`, `feature/settings/.../data/model/SettingsPreferences.kt:59`, `:72-84`

`Crypto` is only used to read old encrypted settings. AES/CBC with PKCS7 has no integrity check, and the key is created on first use. The data is only a theme and a country, so the risk is low. But the dead path adds Keystore access on a decode failure and a catch-all that turns any read error into a `CorruptionException`. **Fix:** set a version after which the migration is removed, and delete `Crypto` then.

#### 21. Navigation-bar icon colour is not tied to the in-app theme on API 26-30
**Likely** · New · `Theme.kt:25`, `RootActivity.kt:41`, `shared/core/.../ui/theme/AppNightMode.kt:42-46`

`RootActivity` is a `ComponentActivity`. Below API 31 the night mode is applied with `AppCompatDelegate`, which only affects `AppCompatActivity`, and `AppTheme` only sets the status-bar appearance. If the user forces Light while the system is Dark (or the reverse), `enableEdgeToEdge()` styles the navigation bar from the system setting, so three-button navigation icons can be unreadable. Not run on a device. **Fix:** also set `isAppearanceLightNavigationBars` in the single owner proposed in finding 7.

#### 22. Lint errors never fail CI
**Likely** · Overlaps existing #12 · `buildSystem/gradle/common-android-base.gradle:72`, `common-app-base.gradle:46`

Agreed. One extra detail: `android_build.yml:36` does run `app:assembleRelease`, so R8 is exercised on release builds, but `checkReleaseBuilds = false` and `abortOnError = false` mean no lint rule can block either workflow.

#### 23. Minor items
**Confirmed** unless noted · New

- `HomeScreen.kt:80`: `HomeTab.entries.associateWith { stringResource(...) }` is rebuilt every recomposition (cheap, but avoidable with `remember`).
- `ConsumeInsetsOutsideBounds.kt:63-73` writes state from `onGloballyPositioned`, so the first frame is laid out with zero consumed insets and then corrected (the KDoc already says so). Check for a one-frame jump in rail mode.
- `BaseApp.kt:63-70` creates an `IMPORTANCE_HIGH` default channel that no code posts to (`showNotification` has no callers), and the Media3 notification uses its own channel.
- `RadioPlayerScreen.kt:585`: `listOf(15, 30, 60)` is allocated on each sheet composition; hoist it to a constant.
- `CountrySelectorViewModel.kt:49-63`: `Retry` does not cancel an in-flight `loadCountries()`, so two loads can race. Sorting uses `lowercase()` (`CountrySelectorRepositoryImpl.kt:19`) where Favorites uses a `Collator`, so accented names sort differently between the two screens.
- `SearchViewModel.kt:89-93` uses `SharingStarted.Lazily`, so upstream collection never stops while the ViewModel lives, unlike the other ViewModels that use `WhileSubscribed(5_000)`.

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
| #8 No wake mode | 9 | Agrees (Likely). |
| #9 Controller never released, Retry cannot reconnect | 15 | Agrees (Likely). |
| #12 Lint never fails CI | 22 | Agrees. Added the release-build detail. |
| #10 Settings model carries UI strings, triplicated enum | not re-listed | Checked: `ThemeOptions(@StringRes label)` at `SettingsPreferences.kt:25-31` is as described. |
| #11 Public types used only in their module | not re-listed | Checked: `RadioBrowserRetrofitFactory.kt:18` and `CountryCacheInterceptor.kt:6` are public. `NetworkStatusInterceptor` is `internal`. |
| Smaller: country-selector state style, `kbps` string, unused core code, modifier chains, `SettingsRepositoryImpl` writes, `POST_NOTIFICATIONS`, buffering button | not re-listed | Not re-verified individually. The `POST_NOTIFICATIONS` declaration at `shared/api/src/main/AndroidManifest.xml:6` and the unconditional `onEach` write at `SettingsRepositoryImpl.kt:52` are as described. |

**New in this report (14):** findings 1, 2, 10, 11, 12, 13, 14, 16, 17, 18, 19, 20, 21, and 23 (a group of minor items).

## Checked and fine

- **Network:** only `https://` stream and favicon URLs are accepted (`SearchMappers.kt:10`, `:15`), which avoids cleartext traffic. Timeouts are set. The HTTP cache is in `cacheDir`.
- **Backup:** `allowBackup="false"` and `data_extraction_rules.xml` excludes every domain from cloud backup and device transfer.
- **Build:** release has `debuggable = false`, `minifyEnabled = true`, and `shrinkResources = true`. Chucker uses the no-op artifact in release. Timber is planted only in debug builds.
- **Components:** `PlaybackService` is not exported. Foreground-service permissions and type are declared. Both `PendingIntent`s use `FLAG_IMMUTABLE`.
- **Secrets:** no keystore, `.env`, or `google-services` file names are tracked, and signing values come from Gradle properties. File contents were not scanned for secrets.
- **Storage:** Room has an exported schema and no destructive fallback. DataStore has corruption handling.
- **Compose and flows:** lazy lists use stable keys, screens collect with `collectAsStateWithLifecycle`, and the network callback is unregistered in `awaitClose`. No `GlobalScope` or `runBlocking` was found in production code.
- **Visibility:** ViewModels, use cases, and repository implementations are `internal`.

## Limits

- One reading pass by one agent. Nothing was built, run, linted, profiled, or tried on a device, so every runtime claim is marked Likely.
- Contrast ratios in finding 1 were computed by hand from the hex values.
- Claims about Radio Browser (finding 12), Media3 export behaviour (14), and Coil (10) come from memory and were not checked against current documentation.
- Branch protection and how CI reports are read were not visible.
- This is a starting point for triage, not a decision about what to merge.
