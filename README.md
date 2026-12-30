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

## Licence

The app is licensed GPL-3.0, see [LICENSE](LICENSE). The icons are CC BY-SA 4.0 where they are based on Arcticons and
Apache-2.0 where they are based on Lawnicons; our own folders, app drawers, miscellaneous icons and popular-app icons are original, drawn for this pack and licensed CC BY-SA 4.0. The
fonts are OFL-1.1. The catalog records the source of each icon.

Icons are based on Arcticons by the Arcticons Team and contributors (github.com/Arcticons-Team/Arcticons), licensed CC BY-SA 4.0 (creativecommons.org/licenses/by-sa/4.0). Changes: lines redrawn thinner in black (white on dark tiles) and placed on colour tiles with a hard shadow. These modified icons are licensed CC BY-SA 4.0. App mapping from Arcticons, GPL-3.0.

Third-party material is listed in [LICENSE-THIRD-PARTY.md](LICENSE-THIRD-PARTY.md).
