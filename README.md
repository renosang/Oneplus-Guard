# OnePlus Guard

**OnePlus Guard** is a lightweight, device-agnostic Android root utility built with **Kotlin** and **Jetpack Compose (ColorOS 17 Aquamorphic style)** for OnePlus / ColorOS A/B (Virtual A/B) devices.

## Why OnePlus Guard?
1. **Keep Fastboot on ColorOS 17+:** ColorOS 17 OTA updates overwrite `abl.img` on the inactive slot, which can disable Fastboot access after rebooting.
2. **Keep Root & TWRP Across OTAs:** Stop re-patching `init_boot.img` and re-flashing TWRP (`recovery.img`) from scratch after every OTA update. Right after an OTA finishes installing — **before you reboot** — OnePlus Guard flashes your verified `init_boot`, `recovery`, and `abl` images straight to the **inactive slot**.
3. **Universal Multi-Device Support:** No `.img` files are bundled inside the APK. Scan and back up your device's real partitions to `/sdcard/OnePlus Guard/Backup/`, or import your own images via Android's Document Picker.

---

## Features (4-Tab Aquamorphic Layout)
- **Tab 1 — `Thiết bị` (Device Dashboard):**
  - Vector smartphone hero card showing marketing name & model (`OnePlus 12` / `CPH2573`), Android version, tap-to-copy Build ID, and Settings sheet (Auto/Light/Dark theme + instant Vietnamese/English switch).
  - 2×2 hardware & system specs grid: Chipset (e.g., `Snapdragon 8 Gen 3`), RAM / Storage (`16 GB / 512 GB`), Root Manager (`Magisk` / `KernelSU` / `APatch`), and Virtual A/B (`snapshotctl`) status.
  - Visual Active → Target (Inactive) Slot flow (`Khe B → Khe A`).
- **Tab 2 — `Sau OTA` (Post-OTA 3-Partition Flasher):**
  - Dedicated to `init_boot.img`, `recovery.img`, and `abl.img` targeting the Inactive Slot.
  - Pick `.img` files via `OpenDocument` or tap **"Nạp từ bản sao lưu gần nhất"** to auto-load from your latest backup.
- **Tab 3 — `Sao lưu` (Active Slot Partition Scanner & Backup):**
  - Automatically scans real core partitions on your device (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `vbmeta_system`, `vbmeta_vendor`, `xbl`) with exact sizes (`blockdev --getsize64`) and human-readable descriptions.
  - On-demand **"Tính mã SHA"** + tap-to-copy middle-ellipsis SHA-256 hashes.
  - 1-tap individual backup or multi-select batch backup to:
    ```text
    /sdcard/OnePlus Guard/Backup/<OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/
    ```
    complete with `sha256sums.txt`.
- **Tab 4 — `Thủ công` (Manual Partition Flasher):**
  - Flash any raw `.img` to common or custom partitions targeting `Inactive`, `Active`, or `No Suffix`.
- **Built-in Safety Checks:**
  - Rejects Android Sparse Images (`0x3AFF26ED`) before `dd`.
  - Verifies block device existence and ensures image size ≤ partition size (`blockdev --getsize64`).
  - Flushes block buffers (`sync` + `blockdev --flushbufs`) and performs fast **SHA-256 verification** (`head -c | sha256sum`) against the target block device after flashing.
  - Explicit Anti-Rollback (ARB) confirmation sheet for `abl` flashing and double confirmation for `EDL (9008)` reboot.
- **Power Menu & Live Terminal Log:** Root reboot actions (`Reboot`, `Fastbootd`, `Bootloader`, `EDL 9008`) and a non-dismissible live terminal Bottom Sheet with progress indicator, Copy Log, and Reboot shortcut.

---

## Typical Post-OTA Workflow
1. **Before OTA (Tab `Sao lưu`):** Scan your Active Slot partitions and back up `init_boot`, `recovery`, and `abl` to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <timestamp>/`.
2. **Install OTA Update:** Download and install the ColorOS OTA as usual. **Do NOT tap Reboot when it finishes.**
3. **After OTA (Tab `Sau OTA`):** Tap **Nạp từ bản sao lưu gần nhất** (or pick your 3 `.img` files), verify the Target **Inactive Slot**, and tap **Flash 3 phân vùng**. Wait for 100% SHA-256 verification, then tap **Khởi động lại**.

---

## Requirements
- Android 12+ (API 31+)
- Root access via **Magisk**, **KernelSU**, or **APatch**
- A/B or Virtual A/B partitioned device

---

## Disclaimer & Safety Warning
> **Use at your own risk.** Flashing low-level partitions — especially `abl.img` (Android Bootloader) — with an incompatible, mismatched, or Anti-Rollback (ARB) image can hard-brick your device into EDL (9008) mode. Always verify compatibility with your exact device model and firmware version.

---

## Building from Source
Requirements: **JDK 17** and **Android SDK (API 35)**.

```bash
./gradlew testDebugUnitTest assembleDebug
# or for release build:
./gradlew assembleRelease
```

---

## Changelog
See [CHANGELOG.md](CHANGELOG.md) for release history.
