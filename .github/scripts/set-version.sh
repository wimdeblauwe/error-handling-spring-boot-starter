#!/usr/bin/env bash
# Sets the version of the library. Used by the release workflow; works locally too: .github/scripts/set-version.sh 5.3.0
set -euo pipefail

version=${1:?usage: set-version.sh <version>}
cd "$(dirname "$0")/../.."

./mvnw -B -ntp -q versions:set -DnewVersion="$version" -DgenerateBackupPoms=false
