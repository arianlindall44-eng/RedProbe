set -eu
cd "$(dirname "$0")"
tools="${TOOLS:-$PWD/tools}"
mkdir -p build
python3 test.py
python3 sqltest.py
java -cp "$tools/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$tools/kotlin-stdlib.jar" Backup.kt Meter.kt Rules.kt Label.kt Guard.kt Star.kt Saved.kt Recovery.kt *Test.kt Tests.kt -d build/tests.jar
for t in *Test.kt Tests.kt; do java -cp "build/tests.jar:$tools/kotlin-stdlib.jar" local.redprobe.${t%.kt}Kt; done
