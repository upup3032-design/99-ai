# 99 AI — Power Core Edition

Android app label: **99 AI**. Application ID / namespace: `com.ishaai.app`.

## Included features
- Gemini-powered Hindi, Hinglish and English assistant.
- Tap-to-speak recognition and Hindi text-to-speech.
- Quick-command shortcuts for battery, YouTube, Wi-Fi, torch and Bluetooth.
- Allowlisted phone actions and optional Accessibility-based screen reading, safe visible-button taps, typing, scrolling, Back and Home.
- Encrypted API-key storage backed by Android Keystore.
- Persistent local chat transcript (last 100 lines) and short conversation memory (last 12 exchanges).
- Clear-memory control and chat transcript export/share.
- Stop button and local stop phrases; cancelled requests do not proceed to run queued actions.
- GitHub Actions workflow for debug APK build and unit tests.

## Not included / Android limitations
No always-on wake word, hidden microphone, background screen recording, automatic WhatsApp sending, payments, deletion, or unattended social-media publishing. Android permissions and third-party platform rules require explicit user participation for sensitive operations.

## Build
Open this folder in Android Studio with JDK 17 and Android SDK Platform 35, then run:

```bash
gradle wrapper --gradle-version 8.9
./gradlew testDebugUnitTest assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

The included GitHub Actions workflow builds tests and a debug APK on push or manual dispatch. This environment does not have Android Gradle/SDK configured, so no APK build or device test is claimed.

## Setup
1. Create a Gemini API key in Google AI Studio and enter it in the app.
2. Grant microphone permission only for tap-to-speak.
3. Enable 99 AI in Android Accessibility settings only if you want cross-app screen interaction.
4. Review on-screen text carefully before asking the assistant to act.

## Privacy
- The chat context sent to Gemini is processed by Google under its terms and settings.
- API key is encrypted at rest using Android Keystore, but client-side API keys are not equivalent to server-side secrets. Use a restricted key and monitor usage.
- Local transcript and short conversation memory remain in app-private SharedPreferences. Use **Clear memory** to erase them.
- Accessibility access can expose visible screen text. Keep it disabled unless needed.
