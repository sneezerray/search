#!/usr/bin/env bash
set -euo pipefail

source_dir="${1:?usage: verify-debug-apks.sh <apk-dir> <dist-dir>}"
dist_dir="${2:?usage: verify-debug-apks.sh <apk-dir> <dist-dir>}"
package_name="com.sneezerray.search"
expected_abis="arm64-v8a armeabi-v7a x86_64"
declare -A apk_names=(
  [arm64-v8a]="Search-arm64-v8a-debug.apk"
  [armeabi-v7a]="Search-armeabi-v7a-debug.apk"
  [x86_64]="Search-x86_64-debug.apk"
  [universal]="Search-universal-debug.apk"
)

mkdir -p "$dist_dir"
rm -f \
  "$dist_dir"/Search-*-debug.apk \
  "$dist_dir"/checksums.txt \
  "$dist_dir"/version.txt
signer_fingerprint=""

verify_apk() {
  local apk="$1"
  local expected_abi_list="$2"
  local allow_additional_abis="$3"
  local badging signing signer actual_abis manifest_abis abi

  unzip -tq "$apk"
  zipalign -c -P 16 -v 4 "$apk" >/dev/null
  signing="$(apksigner verify --verbose --print-certs "$apk")"
  grep -Eq '^Verified using v[23] scheme.*: true$' <<<"$signing"
  signer="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' <<<"$signing")"
  test -n "$signer"
  if [[ -z "$signer_fingerprint" ]]; then
    signer_fingerprint="$signer"
  else
    test "$signer" = "$signer_fingerprint"
  fi

  badging="$(aapt dump badging "$apk")"
  grep -Fq "package: name='$package_name'" <<<"$badging"
  grep -Fq "sdkVersion:'26'" <<<"$badging"
  grep -Fq "targetSdkVersion:'36'" <<<"$badging"

  actual_abis="$(
    unzip -Z1 "$apk" |
      awk -F/ '$1 == "lib" && $3 ~ /\.so$/ { print $2 }' |
      sort -u |
      paste -sd ' ' -
  )"
  test -n "$actual_abis"
  manifest_abis="$(
    sed -n 's/^native-code: //p' <<<"$badging" |
      tr -d "'" |
      tr ' ' '\n' |
      sort -u |
      paste -sd ' ' -
  )"
  test "$actual_abis" = "$manifest_abis"
  if [[ "$allow_additional_abis" == "true" ]]; then
    for abi in $expected_abi_list; do
      [[ " $actual_abis " == *" $abi "* ]]
    done
  else
    test "$actual_abis" = "$expected_abi_list"
  fi
  for abi in $expected_abi_list; do
    grep -Fq "'$abi'" <<<"$badging"
  done
  printf 'Verified %s (ABI: %s; signer SHA-256: %s)\n' \
    "$(basename "$apk")" "$actual_abis" "$signer"
}

for abi in $expected_abis; do
  input="$source_dir/app-$abi-debug.apk"
  output="$dist_dir/${apk_names[$abi]}"
  test -f "$input"
  verify_apk "$input" "$abi" false
  cp "$input" "$output"
done

universal="$source_dir/app-universal-debug.apk"
test -f "$universal"
verify_apk "$universal" "$expected_abis" true
cp "$universal" "$dist_dir/${apk_names[universal]}"

badging="$(aapt dump badging "$universal")"
version_code="$(sed -n "s/^package:.*versionCode='\([^']*\)'.*/\1/p" <<<"$badging")"
version_name="$(sed -n "s/^package:.*versionName='\([^']*\)'.*/\1/p" <<<"$badging")"
test -n "$version_code"
test -n "$version_name"
printf 'versionCode: %s\nversionName: %s\n' "$version_code" "$version_name" > "$dist_dir/version.txt"

(
  cd "$dist_dir"
  sha256sum Search-*-debug.apk > checksums.txt
)
