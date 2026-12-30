# PlayR — Project Overview

> Shareable technical overview of **PlayR**, an offline-first local video player for Android (GPL-3.0). Contains **no secrets, API keys, or device identifiers**.

---

## 1. Summary

- **Name:** PlayR
- **Current Package / App ID:** `io.github.abhijithreji.playr`
- **Platform:** Android (Kotlin + Jetpack Compose + Material 3)
- **Core Idea:** Organize local video folders into a clean, poster-driven library with optional TMDB metadata lookup — no accounts, no cloud streaming, and no proprietary Cast SDKs.
- **License:** GNU General Public License v3.0 (**GPL-3.0**), see `LICENSE`.

---

## 2. Feature List

### Local Library & Scanning
- Root folder selection via Android's **Storage Access Framework (SAF)** (`OpenDocumentTree`) with persistable permissions — no broad storage permission required.
- Recursive folder scanning (`SafMediaScanner.kt`) for `mkv`, `mp4`, `avi`, `mov`, `m4v`, `ts`, and `webm`.
- Top-level folders become movie or series entries; loose files at the root become single-file movies.
- Category filters (`All`, `Movies`, `Series`, `Kdrama`, `Anime`, `Other`), sorting (`Name`, `Recently added`, `Recently watched`), favorite pinning, local search, and swipe navigation across `Library`, `Search`, and `Settings`.
- Title management: rename title, override/reset category, rename category tag, hide/remove from library (restorable from Settings), mark watched/unwatched, share video via `ACTION_SEND`, and delete a single file or entire title with accurate error reporting (`file://` and SAF `content://` URIs).
- "Needs attention" banner for multi-file titles without season/episode patterns.

### Filename Parsing & Optional TMDB Metadata
- `FilenameParser.kt` strips bracketed tags, separators, and common release tokens to extract title, year (`1920–2030`), season, episode, and episode title.
- Optional TMDB integration (`TmdbClient.kt`):
  - Auto-fetches metadata after folder scans with opposite-type fallback and title/year ranking.
  - Paginated manual TMDB search dialog (`search/multi`) on the Detail screen.
  - Supports either `TMDB_API_KEY`, `TMDB_READ_ACCESS_TOKEN` (Bearer header), or both, without logging URLs or credentials.
  - Uses a shared OkHttp client with **Cloudflare DNS-over-HTTPS** (`https://cloudflare-dns.com/dns-query`), 10s connect/read timeouts, and proper HTTP response closing.
  - Caches poster and backdrop images locally (`cacheDir/posters`, SHA-256 filenames) using atomic `.tmp` writes via the shared OkHttp client.
- Extracts resolution, duration, and codec tags via `MediaMetadataRetriever` (with filename fallback) and episode thumbnails under `cacheDir/episode_thumbs`.

### Built-in Video Player
- **Media3 ExoPlayer** with **`nextlib-media3ext` (`NextRenderersFactory`)**: starts on hardware/platform decoders (`EXTENSION_RENDERER_MODE_ON`) and falls back to FFmpeg software decoding (`EXTENSION_RENDERER_MODE_PREFER`) on decoder capability errors while preserving playback position.
- Fullscreen toggle with hidden system bars and sensor-landscape orientation lock.
- Picture-in-Picture (16:9) guarded and toggled by the Settings **Picture-in-picture** preference.
- Touch gestures: tap to toggle controls, double-tap left/right to seek, double-tap center to play/pause, long-press for 2× speed (restores selected speed on release), horizontal drag to scrub, and vertical drag left/right for brightness and volume.
- Interactive seek bar with floating frame-thumbnail previews backed by a thread-safe `VideoThumbnailRetriever` (synchronized `MediaMetadataRetriever` access, non-blocking release, no unsafe recycling of displayed bitmaps).
- Playback speed selector button and dialog (`0.5x`, `1x`, `1.5x`, `2x`) in both portrait and fullscreen control bars.
- Audio & subtitle track selectors plus external subtitle loading with automatic MIME detection (`.srt`, `.vtt`, `.ass`/`.ssa`).
- Video resize modes: `Fit to screen`, `Crop to fill`, `Stretch`.
- Finished videos restart cleanly from `0:00`, `MediaSession` transport callbacks, keep-screen-awake option, sleep timer, and `Up Next` auto-play countdown triggered only on `Player.STATE_ENDED`.

### External Player Support
- Settings options: `Built-in player`, `Always ask` (Android chooser), or a specific installed video player app.
- Uses `FileProvider` for `file://` URIs and `FLAG_GRANT_READ_URI_PERMISSION`.

