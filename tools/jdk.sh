#!/usr/bin/env bash
# Installs the JDK the workflows build with, from the one archive pinned here.
#
# The archive comes straight from Adoptium's GitHub release and is checked
# against its sha256 before anything in it is unpacked. A wrong or missing
# checksum stops the job. There is no second place to fetch it from and no
# other version to fall back to.
#
# To move it, change both lines together. The sha256 comes from the release's
# own .sha256.txt file, read and compared by hand, never by this script.
set -euo pipefail

version=21.0.13.1+2
sha256=bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e

die() { echo "::error::$*"; exit 1; }

[ -n "$version" ] || die "no JDK version is pinned"
[[ $sha256 =~ ^[0-9a-f]{64}$ ]] || die "no sha256 is pinned for JDK $version"

major=${version%%.*}
archive="OpenJDK${major}U-jdk_x64_linux_hotspot_${version/+/_}.tar.gz"
url="https://github.com/adoptium/temurin${major}-binaries/releases/download/jdk-${version/+/%2B}/$archive"
work=$(mktemp -d)

echo "fetching: $archive"
curl -fsSL --retry 3 --retry-all-errors --connect-timeout 20 --speed-limit 1024 --speed-time 60 --max-time 600 \
  -o "$work/$archive" "$url" || die "could not fetch $url"
echo "$sha256  $work/$archive" | sha256sum -c - || die "$archive does not match its pinned sha256"
echo "GUARD jdk: archive sha256 verified"

mkdir "$work/jdk"
tar xzf "$work/$archive" -C "$work/jdk" --strip-components=1
rm "$work/$archive"
holds=$(sed -n 's/^JAVA_RUNTIME_VERSION="\(.*\)"$/\1/p' "$work/jdk/release")
[ "${holds%-LTS}" = "$version" ] || die "the archive holds JDK '$holds', not $version"
"$work/jdk/bin/java" -version

# For the steps after this one.
echo "JAVA_HOME=$work/jdk" >> "$GITHUB_ENV"
echo "$work/jdk/bin" >> "$GITHUB_PATH"
