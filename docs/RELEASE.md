# Release Instructions

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run `./gradlew clean test assembleRelease`.
3. Create a signing keystore and configure `signingConfigs`.
4. Push tag and create GitHub release.