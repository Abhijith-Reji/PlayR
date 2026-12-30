# PlayR

An offline-first local video player for Android built with Kotlin, Jetpack Compose (Material 3), Room, and Media3 (ExoPlayer).

No accounts, no streaming, no ads — just your own local video files organized into a poster-driven library with optional TMDB metadata lookup.

## Features

- **Local Folder Library:** Pick any root folder using Android's Storage Access Framework (`OpenDocumentTree`) with no broad storage permission required. Supported formats: `mkv`, `mp4`, `avi`, `mov`, `m4v`, `ts`, `webm`.
- **Automatic Title & Episode Parsing:** Groups folders into movies or series with season/episode detection, custom title/category overrides, favorites pinning, local search, filtering (`All`, `Movies`, `Series`, `Kdrama`, `Anime`, `Other`), and sorting (`Name`, `Recently added`, `Recently watched`).
- **Unified Portrait Player & Content Hero:**
  - Inline 16:9 player with compact scrubber, timestamp toggle, PiP, and fullscreen toggle
  - Clickable title header opening the **More details** sheet (poster zoom, rating, year, origin country, runtime, tagline, synopsis, and **Starring** cast/crew)
  - Season picker sheet + compact horizontal episode strip with **Grid / List toggle** and **All episodes** 6-column grid sheet
  - **More from library** 3-column poster grid below playback, plus a Settings toggle for **Auto-play when opening title**
- **Fullscreen Landscape Player:**
  - Inline `Title Sxx Exx · Ep Title` header, `Tap to Lock` / `Tap to Unlock` control, clean 3-button center row (`-10s`, `Play/Pause`, `+10s`)
  - Bottom bar with `Next Ep`, `Fit`, `Tracks` (Audio/Subtitles + external `.srt`/`.vtt`/`.ass` loader), playback speed (`0.5x`–`2x`), resolution badge, and quick **Playback Settings** dialog (hardware/FFmpeg decoder toggle, sleep timer, auto-play next, keep screen awake)
  - Gestures: double-tap seek/play-pause, long-press 2× speed, horizontal drag scrub with aspect-correct frame preview thumbnails, and vertical brightness/volume drag
- **Watch History & Storage Overview:** Borderless date-grouped watch history with throttled video-frame thumbnails, TV/Movie icons, total duration badges, amber progress bars, quick resume button, and storage pie chart (`Movies` vs `Series`) with single-file or full-title deletion.
- **External Player Support:** Choose `Built-in player`, `Always ask`, or a specific installed video player app via `FileProvider` / `ACTION_VIEW`.
- **Local Backup & Restore:** Export and import watch progress, favorites, hidden titles, category overrides, title overrides, and cached metadata as JSON via SAF (backward-compatible with v1 backups).
- **Optional TMDB Metadata:** Auto-fetches and caches posters, backdrops, ratings, genres, synopses, origin country, runtime/seasons, tagline, status, and cast/crew via OkHttp + Cloudflare DNS-over-HTTPS (`append_to_response=credits`).

## Architecture

PlayR uses a single-module **MVVM + Room + manual DI (`AppContainer`)** architecture:

```mermaid
flowchart TD
    UI["Compose UI (Library, Search, Settings, History, Detail, Player, Licenses)"]
    VM["LibraryViewModel (StateFlow&lt;LibraryUiState&gt;) &amp; PlayerPlaybackRules"]
    Repo["LibraryRepository &amp; PlaybackRepository"]
    Room["PlayrDatabase (Room v1: overrides, progress, metadata)"]
    Prefs["PreferenceStore (settings toggles + v1 JSON backup)"]
    SAF["SafMediaScanner &amp; VideoFrameCache"]
    TMDB["TmdbClient (OkHttp + Cloudflare DoH)"]
    Exo["Media3 ExoPlayer + nextlib-media3ext (FFmpeg)"]

    UI --> VM
    UI --> Exo
    VM --> Repo
    VM --> Prefs
    Repo --> Room
    Repo --> SAF
    Repo --> TMDB
```

## Tech Stack

- **Package / App ID:** `io.github.abhijithreji.playr`
- **Language & UI:** Kotlin `2.2.10`, Jetpack Compose (BOM `2026.02.01`), Material 3, persistent hoisted `BottomNavigationBar` with smooth tab transitions
- **Architecture & Persistence:** Room `2.8.5` (KSP `2.3.6`), Lifecycle ViewModel Compose `2.8.7`, `StateFlow`, SAF, `SharedPreferences` (settings toggles + JSON backup)
- **Media:** AndroidX Media3 `1.10.1` (`exoplayer`, `ui`, `datasource`, `session`), `nextlib-media3ext` `1.10.1-0.13.0` (FFmpeg decoders)
- **Networking:** OkHttp `4.12.0` + `okhttp-dnsoverhttps`
- **Testing & CI:** JUnit 4, Robolectric `4.14.1`, `kotlinx-coroutines-test`, GitHub Actions (`.github/workflows/android-ci.yml`)
- **Build:** Gradle Wrapper `9.5.0`, AGP `9.3.0`, JDK `21` toolchain, `minSdk 25`, `compileSdk 36.1`, `targetSdk 36`, R8 enabled for release builds

## Setup & Building

### Configure TMDB (Optional)

PlayR reads TMDB credentials from `local.properties` (ignored by Git and never committed). Configure either or both:

```properties
TMDB_API_KEY=your_tmdb_api_key_here
TMDB_READ_ACCESS_TOKEN=your_tmdb_read_access_token_here
```

Leave them blank for pure offline playback — builds and CI succeed without TMDB credentials.

### Build & Test

```bash
# macOS / Linux
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Windows
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug

# Release build (R8 enabled; unsigned unless signing config is provided)
./gradlew :app:assembleRelease
```

## Known Limitations

- External players do not report watch progress back to PlayR, and subtitles may not carry over.
- Compose UI instrumented tests are not yet added (unit + Robolectric DAO tests cover filename parsing, subtitle MIME detection, TMDB parsing/URL building, Room DAOs, legacy migration, and playback exit-save rules).

## Attribution

> This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.

*When publishing releases or screenshots, include the official TMDB logo (displayed less prominently than PlayR's branding) per [TMDB's API Terms of Use](https://www.themoviedb.org/api-terms-of-use).*

Playback decoding uses [`nextlib-media3ext`](https://github.com/anilbeesetti/nextlib) (GPL-3.0). See the in-app **Settings → Open source licenses** screen for dependency and notice details.

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
