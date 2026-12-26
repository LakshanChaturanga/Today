# Today

Minimalist, real-time 3D weather, planetary orrery, Sri Lankan Poya & holiday calendar, live device sensors, road traffic, and natural disaster alert Android app (Android 12+ / API 31+).

**Created by Lakshan Chaturanga**

## Building via GitHub Actions

Pushing to `main` or `master` (or manually triggering **Build Today Android APK** in the **Actions** tab) automatically:
1. Sets up JDK 21 and the Android SDK.
2. Generates a temporary `debug.keystore` if one is not checked in.
3. Runs `./gradlew :app:testDebugUnitTest`.
4. Builds `./gradlew :app:assembleDebug` and publishes the APK as the `Today-debug-apk` workflow artifact.

### Optional Signed Release Builds
Add these repository secrets under **Settings → Secrets and variables → Actions** to also generate a signed release APK artifact:
- `RELEASE_KEYSTORE_BASE64`: Base64-encoded `.jks` upload keystore (alias `upload`)
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Key password

## Local Build

```bash
./gradlew :app:assembleDebug
```
