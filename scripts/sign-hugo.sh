#!/usr/bin/env bash
set -euo pipefail
if [[ $# -ne 4 ]]; then
  echo "Usage: $0 unsigned.apk Futon-Hugo-signing.cms recovery.pem signed.apk" >&2
  exit 2
fi
umask 077
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
echo "50ba64372f9d1ea5210f2526b53ff691ef9080d051301e3a7b4be6dc5145ef8d  $2" | sha256sum -c -
openssl cms -decrypt -binary -inform DER -in "$2" -inkey "$3" -out "$work/credentials.tar"
tar -xf "$work/credentials.tar" -C "$work" signing.p12 password
signer=${APKSIGNER:-apksigner}
"$signer" sign --ks "$work/signing.p12" --ks-key-alias hugo --ks-pass "file:$work/password" \
  --v4-signing-enabled false --out "$work/signed.apk" "$1"
"$signer" verify --verbose --print-certs "$work/signed.apk" > "$work/verification.txt"
grep -Fx 'Number of signers: 1' "$work/verification.txt"
grep -Ex '((Signer #1)|(V3\.0 Signer:)) certificate SHA-256 digest: 0c0c5a848e50740c94d7c7eb20e1fc81009df102dbb875d664e1e7c5c62b8930' "$work/verification.txt"
mv "$work/signed.apk" "$4"
