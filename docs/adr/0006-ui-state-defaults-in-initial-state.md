# ADR 0006: UiState Default Values Live in `initialState`

- **Status:** Accepted
- **Date:** 2026-12-20
- **Deciders:** Architecture Team

---

## Context

A `UiState` data class can say what its starting values are in two places: as default parameter values in the primary constructor, and in the `initialState` of its companion object. When both are used, a reader has to look in two places to know what the screen shows before the first emission. The class also becomes easy to build by accident.

The ViewModels that derive `uiState` with `stateIn` (see ADR 0004) build the state with the constructor and take their initial value from `initialState`. With constructor defaults, a field that is added later and forgotten in that mapping still compiles. It silently keeps its default, and nothing in the code review shows it.

## Decision

1. When a `UiState` has an `initialState`, every default value is written there. The data class parameters have no default values.
2. Code that needs a state close to the initial one starts from it with `copy` (`RootUiState.initialState.copy(isReady = true)`) instead of relying on omitted constructor arguments.
3. A `UiState` without an `initialState` may keep defaults in its constructor. When a ViewModel needs an initial value for it, add an `initialState` and move the defaults there.

```kotlin
internal data class RootUiState(
    val themeOption: ThemeOptions,
    val isOnline: Boolean,
    val isReady: Boolean,
    val pendingCrashReport: String?,
) : UiState {
    companion object {
        val initialState =
            RootUiState(
                themeOption = ThemeOptions.SYSTEM,
                isOnline = true,
                isReady = false,
                pendingCrashReport = null,
            )
    }
}
```

## Consequences

- **One place for the starting values.** To know what a screen shows first, read `initialState`.
- **The compiler catches forgotten fields.** Adding a field to a `UiState` breaks every constructor call that does not set it, so the ViewModel mapping and the tests must decide its value.
- **Tests are a little longer.** Expected states use `initialState.copy(...)` or list every field.
- **Existing code.** `RootUiState` follows this rule. `SettingsUiState` and `HomeUiState` still declare constructor defaults and are migrated when they are next changed. This ADR does not ask for a separate migration.

## Alternatives considered

- **Constructor defaults only, with `initialState = State()`.** Short, but it is the situation described above: the defaults are implicit and a forgotten field is not noticed. Rejected.
- **Defaults in both places.** Two sources of truth that can drift apart. Rejected.
