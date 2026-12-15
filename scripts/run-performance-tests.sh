#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 <test-config.local.json>" >&2
  exit 2
fi

config_path="$1"
if [[ ! -f "$config_path" ]]; then
  echo "Configuration file not found: $config_path" >&2
  exit 2
fi

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
remote_config="/sdcard/Android/media/com.example.nicardmanagementapp/ni-performance-config.json"
target_apk="$repo_root/sample/build/outputs/apk/benchmark/NICardManagementApp-1.1.1-benchmark.apk"
benchmark_apk="$repo_root/benchmark/build/outputs/apk/benchmark/benchmark-benchmark.apk"

cd "$repo_root"
./gradlew :sample:assembleBenchmark :benchmark:assembleBenchmark
if [[ ! -f "$target_apk" ]]; then
  echo "Target benchmark APK not found: $target_apk" >&2
  exit 1
fi

adb shell mkdir -p "/sdcard/Android/media/com.example.nicardmanagementapp"
adb push "$config_path" "$remote_config" >/dev/null
adb shell chmod 0644 "$remote_config"
adb install -r "$target_apk" >/dev/null
adb install -r "$benchmark_apk" >/dev/null
adb shell am force-stop com.example.nicardmanagementapp
adb shell am start -W -n com.example.nicardmanagementapp/ae.network.nicardmanagementsdk.sample.MainActivity \
  --es ni.performance.config.path "$remote_config" \
  --ez ni.performance.cacheOnly true >/dev/null
adb shell am force-stop com.example.nicardmanagementapp

read -r cold_iterations warm_iterations < <(
  python3 -c 'import json, pathlib, sys; c=json.loads(pathlib.Path(sys.argv[1]).read_text()); print(max(int(c.get("coldIterations", 3)), 1), max(int(c.get("warmIterations", 5)), 1))' "$config_path"
)

instrumentation_output="$repo_root/benchmark/build/outputs/performance-instrumentation.log"
mkdir -p "$(dirname "$instrumentation_output")"
adb shell am instrument \
  -w -r \
  -e niPerfConfigPath "$remote_config" \
  -e niPerfColdIterations "$cold_iterations" \
  -e niPerfWarmIterations "$warm_iterations" \
  ae.network.nicardmanagementsdk.benchmark/androidx.test.runner.AndroidJUnitRunner \
  | tee "$instrumentation_output"
if grep -qE 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed|INSTRUMENTATION_CODE: -[2-9]|[0-9]+ failures?' "$instrumentation_output"; then
  exit 1
fi
if ! grep -qE '^OK \\([0-9]+ tests?\\)' "$instrumentation_output"; then
  exit 1
fi

echo "Instrumentation output: $instrumentation_output"
