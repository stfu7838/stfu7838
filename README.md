# Kenvue Stock Monitor prototype
Private Android project. No credentials or company CSV included. Change any previously disclosed password. Use only with company permission.

Build: extract ZIP, upload project contents (including hidden .github folder) to a private GitHub repository. Actions > Build Android APK > Run workflow. Download artifact and extract app-debug.apk. Alternatively use Android Studio with JDK 17 and Gradle 8.9.

Open app, Company login, enter credentials on original site, then Done. Refresh now or import a CSV. Report must include zero stock and Main Godown. The direct URL may return a previously generated report; verify against website. Login and download are untested. No automatic credential entry. Only foreground refresh every five minutes; daily notification on first successful refresh after 10 IST, not guaranteed at 10. Notifications summarize transitions for matching code/MRP pairs; missing rows are not treated as zero. Offline cache stored privately on device. No server integration. Prototype not compiled or device-tested. Android debug APK is for personal testing only.
