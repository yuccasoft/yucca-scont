# Adding Lottie Animations

Yucca identifies animations with stable logical IDs. A file name or remote URL is never a public animation identifier. The initial supported format is Lottie JSON (`lottie-json`).

Registering an animation declares its ID, version, source, metadata and location. Physically adding the JSON means placing it under `app/src/main/assets/` for a bundled animation or uploading it to the configured asset server for a downloaded animation. Both steps are required.

## Workflow A: Add a Bundled Animation

This workflow uses the real example `yucca.character.waving`.

### 1. Add the JSON to the APK

Place the exported Lottie file at:

```text
app/src/main/assets/animations/characters/yucca/waving.json
```

A minimal valid Lottie structure is:

```json
{
  "v": "5.12.2",
  "fr": 24,
  "ip": 0,
  "op": 24,
  "w": 128,
  "h": 128,
  "nm": "Yucca waving",
  "ddd": 0,
  "assets": [],
  "layers": [
    {
      "ddd": 0,
      "ind": 1,
      "ty": 4,
      "nm": "Waving arm",
      "sr": 1,
      "ks": {
        "o": {"a": 0, "k": 100},
        "r": {"a": 1, "k": [
          {"t": 0, "s": [-12], "e": [12]},
          {"t": 12, "s": [12], "e": [-12]},
          {"t": 24, "s": [-12]}
        ]},
        "p": {"a": 0, "k": [64, 72, 0]},
        "a": {"a": 0, "k": [0, 22, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [],
      "ip": 0,
      "op": 24,
      "st": 0,
      "bm": 0
    }
  ]
}
```

The checked-in `waving.json` includes visible shape data. The structure above is the compact schema used to explain the required root fields and animated rotation; export the complete animation from Lottie-compatible authoring software for production use.

### 2. Register the stable ID

Add an explicit entry to `AnimationBundledCatalog.create()`:

```java
AnimationAsset.bundled(
    "yucca.character.waving",
    1,
    AnimationFormat.LOTTIE_JSON,
    "animations/characters/yucca/waving.json",
    Map.of("category", "characters", "preview", "yucca"),
    null,
    0
)
```

The asset path in this registration points to the physical APK asset. Other features reference only `yucca.character.waving`.

The checked-in registration already exists. Increment its version if the bundled visual is changed in a later application release. A downloaded catalog entry with the same ID is rejected; downloaded assets never override bundled registrations.

### 3. Reference it from application code

In a Presentation Queue request:

```java
presentations.enqueueAction(
    PresentationRequest.action(payloadJson)
        .accountScope(accountId)
        .destination(MainSection.PROFILE.name())
        .animationId("yucca.character.waving")
        .build()
);
```

The presentation registry asks `AnimationAssetRepository.preload(...)`, resolves the bundled asset directly from the APK, and passes the stream to the Lottie renderer. No copy is written to application storage.

For direct asset use:

```java
AnimationAssetRepository repository = AndroidAnimationRepositoryFactory.create(context);
Future<AnimationResult<ResolvedAnimationAsset>> resolved =
    repository.preload("yucca.character.waving");
```

Call `Future.get()` from a background thread, never the main thread.

### 4. Preview and test offline

1. Install a debug build with `./gradlew :app:installDebug`.
2. Trigger a queue entry whose `animationId` is `yucca.character.waving`.
3. Use Android Studio's Network Inspector or device settings to disable networking.
4. Relaunch the presentation. The bundled asset must still resolve and play.
5. Run the bundled asset instrumentation test:

```shell
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.yuccasoft.yuccascont.animation.BundledAnimationAssetsTest
```

## Workflow B: Add a Downloaded Animation

This workflow uses `yucca.effect.confetti`.

### 1. Upload the JSON

Export the Lottie JSON as `confetti-v1.json` and upload it over a controlled release process to an HTTPS server. The URL is server configuration, not an application constant. Do not upload ZIP, SVG, JavaScript, HTML or `.lottie` files for this implementation.

