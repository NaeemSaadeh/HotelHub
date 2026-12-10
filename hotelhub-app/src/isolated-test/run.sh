#!/bin/sh
set -eu

: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17 installation}"
jdk_version=$("$JAVA_HOME/bin/java" -version 2>&1)
case "$jdk_version" in
    *'version "17.'*|*'version "17"'*) ;;
    *) printf '%s\n' 'JAVA_HOME must point to JDK 17.' >&2; exit 1 ;;
esac
maven=${HOTELHUB_MAVEN:-mvn}
app=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
suite="$app/src/isolated-test"
cd "$suite/fixtures"
find . -type f | while IFS= read -r fixture; do
    if [ -f "$app/src/main/java/$fixture" ]; then
        printf 'Real contract now exists: %s. Use the normal Maven build once all contracts are available.\n' "$fixture" >&2
        exit 1
    fi
done
work=$(mktemp -d)
printf 'Isolated test workspace: %s\n' "$work"

cp "$app/pom.xml" "$work/"
cp "$app/../rooms.txt" "$work/"
mkdir -p "$work/src"
cp -R "$app/src/main" "$app/src/test" "$work/src/"
cp -R "$suite/fixtures/." "$work/src/main/java/"
cp -R "$suite/tests/." "$work/src/test/java/"
cd "$work"
"$maven" --version
"$maven" test "$@"
