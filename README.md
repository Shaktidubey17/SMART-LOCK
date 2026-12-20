# SMART LOCK

A native Android security and app-lock app written in Kotlin with Jetpack Compose. Package: `com.smartlock.app`.

Everything runs offline. There is no cloud account, paid API or API key. Biometric, voice and signature data never leave the device.

---

## Features

| Area | What it does |
| --- | --- |
| **Dynamic PIN** | 4-digit PIN entered on a 3×4 keypad. The layout is reshuffled after every accepted digit. It contains 0–9 plus two duplicate cells, so any visible copy of a digit works. Setup asks for confirmation. |
| **Pattern Lock** | Real 3×3 touch pattern with connecting lines and "jump-over" dots. Setup asks for a confirmation draw. At least 4 dots, no dot reused. |
| **Voice Lock** | Records a 2–6 word passphrase three times through the device's speech recogniser. Recognised words are compared, not voice characteristics. Always backed by PIN. See limitations. |
| **Signature Lock** | Full-area finger drawing. Compares recorded stroke sequences (resampled, normalised, shape-aware). Adjustable tolerance. Never compares images. |
| **Fingerprint** | Official AndroidX `BiometricPrompt`. Checks hardware and enrollment, handles lockout, and always offers the PIN fallback. Raw fingerprint data is never accessed. |
| **App Lock** | Lists launchable apps with icons, supports search, per-app protection switches, and a choice of unlock method (PIN, pattern or fingerprint). Uses Usage Access and a foreground service. No Accessibility service. |
| **Security Center** | Change PIN and pattern, re-register voice and signature, toggle fingerprint, health score, failed-attempt counter, cooldown status, configurable free attempts. |
| **Recovery** | Recovery PIN (hashed). Authenticated reset requires the recovery PIN; there is no hidden bypass. |
| **Settings** | Dark (default) and light theme, vibration and sound feedback, default authentication, permission status, privacy policy, about and version. |

### Security design

- Every secret (PIN, recovery PIN, pattern, voice passphrase, signature template) is stored encrypted with **AES-256-GCM** using a non-exportable key in the **Android Keystore**.
- PIN, recovery PIN, pattern and voice passphrase are additionally **salted PBKDF2-HMAC-SHA256** hashed (120,000 iterations). The plaintext is never stored and never logged.
- Failed attempts are counted across methods. After a free allowance (3–10, default 5), cooldown doubles from 30 s up to 30 min.
- Cloud backup and device transfer are excluded for the app's data (`data_extraction_rules.xml`, `backup_rules.xml`).
- Background listening is never used. Microphone access starts only when the user taps the record button.
- The app-level gate relocks after 30 seconds in the background.

---

## Honest limitations

These are deliberate, documented limits, not bugs.

1. **SMART LOCK cannot replace the Android system lock screen.** Third-party apps cannot change Android's Keyguard. The Screen Lock section protects SMART LOCK itself and the apps selected in App Lock.
2. **App Lock is best effort.** It polls Usage Access data about once per 750 ms and then opens a gate. Android and some manufacturers (Vivo, Xiaomi/Redmi, OnePlus, Samsung) restrict background activity starts and background services. On those devices a gate can appear late or not at all. The in-app status reflects the service state, and the app does not claim universal protection. Users may need to allow "autostart" and turn off battery optimisation for SMART LOCK.
3. **Voice Lock does not verify who is speaking.** It only checks recognised words. Replaying a recording could match. It is therefore never used alone and always sits next to the PIN or fingerprint.
4. **Signature Lock is a convenience factor**, not high-assurance identity verification.
5. **Speech recognition** depends on the device's recogniser. Some devices need an internet connection for it. Offline recognition works only where the device provides it.
6. **Emergency calls, system UI, the phone/dialer and telecom apps are never gated.**
7. **Notifications are optional.** Protection works without them, but the persistent status notification is hidden.

---

## Project structure