Example location:

```text
https://assets.example.invalid/animations/effects/confetti-v1.json
```

`.invalid` is illustrative and must not be used in a deployment.

### 2. Calculate SHA-256 and size

```shell
sha256sum confetti-v1.json
stat --printf='%s\n' confetti-v1.json
```

Use lowercase hexadecimal output from `sha256sum`. The checksum is strongly recommended. The size is required by the catalog and is also checked against the declared maximum download limit.

### 3. Add the remote catalog entry

Publish a versioned catalog at a configurable HTTPS URL:

```json
{
  "schemaVersion": 1,
  "animations": [
    {
      "id": "yucca.effect.confetti",
      "version": 1,
      "format": "lottie-json",
      "source": "downloaded",
      "url": "https://assets.example.invalid/animations/effects/confetti-v1.json",
      "sha256": "REPLACE_WITH_64_LOWERCASE_HEXADECIMAL_CHARACTERS",
      "size": 18000,
      "metadata": {
        "category": "effects",
        "title": "Celebration confetti"
      }
    }
  ]
}
```

The parser accepts only one entry per stable ID, requires HTTPS, rejects unsupported formats, validates the SHA-256 shape and enforces the configured maximum file size. It never uses the remote URL as a filesystem path.

### 4. Configure catalog discovery

Set the URL before constructing the Android repository. No production URL is embedded in Yucca:

```java
AnimationAssetConfiguration configuration = new AnimationAssetConfiguration(context);
AnimationResult<URI> configured = configuration.setCatalogUrl(catalogUrl);
AnimationAssetRepository repository = AndroidAnimationRepositoryFactory.create(context);
```

Only an HTTPS URL is accepted. `AnimationAssetConfiguration` persists the setting in private SharedPreferences. Recreate/restart the repository after changing it.

Catalog refresh is explicit:

```java
Future<AnimationResult<AnimationCatalog>> refresh = repository.refreshCatalog();
```

A refresh failure returns a typed result and leaves the previous cached catalog and installed assets unchanged.

### 5. Discover, download and cache

After refresh:

```java
Future<AnimationResult<ResolvedAnimationAsset>> preload =
    repository.preload("yucca.effect.confetti");
```

`preload` resolves an installed file when present or downloads the catalog version. Downloads are private, bounded and temporary until structural JSON validation and optional SHA-256 verification pass. A validated file is installed with a same-directory atomic rename in:

```text
noBackupFilesDir/animations/effects/yucca.effect.confetti-v1.json
noBackupFilesDir/animations/catalog.json
noBackupFilesDir/animations/installed.json
```

Concurrent preload calls for the same ID share one active download. A failed download deletes its temporary file and leaves the previous valid installed version available.

### 6. Reference the downloaded animation

Use only its stable ID:

```java
PresentationRequest.notification(new JSONObject()
        .put("title", "Achievement unlocked")
        .put("body", "Nice work")
        .toString())
    .animationId("yucca.effect.confetti")
    .build();
```

The Presentation Queue schedules the request. Asset resolution, downloading and Lottie rendering remain separate concerns.

### 7. Publish a new version safely

1. Upload a new immutable file, for example `confetti-v2.json`.
2. Calculate the new SHA-256 and size.
3. Change the catalog entry version to `2` and point `url` to the new immutable file.
4. Publish the catalog after the new JSON is available.
5. The application refreshes metadata. It downloads only when the installed version differs.
6. If validation, checksum, storage or networking fails, the installed v1 remains resolvable.

Do not reuse or overwrite a URL for a different version. Keep old files available until the active release has migrated or an explicit asset-retention policy is introduced.

## Error Results

`AnimationResult` reports typed failures such as unknown ID, missing asset, invalid catalog/JSON/checksum, oversized file, download/cancellation/storage failure, collision and unsupported feature. The presentation layer may continue without Lottie or mark the visual as failed according to its existing policy; the queue never receives Activity, View or Lottie objects.
