# Changelog

All notable changes to **OnePlus Guard** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.3.0] - 2026-12-13

See full bilingual release notes in [changelogs/v1.3.0.md](changelogs/v1.3.0.md).

### Added
- **Customize Tab (`Tùy biến`) & Fluid Cloud Lyrics (LSPosed API 100–102):** Dual-mode Root + optional LSPosed integration (adapted from `Luckyumimi/Color-lyric`, Apache-2.0) supporting 1–2 line lyrics, word-by-word highlight & lift, blurred album artwork, dynamic album color tint (`Gradient` / `OKLCH` / `Texture`), border progress, HDR highlight, AOD lyrics (ColorOS 16/17), Bound Music Players selector, 12-source priority ordering, Manual Lyrics Search with Now Playing auto-fill & artwork thumbnails, inline Recent Cached Lyrics, Auto-Translate (free Google Translate + DeepSeek/OpenAI/OpenRouter AI API), and 1-tap Root `Restart SystemUI`.
- **Horizontal Swipe Navigation (`HorizontalPager`):** Swipe left/right smoothly across all 4 main tabs.
- **In-App Markdown Changelog Renderer & History Viewer (`MarkdownContent` & `ChangelogBottomSheet`):** Renders GitHub Flavored Markdown (colored category badges, bold, inline code, tables, clickable links, and automatic bilingual filtering) inside both the OTA update sheet and the new **Settings → Changelog** viewer (offline bundled notes + live GitHub Releases history).

### Fixed
- **Chipset Detection (`RootUtils`):** Fixed false `Snapdragon 8 Gen 3` detection on shared `pineapple` board platforms; prioritized exact SoC model lookup and expanded newer Qualcomm/MediaTek SoCs.
- **LSPosed Service Binding:** Switched to official `XposedProvider` and expanded `module.prop` to `minApiVersion=100` / `targetApiVersion=102`.
- **Fluid Cloud Edge Clearance:** Prevented mini album cover and waveform from overlapping lyrics across all capsule widths.

### Improved
- **Compact 4-Tab Floating Pill NavBar:** Streamlined to `Device` · `Updates` · `Guard` (`Post-OTA` / `Backup` / `Manual`) · `Customize`.
- **Viewport-Fitted Customize Layout:** 2-row header card + 4 compact inner categories (`Lyrics` · `Display` · `Effects` · `Sources`) cleanly above the NavBar with marquee song titles and cached album covers.

## [1.2.0] - 2026-12-13

### Added
- **In-App Self-Update (App OTA via GitHub Releases):**
  - **Automatic Startup Check:** Silently checks `releases/latest` on GitHub at app launch and prompts with an Aquamorphic `AppUpdateBottomSheet` whenever a newer semantic version is available (respecting **"Skip this version"** preferences).
  - **Manual Check in Settings:** Added an **"App Update / Cập nhật ứng dụng"** row in **Settings → Storage & About** with live checking state and quick-open badge when a new release is detected.
  - **Direct APK Download & Installer:** Streams the signed release APK into `cacheDir/app_updates/` with live `%` progress and launches Android's package installer via `FileProvider` (`REQUEST_INSTALL_PACKAGES`).

## [1.1.0] - 2026-12-13

### Added
- **Multi-Source Beta OTA Discovery (`Cập nhật` → `Beta`):**
  - **Direct OPPO Beta / RC Query:** Queries OPPO `taste` / `gray=1` endpoints and includes a live-device query using `ro.build.version.ota` for enrolled Beta devices, plus expanded `OtaUtils.GENERATION_LETTERS` (`K`, `L`) for Android 17 / ColorOS 17.
  - **Root System OTA Database Scanner (`SystemOtaDbReader`):** 1-tap **"Scan System OTA (`ota.db`)"** button in the Beta channel reads cached Beta packages directly from `/data/data/com.oplus.ota/databases/ota.db` via `libsu` (copied safely to `cacheDir` read-only and cleaned up automatically).
  - **Community Beta Feed (`BetaFeedClient` + `beta-feed.json`):** Queries `beta-feed.json` hosted on GitHub in parallel with OPPO servers, filters by base model & region, deduplicates results, and shows source badges (`Community Beta`, `System ota.db`, `OPPO Beta / RC`) on OTA result cards.
- **Automatic Block Device Read-Only Unlock before Flashing (`RootUtils`):**
  - Checks `blockdev --getro`, resolves symlinks (`readlink -f`), runs `blockdev --setrw`, and clears sysfs `force_ro` when writable to mitigate `Operation not permitted` (`EPERM`) write errors on ColorOS 15–17 Virtual A/B inactive-slot partitions.
