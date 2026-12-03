# Favorites Sorting — Design

Date: 2026-12-03
Status: Approved by the author, with the scope change below (all API fields stored)

## Intent

Users with many favorite stations cannot find them quickly. Let the user choose how the favorites list is ordered. The choice lives in Settings and applies everywhere the favorites list is shown.

The app also stores the full station data returned by the Radio Browser API when a station is added to favorites. This makes the data available for future features without another API call.

## Goals

- A "Favorite stations sorting" section in Settings with three criteria:
  - Name
  - Votes
  - Most recently added
- A direction control (ascending or descending) that applies to the selected criterion.
- The selected criterion and direction are persisted and survive app restarts.
- The default is "Most recently added, descending" (newest first).
- The favorites list always follows the persisted choice. It has no sort control of its own.
- When a station is added to favorites, store every field the Radio Browser API returns for it, except `geo_distance`, plus the time it was added to favorites.

## Non-goals

- Sorting search results.
- Sorting by country or any other option not listed above. These are parked for later.
- Filtering. Sorting only reorders the same stations.
- Refreshing any stored value for favorites that are already saved. Values are a snapshot from the moment the station was added.
- Storing `geo_distance`. It only appears in location searches, which the app does not use.
- Database migrations. The app is in development. New fields are added directly, and installed builds are reinstalled when needed.

## Anti-goals

- A sort control or indicator on the favorites screen itself.
- Fetching any station data from the network when the favorites list is shown or sorted. Favorites must work offline.
- Changing the existing "most recently added" behavior of the favorites list.

## Constraints

- Follow the project's architecture and conventions in `AGENTS.md` (MVI, Arrow `Either`, Koin, Room, DataStore, `internal` visibility rules).
- Feature modules must not depend on each other. The sort preference is shared through a shared module.
- Each new user-facing string must be added to every language the project supports: English (default), Spanish (`values-es`), and Catalan (`values-ca`).
- No Room migration. The database version is not bumped and no migration code is written. The Room schema file is regenerated for the new columns.
- App settings (`SettingsPreferences`) stay JSON in DataStore. The favorites sort preference uses DataStore Preferences with two enum-name keys, a deliberate choice because it is a flat, two-value preference. Unknown or missing values fall back to the defaults.

## Current state

- `RadioStationApiModel` (`shared/api`) reads a subset of the fields the Radio Browser API returns (`stationuuid`, `name`, `url_resolved`, `favicon`, `codec`, `bitrate`, `country`). The search already requests `order=votes`.
- `FavoriteStation` (`shared/storage/.../model`) has `id`, `name`, `streamUrl`, `faviconUrl`, `codec`, `bitrate`, `country`.
- `FavoriteStationEntity` (`shared/storage/.../data`) stores those fields and `added_at`.
- `FavoriteStationDao.observeAll()` already orders by `added_at DESC`.
- `SettingsPreferences` (`feature/settings`) holds the theme and default country, and is stored in DataStore.
- `ObserveFavoriteStationsUseCase` lives in `feature/favorites`.

## Design

### Station fields

The Radio Browser API returns these fields for each station. Each one is stored when the station is added to favorites, except `geo_distance`.

| API field | Type | Notes |
|---|---|---|
| `changeuuid` | String | |
| `stationuuid` | String | Already stored as `id` |
| `serveruuid` | String? | |
| `name` | String | Already stored |
| `url` | String? | Station's own URL |
| `url_resolved` | String | Already stored as `streamUrl` |
| `homepage` | String? | |
| `favicon` | String? | Already stored as `faviconUrl` |
| `tags` | String? | |
| `country` | String? | Already stored |
| `countrycode` | String? | |
| `iso_3166_2` | String? | |
| `state` | String? | |
| `language` | String? | |
| `languagecodes` | String? | |
| `votes` | Int? | |
| `lastchangetime_iso8601` | String? | ISO 8601 form only |
| `codec` | String? | Already stored |
| `bitrate` | Int? | Already stored |
| `hls` | Boolean? | Converted from 0/1 |
| `lastcheckok` | Boolean? | Converted from 0/1 |
| `lastchecktime_iso8601` | String? | ISO 8601 form only |
| `lastcheckoktime_iso8601` | String? | ISO 8601 form only |
| `lastlocalchecktime_iso8601` | String? | ISO 8601 form only |
| `clicktimestamp_iso8601` | String? | ISO 8601 form only |
| `clickcount` | Int? | |
| `clicktrend` | Int? | |
| `ssl_error` | Boolean? | Converted from 0/1 |
| `geo_lat` | Double? | |
| `geo_long` | Double? | |
| `has_extended_info` | Boolean? | |