```
SmartLock/
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradle/
│   ├── libs.versions.toml             version catalogue (all versions pinned here)
│   └── wrapper/                       gradle-wrapper.jar, gradle-wrapper.properties (Gradle 8.9)
├── gradlew, gradlew.bat
├── .github/workflows/android-build.yml
└── app/
    ├── build.gradle.kts, proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/smartlock/app/
        │   │   ├── SmartLockApp.kt, AppContainer.kt, MainActivity.kt
        │   │   ├── security/   KeystoreCipher, SecretHasher, DynamicKeypad, PinEntryMachine,
        │   │   │               ThrottlePolicy, PatternLogic, SignatureMatcher, VoiceMatcher
        │   │   ├── data/       SecureVault, SettingsRepository, AuthRepository,
        │   │   │               AppLockDatabase (Room), AppLockRepository
        │   │   ├── auth/       BiometricHelper, VoiceRecognizerController
        │   │   ├── permissions/PermissionChecker
        │   │   ├── applock/    AppLockService, LockGateActivity, UsageMonitor,
        │   │   │               UnlockRegistry, InstalledAppsProvider
        │   │   ├── ui/theme/   Theme (palette from spec)
        │   │   ├── ui/components/  GlassCard, NeonOutlinedButton, SecurityShield, PinBoxes,
        │   │   │               DynamicKeypadGrid, PatternPad, SignaturePad, StatusPill
        │   │   ├── ui/viewmodel/   PinViewModel, PatternViewModel, SignatureViewModel,
        │   │   │               VoiceViewModel, AppLockViewModel, AppStateViewModel
        │   │   ├── ui/screens/ Dashboard, PinScreen, PatternScreen, SignatureScreen,
        │   │   │               VoiceScreen, FingerprintScreen, AppLockScreen, ScreenLockScreen,
        │   │   │               SecurityCenterScreen (+Recovery, Reset), PermissionsScreen,
        │   │   │               SettingsScreen, UnlockFlow
        │   │   └── ui/navigation/AppNavHost.kt
        │   └── res/            strings, colours, themes, icons, backup rules
        ├── test/               JVM unit tests for all authentication logic
        └── androidTest/        Keystore instrumented test (runs on a device)
```

---

## Building in Termux and pushing to GitHub

```bash
# 1. One-time setup in Termux
pkg update && pkg install -y git unzip openjdk-17
termux-setup-storage

# 2. Extract the project
cd ~
unzip ~/storage/downloads/SMART_LOCK_ANDROID_PROJECT.zip -d ~/
cd ~/SMART_LOCK_ANDROID_PROJECT

# 3. Make the wrapper executable (the zip keeps the bit, this is a safety net)
chmod +x gradlew

# 4. Create the GitHub repository (name it whatever you like), then push
git init -b main
git add .
git commit -m "SMART LOCK: initial project"
git remote add origin https://github.com/<your-user>/smart-lock.git
git push -u origin main
```

GitHub may ask you to authenticate. Use a personal access token with `repo` scope in place of a password.

To build locally in Termux (optional, needs the Android SDK, which Termux does not provide easily; GitHub Actions is the supported route):

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

If you ever need to regenerate the wrapper with Gradle's official tooling:

```bash
gradle wrapper --gradle-version 8.9
```

---

## Triggering the GitHub Actions build

The workflow `.github/workflows/android-build.yml` runs:

- on every **push to `main`**,
- on every **pull request**,
- on demand: **Actions tab → Android build → Run workflow**.

Each run does the following:

1. Sets up JDK 17 and Gradle.
2. Runs the JVM unit tests (`:app:testDebugUnitTest`).
3. Builds the debug APK (`:app:assembleDebug`). The build fails if compilation fails.
4. Uploads the APK and the test reports as artifacts.

### Where the APK is

- In the workflow run page, under **Artifacts** → `smart-lock-debug-apk` → `app-debug.apk`.
- Inside the repository at build time: `app/build/outputs/apk/debug/app-debug.apk`.

### Installing the APK

