# ADR 0007: R8 Keep Rules We Must Not Remove

- **Status:** Accepted
- **Date:** 2026-12-20
- **Deciders:** Architecture Team

---

## Context

Release builds run R8 in full mode (`minifyEnabled` and `shrinkResources` in `common-app-base.gradle`). Debug builds do not, so a missing keep rule only shows up in a release build, at runtime, as a crash.

That happened in 1.0.0-beta05. Commit `201dbe4` narrowed the keep rules to let R8 shrink more, and removed `-keep class arrow.core.** { *; }`. `arrow.core.Either` was then renamed (`kt0` in the mapping) and R8 stripped its generic signature. Retrofit reads `Either<CallError, T>` from the `Continuation` parameter of the suspend service methods, saw a raw `Either`, and the Arrow call adapter threw `Return type must be parameterized as Call<ErrorBody, ResponseBody>`. Every search and country request crashed the app.

Nothing in the build, the lint or the unit tests can notice that. The rules are only safe to narrow if the reason each one exists is written down.

## Decision

The keep rules we own are in three files. Each rule below has a reason, and each one needs a release build and a manual check before it is removed or narrowed.

### `shared/api/proguard-rules.pro`

| Rule | Why it must stay | What breaks without it |
|------|------------------|------------------------|
| `-keepattributes Signature, InnerClasses, EnclosingMethod` | Retrofit reads generic types by reflection. | Retrofit cannot build any call adapter or converter. |
| `-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault` | Retrofit reads `@GET`, `@Query` and their defaults by reflection. | Requests are built without their path or query. |
| `-if interface * { @retrofit2.http.* <methods>; }` + `-keep,allowobfuscation interface <1>` | Service interfaces are created with a `Proxy`, so R8 sees no implementers and replaces them with `null`. | The service is `null` or the proxy cannot be created. |
| `-keep,allowobfuscation,allowshrinking` for `retrofit2.Call`, `retrofit2.Response` and `kotlin.coroutines.Continuation` | R8 full mode strips generic signatures from classes that are not kept. Suspend functions carry their return type in the `Continuation` parameter. | `Call<kt0>` instead of `Call<Either<...>>`, the beta05 crash. |
| **`-keep,allowobfuscation,allowshrinking class arrow.core.Either`** | Same reason as the line above. Every service method returns `Either<CallError, T>`. | The beta05 crash: `Unable to create call adapter for retrofit2.Call<kt0>`. |
| `-keep class arrow.retrofit.adapter.** { *; }` | The Arrow call adapter and its `networkhandling` types (`CallError` and the rest of the error hierarchy) are created and inspected by reflection. | The adapter is not found, or error mapping fails. |
| `-keep class ...api.radiobrowser.model.** { *; }` | These are the JSON models. The kotlinx.serialization consumer rules keep their serializers, but the fields and names must also stay stable. | Parsing fails or fields stay empty. |
| `-keep class retrofit2.** { *; }` | Kept deliberately broad, as in the Retrofit rules we started from. | Not known to be needed, so it is not worth finding out. |

### `app/proguard-rules.pro`

- **`LocalLifecycleOwner` rule.** Fixes `CompositionLocal LocalLifecycleOwner not present` in Compose.
- **`-keepattributes SourceFile,LineNumberTable`.** Release stack traces keep file names and line numbers, so they can be decoded with the mapping. The crash report the app asks the user to email is a release stack trace.
- **`-printconfiguration`.** Writes the merged configuration to `app/build/reports/proguard/proguard-merged-config.txt`. It is the place to check what a library already ships before adding a rule.

### What we do not write rules for

The libraries ship their own consumer rules, and the merged configuration confirms them: kotlinx.serialization (serializer lookup and `Companion`), Room (`RoomDatabase` constructors), Tink and the shaded protobuf (`GeneratedMessageLite` fields), DataStore and Koin. We do not duplicate them. `shared/storage/proguard-rules.pro` only keeps `RoomDatabase` subclasses. Its Room entities and DAOs are referenced by generated code, and its `@Serializable` preference types rely on the kotlinx.serialization consumer rules. The blanket `storage.**` keep was removed in `201dbe4` and has not been checked on a release build yet, which is the first thing to try with the steps below.

### Rules for changing the rules

1. **A blanket keep is narrowed only with proof.** Narrowing for size is a valid goal, but it needs a release build and the check below, not only a green CI.
2. **Every new reflective dependency gets a rule and a line in this ADR.** The same goes for a new service return type that is generic (`Either`, `Result` and the like).
3. **Explain a rule next to it.** A keep rule without a comment looks like dead code and gets deleted.
4. **Check the merged configuration before adding a rule.** If the library already ships it, do not copy it.

### How to check a change to the rules

1. `./gradlew :app:assembleRelease`
2. Install the release APK and use the app: search by name, open the country selector, play a station, add and sort favorites, change a setting and restart. Each of those goes through a different reflective path (Retrofit and Arrow, kotlinx.serialization, Room, encrypted DataStore).
3. To check a signature without a device, find the obfuscated name in `app/build/outputs/mapping/release/mapping.txt` (`arrow.core.Either -> kt0`) and look in the dex for its parameterized form (`strings classes.dex | grep 'Lkt0<'`). It is missing when the signature was stripped.

## Consequences

- **The release build keeps working with Arrow and Retrofit.** `Either` can still be shrunk and renamed, only its signature is kept.
- **Narrowing gets slower on purpose.** A change to a `.pro` file needs a manual release check, which no automated test replaces today.
- **Release stack traces are obfuscated, and CI does not keep the mapping.** The `android_build.yml` workflow does not upload `mapping.txt`, so a trace from a user cannot be decoded after the build is gone. This is a known gap, and the next step is to upload `app/build/outputs/mapping/release/mapping.txt` with each release APK.
- **No automated guard yet.** A smoke test that runs one request against the minified build would catch the next missing rule. It is not part of this decision.
