#!/usr/bin/env bash
# The release script's refusals. None of these reaches Gradle.
set -uo pipefail
cd "$(dirname "$0")/.."

refuses() {
    local expected="$1" output
    shift
    if output="$(bash scripts/release.sh "$@" 2>&1)"; then
        echo "release-test: accepted '$*'" >&2
        exit 1
    fi
    [[ "$output" == *"$expected"* ]] || { echo "release-test: '$*' said: $output" >&2; exit 1; }
}

refuses "usage:"
refuses "is not vX.Y.Z" model/v0.1.0
refuses "is not vX.Y.Z" v0.1.0-SNAPSHOT
refuses "is not vX.Y.Z" --publish v0.1
refuses "declares version" v999.0.0
refuses "declares version" --publish v999.0.0
echo "release-test: passed"