1. Download `app-debug.apk` from the artifact and unzip it if GitHub packaged it as a zip.
2. On the phone: **Settings → Apps → Special access → Install unknown apps**, and allow your file manager or browser.
3. Open the APK and tap **Install**.
4. Open SMART LOCK and create your PIN first. The App Lock screen stays disabled until a PIN exists.

Debug builds carry the suffix `.debug`, so they install alongside a release build.

### Optional signed release build

Never commit a keystore. To enable signed releases:

1. Create a keystore on your own computer: `keytool -genkeypair -v -keystore smartlock.jks -alias smartlock -keyalg RSA -keysize 2048 -validity 10000`
2. Base64-encode it: `base64 -w0 smartlock.jks > smartlock.jks.b64`
3. Add these repository secrets under **Settings → Secrets and variables → Actions**:
   - `SMARTLOCK_KEYSTORE_BASE64`: the contents of `smartlock.jks.b64`
   - `SMARTLOCK_KEYSTORE_PASSWORD`
   - `SMARTLOCK_KEY_ALIAS` (for example `smartlock`)
   - `SMARTLOCK_KEY_PASSWORD`
4. Run the workflow manually with **build_release** ticked. The release APK appears as `smart-lock-release-apk`.

---

## Permissions

| Permission | Why | How it is granted |
| --- | --- | --- |
| `RECORD_AUDIO` | Voice Lock passphrase | Runtime dialog, requested when the user taps record |
| `POST_NOTIFICATIONS` | App Lock status notification (Android 13+) | Runtime dialog from App Lock or Permission Status |
| `PACKAGE_USAGE_STATS` (Usage Access) | Detect the app in the foreground for App Lock | Settings page, opened by a button in App Lock |
| `QUERY_ALL_PACKAGES` | List installed apps the user can protect | Install-time; justified by the core App Lock feature |
| `USE_BIOMETRIC` | Fingerprint via BiometricPrompt | Install-time |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep App Lock running | Install-time |

No Accessibility service is declared. No internet permission is requested.

---

## Testing status

### Verified in the build environment

- **46 JVM unit tests pass** (run with the Kotlin 2.0.21 compiler against JUnit 4.13.2). They cover:
  - keypad generation and validity, exactly two duplicate cells, reshuffling
  - PIN entry state machine: digits, duplicate-digit acceptance, reshuffle after each digit, busy-tap blocking, delete and clear
  - progressive cooldown curve and its cap
  - pattern validity, reuse rejection, and jump-over dots
  - signature matching: scale and position invariance, rejection of different shapes and stroke counts, encode and decode round trip
  - voice normalisation, enrolment agreement and passphrase length
  - PBKDF2 salting and verification
- All Kotlin files parse with no syntax errors.
- Every `R.string` reference resolves to a defined string.
- Every internal import resolves to a declared symbol.

### Not verified here (must be checked on your build and on a real device)

- **The full Android build has not been compiled.** The build sandbox has no Android SDK and no access to Google's Maven repository, so Compose, Room, DataStore, BiometricPrompt and Android framework code were checked for syntax and cross-references only. The first GitHub Actions run is the real compile test. If it fails, the log points to the exact line.
- The instrumented Keystore test (`app/src/androidTest`) has not been run on a device.
- Real-device behaviour is untested: fingerprint prompts, speech recognition, Usage Access detection, App Lock gate launch timing, and manufacturer background restrictions (Vivo, Redmi, OnePlus, Samsung).
- Layout on small and large screens is not visually checked.

---

## Troubleshooting

- **Gate does not appear over a protected app.** Check App Lock shows *Protection is running*. On Vivo, Redmi and OnePlus, enable autostart and set battery usage to unrestricted for SMART LOCK.
- **"Usage Access required".** Open App Lock → *Open settings* and enable SMART LOCK under Usage Access.
- **Voice says speech recognition is unavailable.** Install or update the Google app (or your device's speech service) and check it has a language pack.
- **Forgot the PIN.** Use **Security Center → Recovery** only if you set a recovery PIN. Otherwise the authenticated reset is not available. This is intentional.

---

## Licence

Add your chosen licence before publishing.
