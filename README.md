# Neo Brutalism Icon Pack

Android icon pack with more than 12,000 icons: thick black outlines, flat loud colours and hard shadows.
Includes folders, app drawer, calendar and miscellaneous icons. Native Kotlin and Jetpack Compose, Android 8+.

## Layout

| Path | What |
|---|---|
| `app/` | The Android app |
| `app/src/icons/` | Generated icons, appfilter and catalog. Never edit by hand |
| `core/` | Catalog, search, launcher table and icon requests in plain Kotlin |
| `tools/icons/` | The icon generator, see its [README](tools/icons/README.md) |

## Build

Needs JDK 21 and the Android SDK (platform 37).

```bash
./gradlew :app:assembleDebug
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug
./gradlew :app:testDebugUnitTest -Proborazzi=record   # rewrite app/src/test/screenshots
./gradlew :app:testDebugUnitTest -Proborazzi=verify   # compare with them
./gradlew -PcoreOnly :core:test                       # without the Android SDK
```

## Before a release

1. Set the support email and privacy policy URL in
   `app/src/main/kotlin/com/kodsantai/neobrutalism/iconpack/AppConfig.kt`. Until then the app hides
   contact, problem reports, icon requests and the privacy policy.
2. Raise `VERSION_NAME` and `VERSION_CODE` in `gradle.properties`, run the icon generator and update
   `app/src/main/assets/changelog.txt`.
3. Set `RELEASE_KEYSTORE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` in
   `~/.gradle/gradle.properties`. Without them the release build is signed with the debug key and its version
   ends in `-debug-signed`. Google Play rejects that build.
4. Try the release build on Nova, Lawnchair, Smart Launcher and Niagara.
5. Tag the released commit `vX.Y.Z` and push the tag. Launchers save icon names, and `tools/icons/check.py` compares
   with the latest tag to make sure no released name disappears. Without the tag it can't check.

Third-party material is listed in [LICENSE-THIRD-PARTY.md](LICENSE-THIRD-PARTY.md).
