# ADR 0005: Encrypted Preferences with a Keystore-backed Tink Cipher

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** Architecture Team

---

## Context

The app keeps four small preference stores:

| Store | Kind | Content |
| --- | --- | --- |
| `settings_preferences` | DataStore | Theme and default country |
| `favorites_sort_preferences` | DataStore | Favorites sort criterion and direction |
| `app_night_mode` | SharedPreferences | A copy of the theme, read before Koin starts to avoid a theme flash |
| `radio_player_permissions` | SharedPreferences | Removed together with the notification permission prompt (see below) |

Older builds stored settings encrypted with AES/CBC and later moved to plaintext JSON, which needed a legacy decryption path and a DataStore migration. The first release is not out yet, so the goal is to write everything encrypted from the start and never need a migration to add encryption later.

## Decision

- **One cipher for every preference store.** `DataCipher` (`:shared:core`, `core/base/crypto`) encrypts and decrypts bytes with associated data. `DataCipherProvider` builds it lazily, behind a lock, and is also bound in Koin. It is needed before Koin starts (`AppNightModeManager.applySaved`), and two first builds racing each other would each create a key set and lose the data written with the one that is overwritten.
- **Tink AES-256-GCM, wrapped by the Android Keystore.** The key set lives in a private preferences file; the master key never leaves the Keystore. Tink ciphertext starts with a key id, so keys can be rotated later without changing the file format. `androidx.security:security-crypto` is deprecated and a hand-written AES/CBC has no integrity check, so neither was used.
- **DataStore:** `EncryptedJsonSerializer<T>` (`:shared:storage`) stores any `@Serializable` type as encrypted JSON. `SettingsPreferences` and the favorites sort preference both use it. The favorites sort moved from the Preferences DataStore to a typed one for that reason.
- **SharedPreferences:** `EncryptedValueStore` (`:shared:core`) encrypts each value and keeps the key readable.
- **Associated data is the file or `<store>/<key>` name**, so a ciphertext cannot be copied to another place and still decrypt.
- **Unreadable data falls back to the defaults, it never crashes the app.** A tampered or truncated file, a plaintext file from an older build, or a replaced key is reported as a `CorruptionException` and the DataStore corruption handler restores the defaults. `EncryptedValueStore` reads such a value as missing. A write that cannot be encrypted fails with an `IOException`, which the repositories already treat as a disk error.
- **A lost Keystore key is recovered, not fatal.** If the key set cannot be unwrapped, `DataCipherProvider` deletes it and the master key and creates new ones once. Everything written with the old key is unreadable anyway, and failing forever would leave every preference unwritable.
- **No migration from older formats.** Plaintext files written by earlier dev builds simply reset to the defaults once.
- **Tests do not touch the Keystore.** Unit tests on the JVM use `FakeDataCipher` (`:shared:testing`), which keeps the failure modes of a real cipher (tampering, other associated data, a replaced key), and `TinkDataCipherTest` runs the real Tink primitive with an in-memory key set.

The Room database with the favorite stations is not a preference and is not encrypted.

## Consequences

- Adding a preference store means using `EncryptedJsonSerializer` or `EncryptedValueStore`, not `preferencesDataStore` or plain `getSharedPreferences`.
- The night mode copy is read on the main thread before the first frame, so a cold start now unwraps the key set from the Keystore there. This was not measured; if it shows up in startup traces, the cache can be dropped on API 31+, where `UiModeManager.setApplicationNightMode` persists the choice itself.
- `tink-android` adds about 1 MB to the APK.
- Existing dev installs lose their saved preferences once.

## Notification permission

`POST_NOTIFICATIONS` is declared in `:shared:api` and the app does not ask for it. Android 13 exempts notifications that belong to a media session from the runtime permission. Checked on an API 34 emulator with the permission denied: playback runs in the foreground service and the media controls (pause, previous, next) show in the quick-settings media card. The lock screen and Android Auto were not checked. An earlier commit added a one-time prompt (review finding 26); it was reverted, together with the preference flag it stored.
