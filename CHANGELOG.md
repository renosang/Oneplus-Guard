# Changelog

All notable changes to **OnePlus Guard** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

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
