<div align="center">

# 🛡️ OnePlus Guard

**ColorOS 17 Aquamorphic Root Utility — Post-OTA Slot Flasher, Partition Backup, OTA Checker & Payload Extractor**

<p>
  <a href="README.md">
    <img src="https://img.shields.io/badge/%F0%9F%8C%90%20English-Active-0066FF?style=for-the-badge" alt="English (Active)" />
  </a>
  <a href="README.vi.md">
    <img src="https://img.shields.io/badge/%F0%9F%87%BB%F0%9F%87%B3%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-Switch-2E3440?style=for-the-badge" alt="Switch to Tiếng Việt" />
  </a>
</p>

<p>
  <a href="https://github.com/renosang/Oneplus-Guard/releases/tag/v1.3.0">
    <img src="https://img.shields.io/badge/Release-v1.3.0-0066FF?style=flat-square&logo=github" alt="Release v1.3.0" />
  </a>
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-34C759?style=flat-square&logo=android&logoColor=white" alt="Android 12+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Root-KernelSU%20%7C%20Magisk%20%7C%20APatch-FF9500?style=flat-square" alt="Root Support" />
</p>

[Features](#-features) •
[Post-OTA Workflow](#-post-ota-workflow) •
[Safety Architecture](#-safety--verification) •
[Storage Paths](#-storage-layout) •
[Download v1.3.0](https://github.com/renosang/Oneplus-Guard/releases/tag/v1.3.0)

</div>

---

## ✨ Why OnePlus Guard?

**OnePlus Guard** is a lightweight, universal Android root utility built with **Kotlin**, **Jetpack Compose (ColorOS 17 Aquamorphic Material 3)**, and **libsu** for OnePlus devices running **ColorOS 17 / OxygenOS 15–17** (A/B & Virtual A/B).

- **Prevent Fastboot Lockout on ColorOS 17+:** ColorOS 17 OTA updates overwrite `abl.img` on the inactive slot, which can disable Fastboot access after rebooting.
- **Keep Root & TWRP Across Every OTA:** Flash verified `init_boot.img`, `recovery.img`, and `abl.img` directly to the **Inactive Slot** in one tap before rebooting — no re-patching from scratch.
- **All-in-One OTA Companion:** Query official OnePlus/OPPO OTA servers by region, inspect live **Anti-Rollback (ARB)** status before downloading, read official changelogs in-app, and extract single partitions remotely from `payload.bin`.
- **Universal & Clean:** Zero `.img` files bundled inside the APK (~3.4 MB release build).

> [!IMPORTANT]
> Always flash your Post-OTA images **after** the system OTA finishes installing and **before** tapping Reboot.

---

## 📱 Features

OnePlus Guard uses a 5-tab **Floating Pill Navigation Bar** with smooth spring physics and full Light, Dark, and **AMOLED Pure Black** themes.

### 1. Device Dashboard
- **Device Hero Card:** Custom vector OnePlus silhouette with model name, codename, Android version, API level, and tap-to-copy Build ID.
- **Uniform 2×2 Hardware Grid:** Chipset (SoC), RAM & Storage, active Root Manager (`KernelSU` / `KernelSU Next` / `APatch` / `Magisk`), and **Virtual A/B** merge status.
- **Visual Slot Flow:** Live `Active Slot → Inactive (Target) Slot` indicator.
- **Quick Power Menu & Settings:** Reboot System, Fastbootd, Bootloader, and EDL 9008 (double-confirmed), plus instant Theme, AMOLED Black, Language (`EN` / `VI`), Auto ARB Detection, and Haptic toggles.

### 2. OTA Updater & Payload Extractor
- **1-Tap Regional Query:** Pick a region (`IN`, `EU`, `GLO`, `CN`, `NA`) and channel (`Official` or `Beta`) — automatically maps regional hardware variants from the built-in OnePlus device catalog (e.g., OnePlus 12 → `PJD110`, `CPH2573`, `CPH2581`, `CPH2583`).
- **Rich `my_manifest` Inspector:** View Android version, Security Patch, firmware size, NV ID, Project ID, MD5, live **ARB status** (read from `xbl_config.img` over HTTP Range), and an **in-app Official Changelog viewer**.
- **Floating Download Manager:** Bottom-right circular progress FAB with a dedicated sheet to monitor and manage firmware downloads.
- **Remote `payload.bin` Extractor:** Extract individual `.img` partitions directly from an OTA URL via **HTTP Range** (without downloading the entire 7–8 GB ROM) or from a local `.zip`.

### 3. Post-OTA Protection
- **3-Partition Inactive Slot Flasher:** Simultaneously flash `init_boot.img` (Root), `recovery.img` (TWRP), and `abl.img` (Fastboot) to the Inactive Slot.
- **1-Tap Auto-Load:** Automatically fills all 3 slots from your latest verified backup folder, or pick custom images via the system file picker with tap-to-copy SHA-256.

### 4. Partition Backup
- **Pinned Header & Action Bar:** Independently scrollable Active Slot partition list (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `xbl`, etc.) with exact block sizes (`blockdev --getsize64`) and full descriptions.
- **Automatic SHA-256:** Computes SHA-256 hashes in the background for visible partitions automatically.
- **Single or Batch Export:** Saves clean `.img` backups + `sha256sums.txt` into timestamped folders, plus an extra partition discovery sheet.

### 5. Manual Flasher
- Flash any raw `.img` file to common or custom partitions targeting **Inactive Slot**, **Active Slot**, or **No Suffix**.

---

## 🔄 Post-OTA Workflow

```mermaid
flowchart LR
    A["1. Backup Tab<br/>Save init_boot, recovery, abl"] --> B["2. System Update<br/>Install OTA (Do NOT Reboot)"]
    B --> C["3. Post-OTA Tab<br/>Load Backup & Flash Inactive Slot"]
    C --> D["4. Verified (SHA-256)<br/>Reboot Safely"]
```

---

## 🔒 Safety & Verification

Every low-level write (`dd`) passes through strict pre-flight and post-write checks:

| Safeguard | Mechanism |
| :--- | :--- |
| **Sparse Image Rejection** | Blocks Android Sparse Images (`0x3AFF26ED`) before flashing to prevent corruption. |
| **Strict Path & Size Gate** | Sanitizes partition names/suffixes and verifies `0 < FILE_SIZE <= blockdev --getsize64`. |
| **Atomic Flush & Verify** | Writes with `dd bs=4096 conv=fsync`, flushes UFS cache (`sync` + `blockdev --flushbufs`), and verifies via `head -c "$SIZE" \| sha256sum`. |
| **Root Isolation** | Executes through `libsu` with `Shell.FLAG_MOUNT_MASTER`. |
| **Critical Confirmations** | Explicit ARB warning sheet before flashing `abl.img` and double confirmation before **EDL 9008** reboot. |

> [!CAUTION]
> **Use at your own risk.** Flashing low-level partitions — especially `abl.img` (Bootloader) — with incompatible, corrupted, or Anti-Rollback (ARB) mismatched images can cause a hard brick (EDL 9008). Always verify compatibility with your exact device model and OS build first.

---

## 📂 Storage Layout

```text
/sdcard/OnePlus Guard/
├── Backup/
│   └── <OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/
│       ├── init_boot.img
│       ├── recovery.img
│       ├── abl.img
│       └── sha256sums.txt
├── Firmware/
│   └── <firmware_package>.zip
└── Extracted/
    └── <version> - <yyyy-MM-dd_HH-mm-ss>/
        └── <partition>.img
```

---

## 🛠️ Requirements & Build from Source

- **Requirements:** Android 12+ (API 31+), Root access (**KernelSU**, **Magisk**, or **APatch**), A/B or Virtual A/B device.

<details>
<summary><strong>Build instructions (JDK 17 + Android SDK 35)</strong></summary>

```bash
# Run unit tests and build Debug APK
./gradlew testDebugUnitTest assembleDebug

# Build minified Release APK
./gradlew assembleRelease
```

</details>

---

## 🙌 Credits & License

- OTA query protocol, `payload.bin` HTTP Range extractor, ARB `xbl_config` parser, changelog parser, `oneplus.json` device catalog, and floating pill navigation motion were referenced and adapted from [OTA-Pulse](https://github.com/RemuruSama/OTA-Pulse) (Apache-2.0 License).
- Fluid Cloud Lyrics LSPosed API 100–102 engine, multi-source lyrics parsers, and SystemUI capsule hooks were adapted from [Color-lyric](https://github.com/Luckyumimi/Color-lyric) (Apache-2.0 License).
- ColorOS / OxygenOS system, SystemUI, launcher, and app tweaks (LSPosed / YukiHookAPI hooks) were ported from [LuckyTool-Reborn](https://github.com/Zechariah0825/LuckyTool-Reborn) based on [luckyzyx/LuckyTool](https://github.com/luckyzyx/LuckyTool) (GNU GPL-3.0 License).
- Root shell execution powered by [topjohnwu/libsu](https://github.com/topjohnwu/libsu).
- Licensed under [GNU General Public License v3.0](LICENSE).
- Release history: [CHANGELOG.md](CHANGELOG.md).
