# CloudDroid

CloudDroid is a Jetpack Compose Android app for provisioning and launching interactive virtual Android devices alongside remote WebSocket/WebView emulator streams, synced with Firebase Auth and Cloud Firestore.

## Building from a GitHub Clone

Because `debug.keystore` is excluded in `.gitignore` while `debug.keystore.base64` is tracked in the repository, decode it once before building locally or in CI:

```bash
chmod +x gradlew
base64 -d debug.keystore.base64 > debug.keystore
./gradlew assembleDebug
```

GitHub Actions is preconfigured in `.github/workflows/android.yml` to restore `debug.keystore`, build the debug APK, and run `:app:testDebugUnitTest`.

## Firebase & Google Sign-In

1. Keep `app/google-services.json` matching your Firebase project and package ID (`com.aistudio.clouddroid.xkqmzp`).
2. If you sign builds with a different keystore, add its SHA-1 fingerprint to your Android app in the Firebase Console so Google Sign-In via Credential Manager succeeds.
3. Deploy Firestore rules using `firebase deploy --only firestore:rules`.