Dates are stored in the ISO 8601 form only, for example `2026-12-02T08:58:59Z`. The non-ISO duplicates are not stored.

Every new field is nullable with a default of `null`, so existing constructor calls keep compiling.

### Favorite timestamp

The time a station was added to favorites is stored as `addedAt`. The entity already has the `added_at` column, and the model gets `addedAt` as well.

### Data

1. `RadioStationApiModel`: add every field in the table above, with the `@SerialName` the API uses. Map `url`, `homepage`, and the others the same way.
2. `FavoriteStation`: add every field in the table above, after the existing fields, plus `addedAt`.
3. `FavoriteStationEntity`: add a column for each field, using snake_case names that match the API.
4. `StorageDatabase`: keep `version = 1`, no migration. Installed builds are reinstalled.
5. Mapping: the search mapper copies every field into `FavoriteStation`. The entity mappers copy every field both ways. The existing filter that requires an `https` `url_resolved` stays.

### Sort preference (shared)

6. Add a `FavoritesSortCriterion` enum with `NAME`, `VOTES`, `ADDED_AT`, and a `FavoritesSortDirection` enum with `ASCENDING` and `DESCENDING`.
7. Store the criterion and direction in a small preferences repository in a shared module. Feature modules read and write it through a public interface. The default is `ADDED_AT` and `DESCENDING`.
8. The Settings feature and the Favorites feature both depend on that shared interface. Neither depends on the other.

### Sorting

9. `ObserveFavoriteStationsUseCase` combines the favorites flow with the sort preference flow and sorts in memory.
10. `ADDED_AT` uses `addedAt`. `NAME` ignores case and accents. `VOTES` sorts by vote count.
11. Stations with no vote count always go last, in both directions.
12. Name ties are always broken A–Z, in both directions.

### Settings UI

13. A new section in Settings titled "Favorite stations sorting". It shows the three criteria as a radio list, with the selected one marked. Tapping a row selects it.
14. Below the list, a label "Sentido" (English "Sort order", Catalan "Sentit") and a two-segment control switch between ascending and descending for the selected criterion.
15. The direction control's labels match the criterion: for Name, "A–Z" and "Z–A"; for Votes, "Most votes first" and "Fewest votes first"; for Most recently added, "Newest first" and "Oldest first".
16. Selections are saved immediately.
17. Labels for the criteria, the direction options, and the section title are added to `values`, `values-es`, and `values-ca`.

### Favorites UI

18. No change to the favorites screen layout. It renders the list it receives in the order the use case gives it.

## Behavior notes

- Stored values are a snapshot from the moment the station was added. They are not updated later.
- Stations added before this change are not in the database after reinstall. No upgrade path is provided.
- Release: this change ships as version `1.0.0-beta02` (`buildSrc/src/main/java/AppVersion.kt`). The version name comes from `AppVersion.NAME`. The `versionCode` is still `1000000`, computed from major, minor, and build, so a Play Store upload needs a higher `versionCode` before it is accepted.
- Release notes must say that installed beta01 builds need reinstalling, because there is no migration.

## Tests

- Repository: adding a station stores every field, including `addedAt`, and the values read back match.
- Mapper: the search mapper copies every field from the API model.
- Use case: each criterion in both directions, the default, nulls last in both directions, and name ties always A–Z.
- Shared preference repository: the criterion and direction are persisted and read back, and the default is used when nothing is stored.
- Settings ViewModel: changing the criterion or direction updates the preference.
- Favorites ViewModel: the favorites state follows changes to the persisted preference.
- Screenshot or preview coverage for the new Settings section, if the project already snapshots Settings.

## Left to the builder

- Exact name and module for the shared sort-preference module, following the existing `shared/*` layout.
- Exact Compose components for the settings section, following the existing Settings screens.
- Exact names for enums and string keys, following project naming conventions.
- The `@SerialName` values for the API model, and the Kotlin property names, following the existing style.
- Whether `bitrate`, `clickcount`, and `clicktrend` are read as `Int` or `Long`. The API returns integers.
