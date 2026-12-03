# OnePlus Guard

**OnePlus Guard** is a lightweight, device-agnostic Android root utility built with **Kotlin** and **Jetpack Compose (ColorOS 17 Aquamorphic style)** for OnePlus / ColorOS A/B (Virtual A/B) devices.

## Why OnePlus Guard?
1. **Keep Fastboot on ColorOS 17+:** ColorOS 17 OTA updates overwrite `abl.img` on the inactive slot, which can disable Fastboot access after rebooting.
2. **Keep Root & TWRP Across OTAs:** Stop re-patching `init_boot.img` and re-flashing TWRP (`recovery.img`) from scratch after every OTA update. Right after an OTA finishes installing — **before you reboot** — OnePlus Guard flashes your verified `init_boot`, `recovery`, and `abl` images straight to the **inactive slot**.
3. **All-in-One OTA Companion:** Query official ColorOS / OxygenOS OTA servers across regions (`IN`, `EU`, `GLO`, `CN`, `NA`), check Anti-Rollback (ARB) status live from `xbl_config.img`, read release notes in-app, download firmwares to `/sdcard/OnePlus Guard/Firmware/`, and extract partitions directly from remote OTA URLs or local ZIPs.

---

## Features (5-Tab Floating Pill Aquamorphic Layout)
- **Tab 1 — `Thiết bị` (Device Dashboard):**
  - Custom vector smartphone hero card (`OnePlus 12` / `CPH2573`), Android version, tap-to-copy Build ID, and OTA-Pulse style Settings sheet (`Auto`/`Light`/`Dark` + AMOLED Pure Black, instant Vietnamese/English switch, Auto ARB Detection, Haptic Feedback).
  - Uniform 2×2 hardware & system specs grid: Chipset (`Snapdragon 8 Gen 3`), RAM / Storage (`16 GB / 512 GB`), Root Manager (`Magisk` / `KernelSU` / `APatch`), and Virtual A/B status.
  - Visual Active → Target (Inactive) Slot flow (`Khe B → Khe A`).
- **Tab 2 — `Cập nhật` (OTA Checker, In-App Downloader & Partition Extractor):**
  - 1-tap Region (`IN` | `EU` | `GLO` | `CN` | `NA`) + Channel (`Official` | `Beta`) selector powered by `oneplus.json` regional variant mapping.
  - Detailed OTA Bottom Sheet with Official/Beta badge, Security Patch, live **ARB status** (HTTP Range `xbl_config.img` ELF64 check), size, NV ID, Project ID, build date, MD5, and **in-app Changelog viewer**.
  - Floating bottom-right Download FAB with live circular progress ring + **Download Manager** saving directly to `/sdcard/OnePlus Guard/Firmware/<name>.zip`.
  - **Payload Partition Extractor:** Extract `init_boot`, `recovery`, `abl`, or any partition directly from a remote OTA URL (HTTP Range — no need to download the full 7 GB ZIP) or local `.zip` file into `/sdcard/OnePlus Guard/Extracted/`.
- **Tab 3 — `Sau OTA` (Post-OTA 3-Partition Flasher):**
  - Dedicated to `init_boot.img`, `recovery.img`, and `abl.img` targeting the Inactive Slot.
  - Pick `.img` files via `OpenDocument` or tap **"Nạp từ bản sao lưu gần nhất"** to auto-load from your latest backup.
- **Tab 4 — `Sao lưu` (Active Slot Partition Scanner & Backup):**
  - Pinned header & bottom CTA with an independently scrollable partition list showing exact sizes (`blockdev --getsize64`), full descriptions, and automatic background SHA-256 calculation for visible partitions.
  - 1-tap individual backup or multi-select batch backup to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/` with `sha256sums.txt`.
- **Tab 5 — `Thủ công` (Manual Partition Flasher):**
  - Flash any raw `.img` to common or custom partitions targeting `Inactive`, `Active`, or `No Suffix`.
- **Built-in Safety Checks:**
  - Rejects Android Sparse Images (`0x3AFF26ED`) before `dd`.
  - Verifies block device existence and ensures image size ≤ partition size (`blockdev --getsize64`).
  - Flushes block buffers (`sync` + `blockdev --flushbufs`) and performs fast **SHA-256 verification** (`head -c | sha256sum`) against the target block device after flashing.
  - Explicit Anti-Rollback (ARB) confirmation sheet for `abl` flashing and double confirmation for `EDL (9008)` reboot.

---

## Credits
OTA protocol, `payload.bin` HTTP Range extractor, ARB `xbl_config` parser, changelog parser, `oneplus.json` device catalog, and floating pill navigation motion selectively referenced and adapted from [OTA-Pulse](https://github.com/RemuruSama/OTA-Pulse) (Apache-2.0 License).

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
