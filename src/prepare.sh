#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p tools
cd tools
base=https://repo.maven.apache.org/maven2
for i in kotlin-compiler kotlin-stdlib kotlin-reflect kotlin-script-runtime; do
  curl -fLsS "$base/org/jetbrains/kotlin/$i/1.9.24/$i-1.9.24.jar" -o "$i.jar"
done
curl -fLsS "$base/org/jetbrains/intellij/deps/trove4j/1.0.20200330/trove4j-1.0.20200330.jar" -o trove4j.jar
curl -fLsS "$base/org/jetbrains/annotations/13.0/annotations-13.0.jar" -o annotations.jar
curl -fLsS https://dl.google.com/android/repository/platform-36_r02.zip -o platform.zip
curl -fLsS https://dl.google.com/android/repository/build-tools_r36_linux.zip -o tools.zip
sha256sum -c ../tools.sha256
unzip -qo platform.zip '*/android.jar'
unzip -qo tools.zip
