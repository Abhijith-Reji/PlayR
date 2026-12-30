# PlayR

An offline-first local video player for Android built with Kotlin, Jetpack Compose (Material 3), and Media3 (ExoPlayer).

No accounts, no streaming — just your own local video files organized into a poster-driven library with optional TMDB metadata lookup.

## Features

- **Local Folder Library:** Pick any root folder using Android's Storage Access Framework (`OpenDocumentTree`) with no broad storage permission required. Supported formats: `mkv`, `mp4`, `avi`, `mov`, `m4v`, `ts`, `webm`.
- **Automatic Title & Episode Parsing:** Groups folders into movies or series with season/episode detection, custom title/category overrides, favorites pinning, local search, filtering (`All`, `Movies`, `Series`, `Kdrama`, `Anime`, `Other`), and sorting (`Name`, `Recently added`, `Recently watched`).
- **Built-in Video Player:**
  - Media3 ExoPlayer with hardware-first decoding and [`nextlib-media3ext`](https://github.com/anilbeesetti/nextlib) FFmpeg software-decoder fallback
  - Fullscreen mode with sensor-landscape lock and optional Picture-in-Picture (16:9, respects the Settings toggle)
  - Gestures: tap to toggle controls, double-tap left/right to seek, double-tap center to play/pause, long-press for 2× speed, horizontal drag to scrub, and vertical drag for brightness and volume
  - Interactive seek bar with frame-thumbnail previews (thread-safe `MediaMetadataRetriever` handling)
  - Audio & subtitle track selection plus external subtitle loading (`.srt`, `.vtt`, `.ass`/`.ssa` MIME detection)
  - Playback speed selector (`0.5x`, `1x`, `1.5x`, `2x`) and resize modes (`Fit to screen`, `Crop to fill`, `Stretch`)
  - Finished videos restart cleanly from `0:00`, sleep timer, keep-screen-awake option, and auto-play next episode with an `Up Next` countdown when playback ends
- **External Player Support:** Choose `Built-in player`, `Always ask`, or a specific installed video player app via `FileProvider` / `ACTION_VIEW`.
- **Watch History & Storage Overview:** Continue Watching strip, date-grouped watch history with clear/remove actions, storage breakdown pie chart (`Movies` vs `Series`), and single-file or full-title deletion with error reporting.
- **Local Backup & Restore:** Export and import watch progress, favorites, hidden titles, category overrides, title overrides, and cached metadata as JSON via SAF.
- **Optional TMDB Metadata:** Auto-fetches and caches posters, backdrops, ratings, genres, and synopses using OkHttp with Cloudflare DNS-over-HTTPS and 10s timeouts, plus a paginated manual TMDB search dialog. Supports either a TMDB API key or a Read Access Token (Bearer auth).

## Tech Stack

- **Language & UI:** Kotlin `2.2.10`, Jetpack Compose (BOM `2026.02.01`), Material 3
- **Media:** AndroidX Media3 `1.10.1` (`exoplayer`, `ui`, `datasource`, `session`), `nextlib-media3ext` `1.10.1-0.13.0` (FFmpeg decoders)
- **Networking:** OkHttp `4.12.0` + `okhttp-dnsoverhttps`
- **Storage:** Storage Access Framework (SAF) + `SharedPreferences` (JSON backup/restore)
- **Build:** Gradle Wrapper `9.5.0`, AGP `9.3.0`, JDK `21` toolchain, `minSdk 25`, `compileSdk 36.1`, `targetSdk 36`

## Setup & Building

### Requirements

- Android Studio (JDK 21 / Gradle 9.5 wrapper)
- Android SDK (`minSdk 25`, `compileSdk 36.1`, `targetSdk 36`)

### Configure TMDB (Optional)

PlayR reads TMDB credentials from `local.properties` (ignored by Git and never committed). Configure either or both:

```properties
TMDB_API_KEY=your_tmdb_api_key_here
TMDB_READ_ACCESS_TOKEN=your_tmdb_read_access_token_here
```

Leave them blank if you only want offline local playback — builds and tests still succeed without TMDB credentials.

### Build & Test

```bash
# macOS / Linux
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug

# Windows
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

## Known Limitations

- External players do not report watch progress back to PlayR, and subtitles may not carry over.
- Automated test coverage is currently focused on filename parsing, subtitle MIME resolution, and TMDB auth/URL helpers.
- All state is currently stored in `SharedPreferences` inside a single-Activity Compose architecture.

## Future Enhancements

- **Architecture & Persistence:** Migrate library, watch progress, and history from `SharedPreferences` to Room, adopt MVVM (`ViewModel` + `StateFlow`) with a lightweight manual DI container, and split large screens (especially `PlayerScreen.kt`) into focused modules.
- **Player & UI Polish:** Fix portrait transport-button spacing when only `Prev Ep` or `Next Ep` is visible, improve long single-word title wrapping on posters, evaluate `SurfaceView` vs `TextureView` for HDR/4K playback, and throttle background `MediaMetadataRetriever` thumbnail calls when scrolling large folders.
- **Additional Features:** Multi-root library folders, adaptive tablet/foldable/TV layouts, custom collections/playlists, subtitle styling options, and an in-app Open Source Licenses screen covering `nextlib-media3ext` and bundled native dependencies.
- **Quality & Release Readiness:** Expand unit and Compose UI test coverage, add GitHub Actions CI, enable R8 release shrinking with verified keep rules, evaluate ABI splits for lean APK sizes, adopt a final `applicationId`, add screenshots/demo media, and publish signed releases.
- **Branding & Test Hygiene:** Add the official TMDB logo alongside the attribution notice and replace sample show/platform names in unit test fixtures with fictional titles.

## Attribution

> This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.

*When publishing builds or showcasing screenshots, include the official TMDB logo (displayed less prominently than PlayR's branding) per [TMDB's API Terms of Use](https://www.themoviedb.org/api-terms-of-use).*

Playback decoding uses [`nextlib-media3ext`](https://github.com/anilbeesetti/nextlib) (GPL-3.0). Native dependency license notices are bundled inside the library's AAR (`assets/native-dependencies`).

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