- **Friendly Flash Error Diagnosis & Suggested Fixes (`FlashLogBottomSheet`):**
  - Automatically analyzes failed flash/backup logs (`EPERM`, `Read-only`, `Permission denied`, `Android Sparse Image`, `SHA-256 mismatch`, partition overflow, `I/O error`) and displays a clear bilingual **Cause & Suggested Fix** card right inside the log sheet.

### Fixed
- **Flash Log Sheet Flickering (`BottomSheets.kt`):** Stabilized `rememberModalBottomSheetState` with `rememberUpdatedState` + `remember` so `SheetState` is no longer recreated on every log line; kept `dragHandle` and header heights fixed, added stable `itemsIndexed` keys, and switched to flicker-free `scrollToItem`.
- **Immediate Abort on Flash Failure (`MainViewModel.kt`):** Replaced `forEachIndexed` + `return@forEachIndexed` (which acted like `continue`) with a `for` loop + `break` so flashing stops immediately when any partition fails.

## [1.0.0] - 2026-12-03

### Added
- **5-Tab Floating Pill Navigation Bar (ColorOS 17 Aquamorphic UI):**
  - Spring-physics floating pill navigation bar (`Thiết bị` | `Cập nhật` | `Sau OTA` | `Sao lưu` | `Thủ công`) with press scale, icon bounce, horizontal expanding active label, and tactile haptic feedback.
- **Tab 1 — Device Dashboard (`Thiết bị`):**
  - Custom vector OnePlus smartphone hero card (`OnePlus 12` / `CPH2573`), Android version, tap-to-copy OS Build ID.
  - Uniform 2×2 hardware & system specs grid (Chipset, RAM / Storage, Root Manager with clean version formatting, Virtual A/B status).
  - Visual Active → Target (Inactive) Slot flow.
  - **OTA-Pulse Style Settings Sheet:** Theme mode (`Auto` / `Light` / `Dark`), **AMOLED Pure Black**, instant **Vietnamese / English** switching, **Auto ARB Detection**, **Haptic Feedback**, and storage paths overview.
- **Tab 2 — OTA Update Checker, Downloader & Partition Extractor (`Cập nhật`):**
  - Simple 1-tap Region (`IN` | `EU` | `GLO` | `CN` | `NA`) + Release Channel (`Official` | `Beta`) selector powered by bundled `oneplus.json` regional hardware catalog.
  - Detailed **OTA Details Bottom Sheet** displaying Official/Beta badge, Android version, Security Patch, live **ARB (Anti-Rollback)** status extracted from `xbl_config.img` via HTTP Range, file size, NV Identifier, Project ID, build date, clickable MD5, and target version.
  - **In-App Changelog Viewer:** Fetches and renders official release notes directly inside the app without opening an external browser.
  - **Floating Download Progress FAB & Download Manager:** Bottom-right circular FAB with live progress ring and `%` indicator, saving firmwares directly to `/sdcard/OnePlus Guard/Firmware/<firmware_name>.zip`.
  - **Payload Partition Extractor (`payload.bin`):** Extracts individual partitions (`init_boot`, `recovery`, `abl`, etc.) directly from remote OTA URLs (HTTP Range) or local `.zip` files into `/sdcard/OnePlus Guard/Extracted/` with `sha256sums.txt`.
- **Tab 3 — Post-OTA 3-Partition Flasher (`Sau OTA`):**
  - Dedicated universal flasher for `init_boot.img`, `recovery.img`, and `abl.img` targeting the Inactive Slot (zero `.img` files bundled in APK).
  - 1-tap **Load from Latest Backup**, `OpenDocument` picker, and tap-to-copy middle-ellipsis SHA-256.
- **Tab 4 — Active Slot Partition Scanner & Backup (`Sao lưu`):**
  - Pinned header & bottom actions with an independently scrollable partition list showing real sizes (`blockdev --getsize64`), full descriptions, and automatic background SHA-256 calculation for visible partitions.
  - Single-partition 1-tap backup, multi-select batch backup to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/` + `sha256sums.txt`, and extra partition discovery.
- **Tab 5 — Manual Flasher (`Thủ công`):**
  - Flash any raw `.img` to common or custom partitions targeting `Inactive`, `Active`, or `No Suffix`.
- **Root Safety & Verification (`libsu` + `FLAG_MOUNT_MASTER`):**
  - Android Sparse Image rejection (`0x3AFF26ED`), partition name sanitization, block device existence & `blockdev --getsize64` size validation, `dd bs=4096 conv=fsync`, `sync` + `blockdev --flushbufs`, and fast `head -c | sha256sum` verification.
  - Anti-Rollback (ARB) confirmation sheet for `abl` flashing, live non-dismissible terminal log sheet, and Power Menu (`Reboot`, `Fastbootd`, `Bootloader`, `EDL 9008` with double confirmation).
