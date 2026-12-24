# AGENTS.md - AI Coding Agent Guidelines

Simple Radio: multi-module Android internet radio app using Kotlin, Jetpack Compose, and MVI architecture with Arrow for functional programming.

**Tech Stack:** Kotlin 2.4.20 | Compose BOM 2026.05.01 | Koin 4.2.2 | Arrow-kt 2.2.3 | Retrofit | Tink 1.24.0 | JUnit 5 | Roborazzi

## Git & Commit Rules
- **Conventional Commits:** All commit messages must follow the [Conventional Commits v1.0.0](https://www.conventionalcommits.org/en/v1.0.0/) specification:
  - **Structure:** `<type>[optional scope]: <description>`
  - **Types:**
    - `feat:` A new feature
    - `fix:` A bug fix
    - `docs:` Documentation only changes
    - `refactor:` Code changes that neither fix a bug nor add a feature
    - `build:` Changes that affect the build system or external dependencies (e.g., Gradle, version catalog, AGP)
    - `test:` Adding missing tests or correcting existing tests
    - `ci:` Changes to CI configuration files and scripts
    - `chore:` Other changes that don't modify src or test files
  - **Breaking changes:** Append `!` after type/scope (e.g., `feat!: ...`) or add `BREAKING CHANGE:` in footer.

## High-Signal Workflows & Commands

**CI Validation (Run before committing):**
```bash
./gradlew ktlintCheck                      # Run ktlint code formatting check
./gradlew lintDebug                        # Run Android Lint (includes Compose & structured-coroutines rules)
./gradlew koverHtmlReportDebug             # Run all unit tests + coverage (used in CI)
```

**Android Lint & Structured Coroutines:**
- **All modules:** `./gradlew lintDebug`
- **Single module:** `./gradlew :feature:search:lintDebug`
- **Report locations:** `<module>/build/reports/lint/lint-results.html`

**Testing & Screenshots:**
- **Run module test:** `./gradlew :feature:search:testDebugUnitTest`
- **Single test class:** `./gradlew :feature:search:testDebugUnitTest --tests "*.SearchViewModelUnitTests"`
- **Screenshot tests (Roborazzi):**
  - Verify: `./gradlew verifyRoborazziDebug`
  - Record new baselines: `./gradlew recordRoborazziDebug`

**Formatting (Auto-fix):**
```bash
./gradlew ktlintFormat
```

## Architecture & Code Conventions

### MVI & Functional Programming
- **BaseViewModel:** Feature ViewModels with complex interactive screens and event pipelines extend `com.alxnophis.simpleradio.core.ui.viewmodel.BaseViewModel<Event, State>`. Override `handleEvent(event: Event)` to process actions.
- **StateFlow with `stateIn` (Standard ViewModel):** Simpler ViewModels or root/orchestration ViewModels that derive and combine reactive state directly from flows/repositories (such as `SettingsViewModel` and `RootViewModel`) use standard Android `androidx.lifecycle.ViewModel` with `stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = ...)` rather than `BaseViewModel`.
- **Error Handling:** Use Arrow's `Either<Error, Data>`. Domain errors are modeled as sealed interfaces (e.g., `SearchError`). Avoid throwing exceptions for business logic; use `.mapLeft` / `.fold`.
- **Preferences are encrypted:** persist preferences with `EncryptedJsonSerializer` (DataStore, `:shared:storage`) or `EncryptedValueStore` (SharedPreferences, `:shared:core`), both backed by `DataCipher`. Do not use `preferencesDataStore` or plain `getSharedPreferences`. Data that cannot be read falls back to the defaults, and tests use `FakeDataCipher` from `:shared:testing`. See ADR 0005.
- **State Management:** Use Arrow Optics (`@optics` + `updateCopy`) for complex immutable state updates in ViewModels, preferring this over standard data class `copy()` methods.
  ```kotlin
  _uiState.updateCopy {
      FeatureUiState.status set FeatureStatus.Loading
      FeatureUiState.items set items.toImmutableList()
  }
  ```
- **Testing:** 
  - Test flow state emissions using **Turbine** (`viewModel.uiState.test { awaitItem() shouldBeEqualTo ... }`).
  - Use BDD naming conventions for test methods: ``@Test fun `GIVEN ... WHEN ... THEN ...`()``.
  - Use the Object Mother pattern (e.g., `RadioStationMother`) for creating test fixtures.

### Adaptive UI (landscape, tablets, Chromebooks)
- **Side layout rule:** use `rememberShouldUseSideLayout()` from `:shared:core` (`width > height || width >= 600.dp`) to choose between the portrait layout and the side layout. Home uses it to pick the bottom bar or the left navigation rail, and Search uses it to pick the stacked layout or the two-pane layout. Do not duplicate the rule or compare orientation directly.
- **Floating mini player:** `HomeScreen` draws the mini player over the tab content and publishes its height through `LocalBottomOverlayPadding` (`:shared:core`), which is 0.dp when there is no player or when the keyboard is open. Scrollable lists must add it to their bottom padding.
- **Insets:** the `NavigationSuiteScaffold` content slot consumes only part of the navigation insets, so `HomeScreen` consumes the rest with `consumeInsetsOutsideBounds()`. Screens inside `Home` keep using `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)`.
- **Previews and tests:** annotate screen previews with `@FormFactorPreviews` (Phone, Phone landscape, Tablet, Desktop). Layout tests assert real node bounds, not only that something is displayed. Record portrait screenshot baselines before changing a layout and check that they stay byte-identical.

### Project Structure (Module Types)
The application is structured into three main types of modules to enforce separation of concerns:
- **`:app`**: The application shell. Wires everything together and initializes DI (Koin). The root navigation graph lives in `:feature:root`. Should contain minimal business logic.
- **`:feature:*`**: Independent, vertical feature slices (`:feature:root`, `:feature:home`, `:feature:favorites`, `:feature:search`, `:feature:radio-player`, `:feature:settings`). Each contains its own UI, Domain, and Data layers. **Rule:** Feature modules should generally not depend on other feature modules.
- **`:shared:*`**: Foundational, horizontal libraries (`:shared:core`, `:shared:api`, `:shared:kotlin`, `:shared:storage`, `:shared:testing`). Contains cross-cutting concerns, base classes, networking setup, and UI theme components used by features.

### Visibility Restrictions
  - ViewModels, UI components, Use Cases, and Repository Implementations must be `internal`.
  - Repository interfaces can be `public` to serve as a cross-module API.

### Style
- **Source of truth:** ktlint rules and editor settings live in `.editorconfig`. Check with `./gradlew ktlintCheck`; do not duplicate rules here.
- **Line length:** 150 chars (`max_line_length` in `.editorconfig`).
- **Imports (convention, not enforced by ktlint):** No wildcard imports. Group imports alphabetically:
  1. Android (`android.*`, `androidx.*`)
  2. Third-party (`arrow.*`, `kotlinx.*`, `org.koin.*`, etc.)
  3. Project imports (`com.alxnophis.simpleradio.*`)
- **Compose modifiers (convention, not enforced by ktlint):** A `Modifier` chain with two or more calls goes one call per line, so each parameter is easy to read and diffs stay small. A single call stays inline.
  ```kotlin
  Column(
      modifier =
          Modifier
              .padding(innerPadding)
              .fillMaxSize(),
  ) { ... }

  Box(modifier = Modifier.fillMaxSize()) { ... }
  ```
- **Comments (convention, not enforced by ktlint):** Do not comment by default; prefer code and names that explain themselves. Add a comment only when:
  - The code is not self-explanatory.
  - Code is repeated on purpose, for a sound reason or to keep an order, and the comment says which.
  - It refers to another part of the codebase in a way that would be unclear without it.
  - It works around how a library or Android behaves, so nobody "simplifies" it and breaks it.
  - It records a temporary decision that has consequences, and the comment says when it stops applying.
  - A warning is silenced with `@Suppress` or `@SuppressLint`, and the comment says why it is safe to ignore.
- **Naming:**
  - Function naming rule is exempt for `@Composable` and `@Test` functions (`.editorconfig`).
  - ViewModels: `{Feature}ViewModel`
  - Repositories: `{Feature}Repository` / `{Feature}RepositoryImpl`
  - UseCases: `{Action}{Entity}UseCase`
