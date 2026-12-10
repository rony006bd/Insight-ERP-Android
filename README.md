# Insight ERP Android v1.0.1
Online Android WebView client for Insight ERP. Requires internet and existing ERP login. The ERP website controls the layout, features and permissions. No database, credentials, tokens or signing keys are bundled.
Build: Actions > Build Insight ERP Android APK. Successful runs provide a test APK in Artifacts. Android 6+, Java 17, Gradle 8.9 and Android SDK 35.
Debug APKs are for evaluation; use a company-controlled signing key for staff rollout. Debug builds from different runners may require uninstalling the old app. Never commit private keys or credentials. Authenticated PDF downloads may require signing in through an external browser. Test on staging or with non-posting drafts; avoid test financial transactions in production.

V1.0.1: compact login on mobile, removes native toolbar from login, preserves scrolling and toolbar after login. The debug signature can vary between builds.