### Watch History, Storage Overview & Backup
- **Continue Watching** horizontal strip on the Library screen.
- **Watch History** screen grouped by `Today` / `Yesterday` / date with per-item removal and clear-all confirmation, plus a recent 4-item preview in Settings.
- **Storage Overview** screen with a Canvas pie chart (`Movies` vs `Series`), sorted file list, and single-file deletion.
- **Local JSON Backup/Restore** for watch progress, categories, category labels, title overrides, cached metadata, favorites, and hidden titles via SAF.
- Reactive Settings UI state (including immediate Seek increment updates).

---

## 3. Architecture & File Map

PlayR uses a single-module **MVVM + Room + manual DI (`AppContainer`)** architecture with `StateFlow<LibraryUiState>` as the single source of truth. `PreferenceStore` handles lightweight toggles, the one-time Room migration flag, and v1-compatible JSON backup serialization/parsing.

```text
app/src/main/java/io/github/abhijithreji/playr/
├── PlayrApplication.kt              # Holds manual DI AppContainer
├── MainActivity.kt                  # Edge-to-edge Compose entry point
├── di/
│   └── AppContainer.kt              # Wires Room DB, repositories, scanner, TMDB, ViewModel factory
├── data/
│   ├── MediaModels.kt               # Domain models, CastMember, TitleMetadata, WatchProgress
│   ├── FilenameParser.kt            # Regex title/year/season/episode parser
│   ├── SafMediaScanner.kt           # Recursive SAF folder scanner
│   ├── PreferenceStore.kt           # Settings toggles + v1 JSON backup helpers
│   ├── TmdbClient.kt                # Shared OkHttp + DoH TMDB v3 client (+ credits/details)
│   ├── db/                          # Room v1 entities, DAOs, database, LegacyPreferencesMigrator
│   └── repository/                  # LibraryRepository & PlaybackRepository
├── playback/
│   ├── ExternalPlayerSupport.kt     # Query/launch external video apps
│   ├── VideoFrameCache.kt           # Throttled/LRU thumbnail & tech-info cache
│   └── VideoThumbnailRetriever.kt   # Thread-safe seek-preview frame cache
└── ui/
    ├── PlayrApp.kt                  # Navigation shell, hoisted BottomNavigationBar, transitions
    ├── PlayrUi.kt                   # Shared cards, bottom nav, image/tag loaders
    ├── LibraryScreen.kt             # Home grid, filters, sort dialog, continue watching
    ├── SearchScreen.kt              # Local title search
    ├── DetailScreen.kt              # External-player detail view & episode list
    ├── PlayerScreen.kt              # ExoPlayer orchestrator, gestures, PiP, sheets/dialogs
    ├── HistoryScreen.kt             # Borderless date-grouped watch history
    ├── SettingsScreen.kt            # Settings + StorageOverviewScreen
    ├── LicensesScreen.kt            # In-app Open Source Licenses & TMDB attribution
    ├── player/                      # PlayerModels, PlayerControls, PlayerSheets, PlayerDialogs
    ├── viewmodel/                   # LibraryViewModel & PlayerViewModel / PlayerPlaybackRules
    └── theme/                       # Color.kt (single palette source), Theme.kt, Type.kt
```

Tests:
- `app/src/test/java/io/github/abhijithreji/playr/data/FilenameParserTest.kt`
- `app/src/test/java/io/github/abhijithreji/playr/PlaybackAndTmdbTest.kt`
- `app/src/test/java/io/github/abhijithreji/playr/data/TmdbClientDetailsTest.kt` (Robolectric)
- `app/src/test/java/io/github/abhijithreji/playr/data/db/PlayrEntityMappingTest.kt` (Robolectric)
- `app/src/test/java/io/github/abhijithreji/playr/data/db/RoomDaoTest.kt` (Robolectric)
- `app/src/test/java/io/github/abhijithreji/playr/ui/viewmodel/PlayerPlaybackRulesTest.kt`
- `app/src/test/java/io/github/abhijithreji/playr/ExampleUnitTest.kt`
- `app/src/androidTest/java/io/github/abhijithreji/playr/ExampleInstrumentedTest.kt`

---

## 4. Tech Stack & Configuration

| Item | Version / Value |
| --- | --- |
| Gradle Wrapper | `9.5.0` (JDK `21` daemon toolchain via Foojay) |
| Android Gradle Plugin | `9.3.0` |
| Kotlin | `2.2.10` |
| Compose BOM | `2026.02.01` (Material 3 + `material-icons-extended`) |
| `minSdk` / `compileSdk` / `targetSdk` | `25` / `36.1` / `36` |
| Media3 (`exoplayer`, `ui`, `datasource`, `session`) | `1.10.1` |
| `io.github.anilbeesetti:nextlib-media3ext` | `1.10.1-0.13.0` (GPL-3.0, FFmpeg decoders) |
| OkHttp + `okhttp-dnsoverhttps` | `4.12.0` |
| Permissions | `INTERNET` only |

