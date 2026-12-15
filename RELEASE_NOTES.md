# Android Card Management SDK 2.6.0

## Distribution

New Maven Central coordinate:

```text
ae.network:ni-card-management-sdk-ui:2.6.0
```

- Migrate new Android UI SDK publications from JitPack to Maven Central.
- Sign the release AAR, POM, module metadata, sources, and javadoc.
- Remove JitPack repositories and publication configuration from the repository.
- Keep historical JitPack artifacts unchanged for existing consumers.
- Replace the withdrawn `2.5.0`–`2.5.2` releases, which produced no consumable JitPack artifacts; all intended functional, performance, and security changes from those releases are included in `2.6.0`.

## Improvements

- Upgrade the public Android Core dependency to `0.2.0`.
- Expose backend `uniqueReferenceCode` through the Core error contract.
- Add structured, metadata-only network observability for performance diagnostics.
- Add Macrobenchmark scenarios for cold, warm, and subsequent card-details journeys.

## Security

- Remove the sample release keystore and literal signing passwords.
- Explicitly disable release packaging for the non-distributable sample.
- Add commit-time and CI checks for tracked signing material and literal passwords.
