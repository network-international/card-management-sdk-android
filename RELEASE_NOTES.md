# Android Card Management SDK 2.5.2

## Fixed

- Resolve Core `0.2.0` exclusively through `repo.maven.apache.org` when JitPack builds the Android UI SDK.
- Supersede `2.5.0` and `2.5.1`, whose JitPack builds could not resolve Core `0.2.0` from Gradle's lagging Central mirror.

# Android Card Management SDK 2.5.1

## Fixed

- Add the canonical Maven Central repository before Gradle's mirror-backed `mavenCentral()` entry so JitPack can resolve the published Core `0.2.0` dependency during the first build.
- Supersede `2.5.0`, whose JitPack build could not resolve Core `0.2.0` from its Central mirror.

# Android Card Management SDK 2.5.0

## Improvements

- Upgrade the public Android Core dependency to `0.2.0`.
- Expose backend `uniqueReferenceCode` through the Core error model for consumers.
- Add structured, metadata-only network observability for physical-device performance investigation.
- Add reproducible Macrobenchmark scenarios for cold, warm, and subsequent card-details journeys.
- Keep benchmark configuration and credentials outside tracked files and outside benchmark intents/logs.

## Security

- Remove the sample release keystore and literal signing passwords.
- Explicitly disable release packaging for the non-distributable sample application.
- Add commit-time and GitHub Actions checks that reject tracked signing material and literal Android signing passwords.
- Keep all existing SDK/JitPack publishing in the library module; the sample signing configuration is not part of the SDK artifact.
