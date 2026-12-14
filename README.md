# Pie Touch (Android 8+)

Edge pie menu with three slices, top to bottom: recent apps, home, back.
Framework only: no AndroidX, no AppCompat, no Material, no third-party libraries.

## Use

Touch and hold the right edge, in the middle-to-upper part of the screen. Slide left
onto a slice and release.

Open the app once, tap "Open accessibility settings" and enable "Pie Touch".

## After a reboot

Enabled accessibility services are started by Android itself at boot; no boot receiver is
needed. If it does not come back after a reboot, the cause is almost always a vendor battery
restriction ("sleeping apps" on Samsung). The app has a button to the battery settings.

## Build

- Android Studio: open this folder, Build > Build APK(s).
- Command line: `gradle assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34).
- Without Gradle: `bash tools/build-apk.sh` (see its header for requirements).

## CI: signed APK from GitHub Actions

`.github/workflows/build.yml` has two jobs.

- **build** runs on every push to `main`, tag, pull request and manual run. It has no secrets.
  It produces an installable debug APK (artifact `pie-touch-debug-apk`) and an unsigned release APK.
- **sign-release** runs only for `v*` tags and manual runs on `main`. It waits for approval of the
  `release` environment, signs the unsigned APK with `apksigner`, verifies it, uploads it, and
  publishes a GitHub release (`vX.Y.Z`, or a pre-release `build-<n>` for a manual run on `main`).

### One-time setup

1. Create a dedicated key for this app only:

   ```
   keytool -genkeypair -v -keystore pie-release.p12 -storetype PKCS12 -alias pie \
     -keyalg RSA -keysize 4096 -validity 36500
   ```

2. Encode it: `base64 -w0 pie-release.p12` (macOS: `base64 -i pie-release.p12`).
3. Github repo settings > Environments > New environment: `release`.
   - Required reviewers: yourself.
   - Deployment branches and tags: selected branches and tags, allow `main` and `v*`.
   - Environment secrets (not repository secrets):

     | Secret | Value |
     |---|---|
     | `ANDROID_KEYSTORE_BASE64` | the base64 text from step 2 |
     | `ANDROID_KEYSTORE_PASSWORD` | the keystore password |
     | `ANDROID_KEY_ALIAS` | `pie` |
     | `ANDROID_KEY_PASSWORD` | the key password (same as the keystore password for PKCS12) |

4. Settings > Branches: protect `main` (pull request or at least no force-push). Settings > Tags:
   protect `v*` so only you can create release tags.
5. Keep an offline backup of the key. If you lose it, users must uninstall to update.
