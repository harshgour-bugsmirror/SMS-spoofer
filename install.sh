set -euo pipefail

APK_LOCAL="app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$APK_LOCAL" ]; then
  echo "ERROR: $APK_LOCAL not found. Run ./gradlew :app:assembleDebug first." >&2
  exit 1
fi

adb install -r "$APK_LOCAL"

APK=$(adb shell pm path com.example.smsspoofing | tr -d '\r' | cut -d: -f2)
if [ -z "$APK" ]; then
  echo "ERROR: pm path returned empty — is the app installed?" >&2
  exit 1
fi
echo "Remote APK: $APK"

adb shell su -c "CLASSPATH=$APK /system/bin/app_process /system/bin \
  com.example.smsspoofing.RootSmsBroadcaster \
  '+911234567890' 'Your OTP is 123456' \
  'com.google.android.apps.messaging'"
rc=$?
echo "broadcaster exit=$rc"
exit $rc
