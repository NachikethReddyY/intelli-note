# Intelli Note

**Notes that can do math.** An Android notes app where every line is also a calculator,
inspired by [Numi](https://numi.app) and designed to Apple's Human Interface Guidelines
(iOS 26 Liquid Glass).

```
# Trip to Lisbon
Flights: $420 × 2                      $840.00
Hotel: €95 × 4                         €380.00
Total in USD                         $1,286.71
rent = 1450                              1,450
5 km in miles                         3.107 mi
today + 3 weeks                 Sun 3 Jan 2027
time in Tokyo                    Sun 19:00 JST
```

## Features

- **Calculations inline.** Results appear right-aligned beside each line. Tap one to copy it.
- **Natural language.** Supports `20% of 50`, `5% off 100`, `$30 in EUR`, `72 °F to °C`,
  `3 GB in MB`, `10 km / 2 h`, `today + 2 weeks`, `time in Tokyo`, `255 in hex`, `sqrt 16`,
  `5!` and `1.2 million`.
- **Variables and totals.** `rent = 1450`, then `rent × 12`. `sum`, `avg` and `prev` work over the
  block above.
- **Notes first.** `# Headings`, `// comments` and `Label: 12 + 3` are supported, and prose
  lines are left alone.
- **Multiple pads.** Pin, duplicate, swipe to delete (with undo), and share text from any app
  into a new pad.
- **Full-text search.** Uses SQLite FTS4 with prefix matching and highlighted hits.
- **Currency.** Covers 46 currencies, refreshed every 12 h from open.er-api.com. Built-in
  rates are used when offline.
- **Typography.** The whole Geist family ships with the app: Sans, Serif (4 styles),
  Mono and Pixel (5 styles). Each family has a role: **Serif Bold** for headings (large titles
  and `# headings`), **Sans** for the interface, **Mono** for numbers and code
  (results, timestamps, keys), and **Pixel** for display moments (the note count, the live
  result readout, empty states). Settings → Typography shows them together. You can still
  pick the body font for notes.
- **Liquid Glass design (iOS 26 HIG).** Controls float on blurred glass over the content.
  The search bar sits at the bottom and shrinks to a circle as you scroll. Also: soft fades
  at the screen edges, large titles, rounded inset groups, iOS switches and capsule segmented
  controls, push/pop transitions, and light and dark modes. The blur uses
  [Haze](https://github.com/chrisbanes/haze) on Android 12+; older devices get a frosted tint.

## Project layout

| Module    | What                                                                       |
|-----------|----------------------------------------------------------------------------|
| `engine/` | Pure Kotlin calculator (lexer, parser, units, currency, dates). JVM tests. |
| `app/`    | Jetpack Compose UI, Room + FTS storage, DataStore settings.                |

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

- **In-app updates.** The app checks GitHub releases (at most every 6 hours, or on demand in
  Settings → Software Update), shows an *Update Available* card, downloads the APK and hands it to
  Android's installer, which asks you to confirm.

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew :engine:test              # calculator tests
./gradlew :app:testDebugUnitTest    # app unit + screenshot tests (Robolectric)
./gradlew :app:assembleDebug        # debug APK → app/build/outputs/apk/debug/
./gradlew :app:assembleRelease      # minified release APK
```

Release signing is read from `INTELLINOTE_STORE_FILE`, `INTELLINOTE_STORE_PASSWORD`,
`INTELLINOTE_KEY_ALIAS` and `INTELLINOTE_KEY_PASSWORD` (environment variables or Gradle
properties). Without them, the release build is signed with the debug key.

Screenshot tests write PNGs to `app/build/screenshots/`.

## Releases

Publishing a release on GitHub (Releases → Draft a new release, with a new `v*` tag) or
pushing a `v*` tag runs the engine tests, builds the APK and attaches it to the release
([`.github/workflows/release.yml`](.github/workflows/release.yml)). The tag sets the app's
version name; a pushed tag with a `-` becomes a pre-release:

```bash
git tag v0.0-beta.2 && git push origin v0.0-beta.2
```

To sign every build with the same key (so each beta installs over the last), add these
repository secrets: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD`. Without them, each build gets a throwaway debug key.

### Google Play

[`.github/workflows/play.yml`](.github/workflows/play.yml) builds a signed AAB and uploads it to a
Play track. Run it by hand from Actions → *Play upload* and pick the track. It refuses to run
without the keystore secrets above. It also needs `PLAY_SERVICE_ACCOUNT_JSON`, the JSON key of a
Google Cloud service account with release access to the app in Play Console. Play only accepts
uploads whose version code is higher than every earlier one; the workflow uses `200000 + run number`, above the manual builds (100001 and 100100 are already used).

One-time setup: the first AAB for a new app must be uploaded by hand in Play Console. Also create
a `google-play` environment in the repo settings (optionally with required reviewers) to gate uploads.

## Credits

- Behaviour inspired by Numi (closed source). The engine is an independent implementation.
- Geist fonts © Vercel, SIL Open Font License 1.1 (`app/src/main/assets/licenses/`).

## Screenshots

| Notes | Editor | Dark | Geist Pixel | Settings |
|---|---|---|---|---|
| ![](docs/screenshots/home_light.png) | ![](docs/screenshots/editor_light.png) | ![](docs/screenshots/editor_dark.png) | ![](docs/screenshots/editor_pixel.png) | ![](docs/screenshots/settings_light.png) |
