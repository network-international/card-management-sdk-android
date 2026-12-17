# Android Card Management SDK 2.4.1

## Distribution

Legacy-line patch published at the new Maven Central coordinate:

```text
ae.network:ni-card-management-sdk-ui:2.4.1
```

- Preserve the 2.4.x UI runtime behavior and public API.
- Pin the compatible public Core dependency to
  `ae.network:ni-card-management-sdk-core:0.1.2`.
- Migrate publication from JitPack to Maven Central and sign the release AAR,
  POM, module metadata, sources, and Javadoc.
- Leave the existing `2.4.0` JitPack artifact unchanged; this patch creates a
  new Maven coordinate and does not republish the old artifact.
- Include no 2.5.x or 2.6.x product changes.

## Compatibility

Core `0.1.2` restores the self-signed certificate common name used before
Android Core was extracted: `ae.network.nicardmanagementsdk`. Keeping that
subject is protocol compatibility behavior, because backend certificate
validation for existing 2.4.x card-details integrations can depend on the
common name. The UI SDK therefore uses Core `0.1.2` without adopting the
unrelated behavior or public API changes from later Core lines.
