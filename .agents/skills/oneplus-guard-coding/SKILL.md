---
name: oneplus-guard-coding
description: >-
  Strict engineering, root-shell safety, flashing protocol, partition scanning, backup path,
  and local Gradle build rules for the OnePlus Guard Android application (Kotlin + Jetpack Compose + libsu).
  Use this skill whenever writing, editing, reviewing, or building any Kotlin, Gradle,
  root shell, flashing, backup, or ViewModel code in the OnePlus Guard project.
---

# OnePlus Guard — Coding & Root Safety Skill

Follow every rule in this skill strictly to prevent regressions, slow verification, shell injection, or bricking target devices.

## 1. Project Identity & Package Architecture
- **App Name:** `OnePlus Guard` (always capital `P` in UI, `strings.xml`, docs, and `/sdcard/OnePlus Guard/Backup/`).
- **Package ID:** `com.oneplusguard.app`
- **SDK:** `minSdk = 31`, `compileSdk = 35`, `targetSdk = 35`
- **No Bundled Images Rule:** NEVER place `.img` files inside `app/src/main/assets/`.
- **Clean Layer Separation:**
  - `OneplusGuardApp.kt`: Initializes `libsu` `Shell.setDefaultBuilder` with `Shell.FLAG_MOUNT_MASTER`.
  - `data/Models.kt`: Immutable data classes (`DeviceInfo` with `marketName` & `displayDeviceTitle`, `BackupPartitionItem`, `GuardPartition`, `PartitionFileMeta`, `SlotTarget`, `VabStatus`, `FlashJobItem`, `LogLine`, `PowerAction`, `MainTab`).
  - `data/RootUtils.kt`: All `libsu` root commands, device & market-name detection, Active Slot partition scanner, on-demand SHA-256 scanner, pre-flight validators, `dd` + `sync` + `blockdev --flushbufs` + `head -c` SHA-256 verification, versioned SDCard backup, latest-backup discovery, and power actions.
  - `data/GuardProfileManager.kt`: Manages `filesDir/guard_profile/` (`init_boot.img`, `recovery.img`, `abl.img`, `profile_meta.json`), `OpenDocument` import, latest-backup import into `guard_profile/`, and `cacheDir/manual_flash.img` staging/cleanup.
  - `data/AppPreferences.kt`: Persists `ThemeMode` (`SYSTEM`, `LIGHT`, `DARK`) and `AppLanguage` (`VI`, `EN`) in `SharedPreferences` (`oneplus_guard_prefs`).
  - `ui/i18n/AppStrings.kt`: Complete Vietnamese (`ViStrings`) and English (`EnStrings`) string tables provided via `LocalAppStrings` (`CompositionLocalProvider`) for instant, flicker-free language switching.
  - `viewmodel/MainViewModel.kt`: `StateFlow`-driven UI state across all 3 tabs (`Sau OTA`, `Backup`, `Thủ công`) plus theme & language settings, coroutines on `Dispatchers.IO`, never blocks `Main` thread.
  - `ui/`: Pure Compose UI (governed by `coloros17-aquamorphic-design` skill).

---

## 2. Root Initialization, Market Name & Shell Hygiene (`libsu`)
1. Initialize `Shell.setDefaultBuilder` in `OneplusGuardApp.onCreate()` with `Shell.FLAG_MOUNT_MASTER` and 30s timeout.
2. **Input Sanitization (Mandatory):** Validate every partition name against `Regex("^[a-zA-Z0-9_]+$")` and every slot suffix against `setOf("_a", "_b", "")`. Always shell-quote paths via single-quote escaping (`shellQuote`).
3. **Device Marketing Name Detection:** Query `getprop` in priority order:
   - `ro.vendor.oplus.market.name`
   - `ro.vendor.oplus.market.enname`
   - `ro.oplus.market.name`
   - `ro.product.marketname`
   Display as `"$marketName ($model)"` (e.g., `OnePlus 12 (CPH2573)`), falling back to `"$model ($device)"`.
4. **Non-Root Graceful Fallback:** When `!Shell.getShell().isRoot`, never crash; show `"No Root"` and disable root actions cleanly.

---

## 3. Active Slot Partition Scanner & On-Demand SHA-256 (Tab `Backup`)
1. **Smart Core Partition Whitelist:** Scan `/dev/block/by-name/` for the Active Slot (and non-A/B fallback) checking known important partitions (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `vbmeta_system`, `vbmeta_vendor`, `xbl`), returning only partitions that **actually exist** on the device along with:
   - Exact block device path (`/dev/block/by-name/${name}${suffix}`)
   - Real byte size via `blockdev --getsize64`
   - Human-readable Vietnamese definition
