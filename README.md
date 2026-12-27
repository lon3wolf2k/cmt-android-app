# CMT Android app

Android app for the races of [corfumountaintrail.com](https://corfumountaintrail.com): upcoming events in Greek and English, each race with its schedule, aid stations and elevation profile, and a live map that shows where you are on the race route.

The data comes from the site's **Race Series Manager** plugin (1.31 or newer):

| Endpoint | Used for |
| --- | --- |
| `GET /wp-json/rsm/v1/app/events?lang=el\|en&when=all` | Events with their races, aid stations and GPX (ETag, so an unchanged sync is a 304) |
| `gpx.url` of each race | The route, saved on the phone and refreshed when `gpx.modified` changes |
| `offline_map` (also `/wp-json/rsm/v1/app/offline-map`) | The Corfu `.pmtiles` file for the offline map, checked with its sha256 |

Maps are free and need no key or account: [MapLibre Native](https://maplibre.org) with the [OpenFreeMap](https://openfreemap.org) style online, and the site's `.pmtiles` file offline. Map data © OpenStreetMap contributors. The GPS position never leaves the phone.

## Build

- Android Studio (recent stable). Open the project folder; Gradle 8.14.3 comes with the wrapper.
- Gradle 8.14.3 cannot run on JDK 25. `gradle/gradle-daemon-jvm.properties` asks Gradle to run on JDK 21 and to download it if none is installed. If Android Studio still says "incompatible with Gradle JVM 25", set **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** to `jbr-21` (or any JDK 17–24), run `gradlew --stop`, and sync again. Also check that the `JAVA_HOME` environment variable does not point to JDK 25.
- `compileSdk` / `targetSdk` 36 (Google Play requires API 36 for new apps and updates since 31 Aug 2026), `minSdk` 26.
- `./gradlew testDebugUnitTest` runs the unit tests (GPX parsing, route matching, API models, offline style).
- `./gradlew assembleDebug` builds `app/build/outputs/apk/debug/app-debug.apk`.
- Every push and pull request is built by GitHub Actions; the debug APK is attached to the run as `cmt-debug-apk`.

### Release for Google Play

- Application id on Google Play: `com.lon3wolf2k.cmt` (permanent). Raise `versionCode` for every upload.
- Android Studio: **Build → Generate Signed App Bundle → Android App Bundle**, with the upload key. Keep the key and its passwords outside this repository, with a backup.
- Command line: put `cmt.signing=C:/path/to/keystore.properties` in `~/.gradle/gradle.properties` (keys: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`), then `./gradlew bundleRelease` writes `app/build/outputs/bundle/release/app-release.aab`.
- Privacy policy: <https://lon3wolf2k.github.io/cmt-privacy/> (`PRIVACY_URL`, also linked in Settings).

The site address and the online map style are in `app/build.gradle.kts` (`SITE_URL`, `ONLINE_STYLE_URL`).

## Test on Windows 11

1. **Emulator:** Device Manager → a Pixel with a *Google Play* image (API 36). Run the app, open a race, tap *Show my live position*.
2. **Route playback:** in the emulator's *Extended controls → Location*, load the race GPX (download it from the race page on the site) and press *Play*; set the speed to walk or run along the route. `adb emu geo fix <lon> <lat>` sets one point, e.g. off the route to see the off-route warning.
3. **Offline:** after a sync, switch on airplane mode; events, routes and (once downloaded in Settings) the Corfu map still work.
4. **Languages:** Settings → Language (Phone / Ελληνικά / English).
5. **Phone:** Developer options → USB debugging (or Wireless debugging), Google USB Driver or the maker's driver on Windows, then Run from Android Studio.
6. **Play Console:** internal testing first, then a closed test (new personal accounts: at least 12 testers for 14 days) before production.

## Layout

- `domain/` – pure Kotlin: GPX parser, route matcher (km done/left, off-route, next station), offline map style. Unit-tested on the JVM.
- `data/` – API client (OkHttp, kotlinx.serialization), offline-first caches for events, GPX and the offline map, in-app language.
- `ui/` – Jetpack Compose screens: events, event (tabs: races, schedule, rules…), race, live map, settings.
