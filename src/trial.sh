#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/trial
sed -e 's/package="local.redprobe.app"/package="local.redprobe.trial"/' \
    -e 's/android:name="\./android:name="local.redprobe./g' \
    -e 's/红心助手/红心助手测试/g' AndroidManifest.xml > build/trial/AndroidManifest.xml
MANIFEST=build/trial/AndroidManifest.xml bash build.sh "$@"
mv build/redprobe-unsigned.apk build/trial-unsigned.apk
