# Insight ERP Android

Online Android WebView client for Insight ERP. No ERP records, passwords, tokens or signing keys are stored in this repository. The app uses the live ERP login and permissions. Android 6+; Java 17, Gradle 8.9, Android SDK 35.

The GitHub Actions workflow builds a debug APK for testing. For staff rollout use a release APK signed with a company-controlled key. Do not store credentials or keys in GitHub. Some authenticated PDF downloads may require signing in through the browser. Test on a non-production account or staging system before rollout.