2. **Additional Partition Discovery (Optional Sheet):** When the user requests extra partitions, list `/dev/block/by-name/` while **excluding** dangerous/massive partitions (`super`, `userdata`, `metadata`, `cache`) by default.
3. **No Auto-Hash on Startup:** NEVER run `sha256sum` across all partitions during `init` / `refreshDeviceInfo()`. Compute SHA-256 **only** when:
   - User taps **"Quét SHA"** (runs on `Dispatchers.IO`, updates each row progressively), OR
   - A partition finishes backing up.

---

## 4. Backup Protocol & Versioned SDCard Output
- **Single & Multi-Select Backup:** Support both 1-tap backup of a single partition row and batch backup of multiple checked partitions.
- **Exact Output Path Format:**
  ```text
  /sdcard/OnePlus Guard/Backup/<OS_DISPLAY_ID> - <yyyy-MM-dd_HH-mm-ss>/<partition>.img
  ```
  Sanitize illegal path characters (`\/:*?"<>|`) while preserving dots, underscores, and parentheses (e.g., `CPH2573_17.0.0.100(EX01) - 2026-12-03_00-35-10`).
- **Checksums & Logging:**
  - Dump via `dd if="$SRC" of="$DST" bs=4096 && sync`.
  - Compute SHA-256 of each backed-up `.img` and write `sha256sums.txt` inside the backup folder.
  - Log the exact full folder path (`✓ Backup thành công tại:\n/sdcard/OnePlus Guard/Backup/...`) in `FlashLogBottomSheet` and update the sheet title dynamically (`"Đang Backup..."` -> `"Đã Backup xong..."`).
- **Latest Backup Import into Tab `Sau OTA`:**
  - Provide `"Nạp từ bản Backup gần nhất"`: find the newest folder inside `/sdcard/OnePlus Guard/Backup/` containing any of `init_boot.img`, `recovery.img`, `abl.img`, copy them into `filesDir/guard_profile/` (validated against sparse image & non-empty), compute/load SHA-256, and populate the 3 Post-OTA Guard slots.

---

## 5. Mandatory Pre-Flight Safety Gate (Before Any `dd` Flash)
Every flash operation (both Tab `Sau OTA` and Tab `Thủ công`) MUST pass all 4 checks in order before executing `dd`:
1. **Android Sparse Image Rejection (Kotlin):** Read first 4 bytes; if equal to `0x3A, 0xFF, 0x26, 0xED`, **ABORT immediately**.
2. **File Non-Empty Check:** `sourceFile.exists() && sourceFile.length() > 0L`.
3. **Target Block Device Check:** `[ -b "$TARGET" ] || [ -L "$TARGET" ]`.
4. **Partition Size Validation:** `FILE_SIZE <= blockdev --getsize64 "$TARGET"`.

---

## 6. Flashing & Fast SHA-256 Verification Protocol
**FORBIDDEN:** Never use `dd bs=1 count=$SIZE`.
Execute sequentially via `Shell.cmd(...)` on `Dispatchers.IO`:
```bash
dd if="${srcPath}" of="${target}" bs=4096 conv=fsync
sync
blockdev --flushbufs "${target}" 2>/dev/null || true
HASH_SRC=$(sha256sum "${srcPath}" | awk '{print $1}')
HASH_DST=$(head -c "${fileSize}" "${target}" | sha256sum | awk '{print $1}')
```
- Abort immediately on non-zero exit code or fatal error strings (`Permission denied`, `Operation not permitted`, `No space left on device`, `I/O error`, `Read-only file system`).
- Mark partition **SUCCESS** only if `HASH_SRC.isNotBlank() && HASH_SRC.equals(HASH_DST, ignoreCase = true)`.
- Dynamically update `FlashLogState.title` on completion (`"Đã Flash xong ..."` / `"Flash thất bại..."`).
- Always delete `cacheDir/manual_flash.img` in `finally` for Manual Flash.

---

## 7. Local Build & Verification Procedure (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
$env:ANDROID_HOME = "C:\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat testDebugUnitTest assembleDebug
```

### Verification Checklist
1. `.\gradlew.bat testDebugUnitTest` passes with 0 failures (covering sparse image detection, partition name sanitization, slot flip, VAB parsing, and versioned SDCard backup path formatting).
2. `.\gradlew.bat assembleDebug` succeeds and produces `app/build/outputs/apk/debug/app-debug.apk`.
3. 0 `.img` files in `app/src/main/assets/` and 0 occurrences of `dd bs=1` in Kotlin sources.