Secrets & build config:
- `TMDB_API_KEY` and `TMDB_READ_ACCESS_TOKEN` are optional and loaded into `BuildConfig` from `local.properties` (never committed).
- Release builds enable R8 (`optimization.enable = true`) with `app/proguard-rules.pro` and produce a **universal APK**.
- Release signing reads `PLAYR_STORE_FILE`, `PLAYR_STORE_PASSWORD`, `PLAYR_KEY_ALIAS`, and `PLAYR_KEY_PASSWORD` from environment variables or `local.properties` (never committed).
- `.gitignore` excludes `local.properties`, `.idea/`, `.kotlin/`, `.agents/`, `skills-lock.json`, `reference-ui/`, `git-workflow-log/`, `.env*`, `*.jks`, and `*.keystore`.

---

## 5. Build & Test Commands

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

On Windows, use `.\gradlew.bat`. Both commands succeed even when TMDB keys are unset.

---

## 6. Known Limitations

- External players do not report watch progress back to PlayR, and subtitles may not carry over.
- Automated tests cover filename parsing, subtitle MIME detection, and TMDB auth/URL helpers; UI, player, SAF, and live TMDB flows are not yet covered by automated tests.
- Release shrinking/R8 optimization is currently disabled (`optimization.enable = false`).

---

## 7. Future Enhancements

### Architecture & Maintainability
- Migrate from `PlayrApp.kt` + `SharedPreferences` to single-module **MVVM** (`ViewModel` + `StateFlow`), lightweight manual DI (`AppContainer`), and **Room** for library titles, watch progress, history, overrides, favorites, and hidden titles (retaining lightweight preferences for toggles and JSON backup/restore).
- Split `PlayerScreen.kt` into focused components (`PlayerSurface`, `PlayerControls`, `PlayerGestures`, `PlayerDialogs`, and a state holder / `ViewModel`) and extract dialogs/rows out of `DetailScreen.kt` and `SettingsScreen.kt`.
- Remove unused helpers/composables (e.g., `MiniPlayerBar`, `AddFolderCard`, `QuickAction`, `largestFiles`), clean up duplicate/template imports and unused colors in `colors.xml`, and adopt a permanent `applicationId` (e.g., `io.github.<username>.playr`) before public releases.

### Player & UI Polish
- Fix portrait `PlayerScreen` center transport-button spacing/overlap when only `Prev Ep` or `Next Ep` is displayed.
- Improve long single-word title wrapping on Library poster cards.
- Throttle and share `MediaMetadataRetriever` work inside `AsyncVideoThumbnail` and `FileInfoTags` when scrolling large folders.
- Evaluate `SurfaceView` vs `TextureView` for HDR and 4K playback performance.
- Add stronger scrim/contrast options behind top overlay buttons on very bright video frames when no TMDB backdrop is available.

### Features
- Support multiple root library folders.
- Adaptive layouts for tablets, foldables, and Android TV / D-pad navigation.
- Smart collections/playlists, subtitle styling controls, and background audio / `MediaSessionService`.
- In-app **Open Source Licenses** screen surfacing notices bundled by `nextlib-media3ext` (`assets/native-dependencies`).

### Testing, CI & Release Readiness
- Expand unit tests for TMDB parsing/ranking, Room DAOs (via Robolectric or instrumented tests), and player state logic; add key Compose UI / journey tests.
- Add a GitHub Actions CI workflow running `:app:testDebugUnitTest` and `:app:assembleDebug` without requiring TMDB secrets.
- Enable R8 shrinking with verified keep rules for Media3, `nextlib-media3ext`, and OkHttp, evaluate ABI splits (`arm64-v8a`, `armeabi-v7a`, `x86_64`), and configure release signing outside the repository for versioned GitHub Releases.
- Add the official TMDB logo (less prominent than PlayR branding) alongside the attribution notice, replace commercial show/platform names in `FilenameParserTest.kt` with fictional fixtures, and embed screenshots/demo GIFs and an architecture diagram in `README.md`.

---

## 8. Attribution & License

> This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.

Playback decoding uses [`nextlib-media3ext`](https://github.com/anilbeesetti/nextlib) (GPL-3.0). Native dependency notices are bundled in `assets/native-dependencies` inside the AAR.

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see `LICENSE`.
