# Card details performance tests

The benchmark drives the public Android sample through a benchmark-only deep link
and reports the `view card details` journey through the UI SDK. No benchmark or test dependency is
packaged in `ni_sdk`.

## Layered test model

This repository owns the device-level end-to-end journey. Core owns deterministic
request-level behavior and redaction tests:

- Core CI: observer contract, URL/path redaction, response field names, error
  redaction, callback failure isolation, deterministic request/response tests.
- UI CI: sample construction and benchmark build/lint; deep-link routing and
  app-owned completion can be tested without a public accessibility service.
- Manual physical-device integration: cold/warm/hot user journey against the
  supplied backend. Keep these runs separate from deterministic regression
  baselines.

## Scenarios

- `COLD`: process cold start, followed by the first card-details request.
- `WARM`: relaunch after a prior process start, followed by card details.
- `HOT`: subsequent card-details request after the application is already running.

The card-details phase ends only after PAN, expiry, CVV, and cardholder fields are
rendered with non-empty values. Card values are never written to benchmark output.

Reports additionally split the visible journey into:

- `card-details.request.prepare`: tap through opening the card-details screen;
- `card-details.request.lifecycle`: SDK API request, network transport, and Core
  response decoding (the UI harness cannot observe the Core HTTP boundary);
- `card-details.result.processing`: propagation and rendering of all card fields.

## Android network timing

Core 0.2.0 constructs its own Retrofit/OkHttp client and leaves
`HttpLoggingInterceptor` at `NONE`; therefore Logcat cannot provide a reliable
HTTP start/end boundary for this benchmark. The external `request.lifecycle`
metric remains available, but should not be presented as pure network time.

Core 0.2.0 also provides an opt-in structured logger while keeping
`HttpLoggingInterceptor` at `NONE`. Enable it in a debug/performance-only host:

```kotlin
NICardManagementNetworkLogging.setLogger { event ->
    Log.i("NIPerformance", event.toString())
}
```

Call `setLogger(null)` during cleanup. The host must not persist the event unless
its reporting policy treats the correlation code as operational data. The
observer is emitted before `chain.proceed` and immediately after its response or
failure, producing one sanitized structured event:

```text
phase=request_started|response_received|request_failed
unique-reference-code=<value>
status-code=<value-or-empty>
duration-ms=<value-or-empty>
response-field-names=<sorted-top-level-json-keys>
error-type=<type-or-empty>
error-message=<redacted-message-or-empty>
```

`unique-reference-code` is the only request header to copy into the event.
Response values are never logged; only sorted top-level JSON keys are exported.
The error message is capped and redacted for URLs, credentials, and long numeric
sequences. Keep
the production `HttpLoggingInterceptor` at `NONE`; the optional callback emits
the structured event above without exposing the
`Request`, `Response`, URL, other headers, token, request body, or response body.
The correlation code is the Android equivalent of an iOS `msg_id`.

Emit network timing as the same `card-details.network.request` trace section
used by iOS. This observer is implemented in the Core feature branch and must
be included in the performance build dependency before these metrics are
available to the Android UI benchmark.

The benchmark build currently uses the benchmark-only deep link
`nicardbenchmark://card-details`. It opens the sample-owned fragment host, which
uses the public `CardDetailsFragment` API, and reports completion through an
explicit non-sensitive broadcast. This avoids Motorola/OEM cross-process
accessibility limitations. The benchmark only accepts results from senders
holding the signature-level
`com.example.nicardmanagementapp.permission.PERFORMANCE_RESULT` permission,
which the sample's benchmark build declares, so other apps on the device cannot
report a result. Deep-link and permission declarations are present only in
`src/benchmark`.

## Prerequisites

Use an unlocked physical device for Macrobenchmark. AndroidX rejects emulator
performance runs with `ERRORS (not suppressed): EMULATOR`. An emulator is useful
only for a separate functional smoke run, not for these measurements.
Keep the same device, Android version, network, endpoint, and configuration when
comparing results.

Copy `test-config.example.json` outside the repository and replace all
placeholder values:

```json
{
  "rootUrl": "https://api.example.invalid",
  "bankCode": "BANK",
  "cardIdentifierId": "test-card-id",
  "cardIdentifierType": "EXID",
  "token": "test-token",
  "coldIterations": 3,
  "warmIterations": 5
}
```

Do not commit the real file. The repository ignores
`test-config.local.json` and `performance-results/`.

## Run

```bash
./scripts/run-performance-tests.sh /secure/path/test-config.local.json
```

The script overwrites one device-local config at
`/sdcard/Android/media/com.example.nicardmanagementapp/ni-performance-config.json`
and pre-caches it in app-private storage before Macrobenchmark. This guarantees
each run uses the latest local values without relying on stale external media
after a cold process kill. The device copy is intentionally retained for the
private device; it is never committed or uploaded.

Select a specific physical target with `ANDROID_SERIAL` when multiple devices
are available:

```bash
ANDROID_SERIAL=<physical-device-serial> \
  ./scripts/run-performance-tests.sh /secure/path/test-config.local.json
```

The command compiles and installs the target and self-instrumenting benchmark
APKs, then runs AndroidJUnitRunner directly. The complete result stream is saved
to `benchmark/build/outputs/performance-instrumentation.log`. Raw Perfetto traces
remain in the benchmark app's device media directory and can be opened in
Perfetto/Android Studio Profiler.

A missing, malformed, or incomplete configuration is a test error. The benchmark
does not use fallback demo values, and a failed API/UI response fails the run.

## Interpreting results

`performance-instrumentation.log` records test identity and failure/completion.
Successful Macrobenchmark per-iteration timing values are read from the generated
Perfetto traces and Android Studio Profiler. Build the client report from those
values (minimum, median, p95, maximum) rather than publishing failed network
runs as performance results. The duration of `view card details` is end-to-end:
it includes SDK processing, network latency, backend response, and UI rendering.
Do not treat it as isolated SDK CPU time.

No absolute SLA is enforced. Establish a baseline only after repeated runs on one
stable device class and endpoint.
