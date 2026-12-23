#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
tools="${TOOLS:-$PWD/tools}"
export PATH="$tools/android-16:$PATH"
api="$tools/android-36/android.jar"
stdlib="$tools/kotlin-stdlib.jar"
mkdir -p build
if [ "${1:-}" != "--package-only" ]; then
  java -cp "$tools/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$api:$stdlib" Backup.kt Transfer.kt Probe.kt Rules.kt Saved.kt Auto.kt Guard.kt Star.kt Cover.kt Meter.kt Label.kt Recovery.kt -d build/probe.jar
  d8 --min-api 30 --lib "$api" --output build build/probe.jar "$stdlib"
  aapt2 compile --dir res -o build/res.zip
fi
test -s assets/index.html
aapt2 link -A assets build/res.zip -I "$api" --manifest "${MANIFEST:-AndroidManifest.xml}" -o build/base.apk
python3 -c "import zipfile;zipfile.ZipFile('build/base.apk','a').write('build/classes.dex','classes.dex')"
zipalign -f 4 build/base.apk build/redprobe-unsigned.apk
zipalign -c 4 build/redprobe-unsigned.apk
aapt2 dump permissions build/redprobe-unsigned.apk
python3 verify_access.py build/redprobe-unsigned.apk
