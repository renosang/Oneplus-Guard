# Changelog

All notable changes to **OnePlus Guard** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0-alpha.2] - 2026-12-03

### Added
- **Floating Pill Navigation Bar (5 Tabs):** Smooth spring-physics floating pill navigation bar inspired by OTA-Pulse (`Thiết bị` | `Cập nhật` | `Sau OTA` | `Sao lưu` | `Thủ công`) with press scale, icon bounce, horizontal expanding active label, and tactile haptic feedback.
- **OTA Update Checker (`Cập nhật`):**
  - Clean 1-tap Region selector (`IN` | `EU` | `GLO` | `CN` | `NA`) + Release Channel (`Official` | `Beta`).
  - Bundled `oneplus.json` device catalog (`OnePlusDeviceCatalog`) that automatically maps regional hardware variants (e.g., OnePlus 12: `CPH2573IN`, `CPH2581EEA`, `CPH2581`, `PJD110`, `CPH2583`).
  - Detailed **OTA Details Bottom Sheet** displaying Official/Beta badge, Android version, Security Patch, live **ARB (Anti-Rollback)** status extracted from `xbl_config.img` via HTTP Range, file size, NV Identifier (`nvId16`), Project ID (`oplusSeparateSoft`), build date, clickable MD5, and target version.
  - **In-App Changelog Viewer:** Fetches and renders official release notes directly inside the app (no external browser redirect).
- **In-App Firmware Downloader & Download Manager:**
  - Floating bottom-right Download FAB with live circular progress ring and `%` indicator.
  - Download Manager Bottom Sheet managing active, completed, failed, and cancelled downloads saved directly to `/sdcard/OnePlus Guard/Firmware/<firmware_name>.zip`.
- **Payload Partition Extractor (`payload.bin`):**
  - Extracts individual partitions (`init_boot`, `recovery`, `abl`, etc.) directly from remote OTA URLs (using HTTP Range without downloading the full 7 GB ZIP) or local `.zip` files into `/sdcard/OnePlus Guard/Extracted/`, complete with `sha256sums.txt`.
- **Upgraded OTA-Pulse Style Settings Sheet:**
  - Grouped cards for Appearance (`Auto` / `Light` / `Dark` + **AMOLED Pure Black** toggle + instant Vietnamese / English switch), OTA & Safety (**Auto ARB Detection** & **Haptic Feedback** toggles), and Storage Paths overview.

### Changed
- **Tab `Thiết bị`:** Split device marketing name & model code onto 2 lines, added tap-to-copy Build ID, uniform-height 2×2 hardware grid, clean Root version display (`KernelSU` / `v3.4.2`), and compact `Hỗ trợ Virtual A/B` card so the entire dashboard fits cleanly above the floating nav bar.
- **Tab `Sau OTA`:** Compacted 3-partition cards (`init_boot.img`, `recovery.img`, `abl.img`) so the primary Flash CTA sits cleanly above the floating nav bar.
- **Tab `Sao lưu`:** Pinned header and bottom action buttons above the floating nav bar with an independently scrollable partition list, full untruncated partition descriptions, taller extra-partitions sheet, and automatic background SHA-256 calculation for visible partitions only.
- **Power Menu:** Expanded height & bottom inset padding so `EDL (9008)` is never obscured by the navigation bar.

## [1.0.0-alpha.1] - 2026-12-03

### Added
- Initial ColorOS 17 Aquamorphic architecture, Root slot detection (`libsu` + `FLAG_MOUNT_MASTER`), pre-flight safety checks (Sparse Image rejection, `blockdev --getsize64`, `dd bs=4096 conv=fsync`, `sync` + `blockdev --flushbufs`, fast `head -c` SHA-256 verification), Active Slot Backup to `/sdcard/OnePlus Guard/Backup/`, Manual Flasher, and unit tests.
