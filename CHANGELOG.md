# Changelog

All notable changes to **OnePlus Guard** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0-alpha.1] - 2026-12-03

### Added
- **4-Tab ColorOS 17 Aquamorphic UI** (`Thiết bị` | `Sau OTA` | `Sao lưu` | `Thủ công`) with full Light, Dark, and Auto (System) theme support plus instant Vietnamese / English language switching in Settings.
- **Device Dashboard (`Thiết bị`):**
  - Custom vector smartphone hero card with marketing name & model code (`OnePlus 12` / `CPH2573`), Android version, and tap-to-copy OS Build ID.
  - Uniform 2×2 hardware & system specs grid (Chipset, RAM / Storage, Root Manager with clean version formatting, Virtual A/B OTA status).
  - Visual Active → Target (Inactive) Slot flow.
- **Post-OTA 3-Partition Flasher (`Sau OTA`):**
  - Dedicated universal flasher for `init_boot.img`, `recovery.img`, and `abl.img` targeting the Inactive Slot (zero `.img` files bundled in APK).
  - 1-tap **"Nạp từ bản sao lưu gần nhất"** (Load from Latest Backup) and `OpenDocument` file picker with middle-ellipsis SHA-256 copy pills.
- **Active Slot Partition Scanner & Backup (`Sao lưu`):**
  - Automatically scans real core partitions on the Active Slot (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `vbmeta_system`, `vbmeta_vendor`, `xbl`) with exact sizes (`blockdev --getsize64`) and human-readable descriptions.
  - On-demand **"Tính mã SHA"** with live progress indicator and tap-to-copy middle-ellipsis SHA-256 pills.
  - Single-partition 1-tap backup, multi-select batch backup, and extra partition discovery (excluding oversized `super`/`userdata`).
  - Versioned backup output to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/` with `sha256sums.txt`.
- **Manual Flasher (`Thủ công`):** Flash any raw `.img` to common or custom partitions targeting `Inactive`, `Active`, or `No Suffix`.
- **Pre-Flight Safety Gate & Fast Verification:**
  - `libsu` initialized with `Shell.FLAG_MOUNT_MASTER`.
  - Rejects Android Sparse Images (`0x3AFF26ED`), sanitizes partition names, verifies block device existence, and validates image size ≤ partition size before `dd`.
  - Uses `dd bs=4096 conv=fsync`, `sync` + `blockdev --flushbufs`, and fast `head -c | sha256sum` verification.
  - Anti-Rollback (ARB) confirmation sheet for `abl` flashing and double confirmation for `EDL (9008)` reboot.
- **Unit Tests:** Automated unit tests covering partition validation, slot flip, sparse image rejection, VAB status parsing, Root manager parsing, chipset resolution, SHA-256 middle ellipsis, and versioned backup path formatting.
