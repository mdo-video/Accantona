#!/usr/bin/env bash
set -euo pipefail
DIR=$(mktemp -d)
trap 'rm -rf "$DIR"' EXIT
# Sign only the already compiled, minified release with an ephemeral test key.
# The APK sent to the user is signed separately with the original MDO certificate.
keytool -genkeypair -storetype PKCS12 -keystore "$DIR/smoke.p12" -storepass android -keypass android -alias smoke -keyalg RSA -keysize 2048 -validity 1 -dname 'CN=Accantona CI Smoke'
"$ANDROID_HOME/build-tools/35.0.0/apksigner" sign --ks "$DIR/smoke.p12" --ks-key-alias smoke --ks-pass pass:android --key-pass pass:android --out "$DIR/smoke.apk" app/build/outputs/apk/release/app-release-unsigned.apk
adb install "$DIR/smoke.apk"
adb logcat -c
python3 tests/smoke.py
