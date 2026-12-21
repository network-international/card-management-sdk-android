# Android Card Management SDK 2.6.2

## Fixed

- Upgrade public Core from `0.2.1` to `0.2.2` so R8 preserves Gson `@SerializedName` metadata in release AARs.
- Restore the `publicKey` wire field and other DTO field names, preventing backend `error_code=1000` / `validation failed` responses caused by minified field names.
- Android UI releases that depend on Core `0.1.1` through `0.2.1` are affected; migrate to `2.6.2`.

## Distribution

```text
ae.network:ni-card-management-sdk-ui:2.6.2
```
