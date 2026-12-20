# Inteli Note

**Notes that can do math.** An Android notes app where every line is also a calculator,
inspired by [Numi](https://numi.app) and inspired by Apple's Human Interface Guidelines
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

- **Calculations inline.** Type `12 × 4 =` to see 48 after the equals sign. Omit the final `=` to see the answer on the right. Press Enter to keep writing.
- **Natural language.** Supports `20% of 50`, `5% off 100`, `$30 in EUR`, `72 °F to °C`,
  `3 GB in MB`, `10 km / 2 h`, `today + 2 weeks`, `time in Tokyo`, `255 in hex`, `sqrt 16`,
  `5!` and `1.2 million`.
- **Variables and totals.** Try `rent = 1450`, then `rent × 12`. Use `prev` for the previous result.
  A blank line or heading starts a fresh section for `total`, `sum` and `avg`. Type `grand total`
  on its own line to add all sections so far, including the current one. For example, a lunch
  of 30 and dinner of 18 give 48 even if you show a subtotal after each meal.
- **Notes first.** `# Headings`, `// comments` and `Label: 12 + 3` are supported, and prose
  lines are left alone.
- **Multiple pads.** Pin, duplicate, swipe to delete (with undo), and share text from any app
  into a new pad.
- **Full-text search.** Uses SQLite FTS4 with prefix matching and highlighted hits.
- **Currency.** Covers 46 currencies, with optional refresh approximately every 12 h from open.er-api.com. Built-in
  rates are available before the first refresh. The last saved table works offline.
- **Folders.** Tap All notes to create a folder. Long-press a note to move it.
- **Formatting.** While typing, tap Aa for headings, emphasis, code, quotes and lists. Use `==highlight==` and `++underline++` for additional styles. Tap a checkbox to mark it complete.
- **Attachments.** Add photos, drawings and voice recordings below the text. Recordings stay on this device. Pause and resume while recording or skip 15 seconds during playback.
- **Titles.** A note uses its first line until you give it a title. Use More → Rename to change it.
  Search matches custom titles and note text.
- **Typography.** Geist Sans sets the interface, Geist Serif marks headings inside notes, and
  Geist Mono aligns answers. Settings → Note font also offers Geist Pixel and stylistic variants.
- **Adaptive results.** Long calculations get a separate answer line when needed. The extra
  space is display-only. Copying with results and sharing use the same precision and exchange
  rates as the editor.
- **Glass controls.** Search stays beside the compose button at the bottom of the library.
  Navigation and math controls float over content with [Haze](https://github.com/chrisbanes/haze)
  on Android 12+ and a frosted tint on earlier versions.

## Draw in a note

Tap the drawing tool, or choose Handwriting from the paperclip menu. The selected tool rises
above the others. Select the colour ring to change ink or tap + to adjust stroke width.
The highlighter remembers its own colour. Use the ruler for straight lines. The checkmark
saves a PNG without the paper guides. Closing a blank drawing adds no attachment.

## Split a trip

List everyone sharing the expenses, including people who did not pay. Use a heading for
each day. Write the payer, a plus sign, the amount and the number sharing it. A line
beginning with a dash describes the payment.

```text
People: William, Shaun, Asha, Kai, Lea, Dev
# 17 December
William + $20/6
- Taxi ride
Shaun + $170/6
- Lunch
# 18 December
William + $50/6
- Hotel
```

Tap **Shared expenses** to review payments or tap a person's initials to add a local photo.
Here the total is $240 and each share is $40. William gets $30 back, Shaun gets $130 back
and the other four each owe $40.

[Website](https://nachikethreddyy.github.io/intelli-note/) · [Privacy policy](https://nachikethreddyy.github.io/intelli-note/privacy/)

## Project layout

| Module    | What                                                                       |
|-----------|----------------------------------------------------------------------------|
| `engine/` | Pure Kotlin calculator (lexer, parser, units, currency, dates). JVM tests. |
| `app/`    | Jetpack Compose UI, Room + FTS storage, DataStore settings.                |

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

- **In-app updates.** Google Play handles updates for Play builds. Direct GitHub APKs built with `-PgithubUpdates=true` check GitHub releases (at most every 6 hours, or on demand in
  Settings → Software update), show an *Update Available* card, download the APK and hand it to
  Android's installer, which asks you to confirm.

## Build

Requires JDK 17+ and the Android SDK (platform 36).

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
uploads whose version code is higher than every earlier one. The workflow uses seconds since 2025-01-01 UTC
(`$(($(date -u +%s) - 1735689600))`). Use the same formula for manual Play builds and upload in
build order. Start a fresh workflow run when the bundle needs a new code. Retrying only the
publish job reuses the original bundle.

One-time setup: the first AAB for a new app must be uploaded by hand in Play Console. Also create
a `google-play` environment in the repo settings (optionally with required reviewers) to gate uploads.

## Credits

- Behaviour inspired by Numi (closed source). The engine is an independent implementation.
- Geist fonts © Vercel, SIL Open Font License 1.1 (`app/src/main/assets/licenses/`).

## Screenshots

| Notes | Editor | Dark | Geist Pixel | Settings |
|---|---|---|---|---|
| ![](docs/screenshots/home_light.png) | ![](docs/screenshots/editor_light.png) | ![](docs/screenshots/editor_dark.png) | ![](docs/screenshots/editor_pixel.png) | ![](docs/screenshots/settings_light.png) |
