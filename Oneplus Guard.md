# Project Specification: OnePlus Guard (ColorOS 17 Style Root Slot Flasher)

## 1. Overview & Motivation
**OnePlus Guard** is a native, device-agnostic Android application built with **Kotlin** and **Jetpack Compose** designed for rooted OnePlus / ColorOS (A/B & Virtual A/B) devices.

### Why OnePlus Guard?
1. **Preserve Fastboot on ColorOS 17+:** ColorOS 17 OTA updates overwrite `abl.img` on the inactive slot, which can disable or restrict Fastboot access after rebooting.
2. **Preserve Root & Custom Recovery Across OTAs:** Instead of re-patching `init_boot.img` and re-flashing TWRP (`recovery.img`) after every OTA update, OnePlus Guard lets you flash your verified `init_boot.img`, `recovery.img`, and `abl.img` directly to the **inactive slot** right after an OTA finishes installing — **before rebooting**.
3. **Universal Multi-Device Design:** No `.img` files are bundled inside the APK. The app stays lightweight and works across multiple OnePlus / Qualcomm A/B devices by scanning real partitions on the device, backing up to `/sdcard/OnePlus Guard/Backup/`, and flashing user-selected or backed-up images.

---

## 2. Tech Stack & Build Environment
- **App Name:** `OnePlus Guard` (capital `P`)
- **Package ID:** `com.oneplusguard.app`
- **Language:** Kotlin (Coroutines + StateFlow)
- **UI Framework:** Jetpack Compose (Material 3, customized for ColorOS 17 Aquamorphic Design)
- **Root Execution:** `com.github.topjohnwu.libsu:core` (initialized with `Shell.FLAG_MOUNT_MASTER`)
- **File Picker:** `ActivityResultContracts.OpenDocument` (streams copied to app-private storage)
- **Min SDK:** 31 (Android 12) | **Compile & Target SDK:** 35 (Android 15)
- **Local Build Toolchain:** JDK 17 (Eclipse Adoptium) + Android SDK 35 + Gradle Wrapper

---

## 3. UI/UX Design System (ColorOS 17 Aquamorphic)
- **Background:** `#F6F7F9` (Light Mode) / `#000000` (Dark Mode)
- **Card Surface:** `#FFFFFF` (Light Mode) / `#1C1C1E` (Dark Mode) with `24.dp` corner radius and subtle `1.dp` border.
- **Primary Accent:** `#0066FF` (Light) / `#0A84FF` (Dark)
- **Semantic Accents:** Success `#34C759`, Warning `#FF9500`, Danger `#FF3B30`.
- **Buttons & Indicators:** Pill-shaped (`RoundedCornerShape(50)`).
- **Navigation:** 3-Tab ColorOS 17 Aquamorphic Bottom Navigation Bar (`Sau OTA` | `Backup` | `Thủ công`).
- **Dialogs & Sheets:** `ModalBottomSheet` (`topStart/topEnd = 28.dp`) for confirmations, power menu, partition selection, and live terminal logs.

---

## 4. Navigation & Screen Architecture (3 Tabs)

### Shared Top App Bar
- **Left:** App Title (`OnePlus Guard`, `22.sp`, Bold) + Root Status Pill Badge (Green `"Rooted"` / Red `"No Root"`).
- **Right:** Circular Refresh Button + Circular Settings Button (`SettingsBottomSheet`) + Circular Power Button (`40.dp`) opening `PowerMenuBottomSheet`:
  1. **Khởi động lại (Reboot):** `reboot`
  2. **Fastbootd (Userspace):** `reboot fastboot`
  3. **Bootloader (Fastboot):** `reboot bootloader`
  4. **EDL (9008):** `reboot edl` *(Red warning + inline double confirmation)*

### Settings Menu (`SettingsBottomSheet`)
Accessible from the Top App Bar Settings icon, persisted via `SharedPreferences`:
- **Theme Mode (Giao diện):** 3-option Aquamorphic pill segmented control: `Tự động / Auto` (Default, follows system) | `Sáng / Light` | `Tối / Dark`. Updates UI & edge-to-edge system bar icon contrast immediately.
- **App Language (Ngôn ngữ):** 2-option Aquamorphic pill segmented control: `Tiếng Việt` (Default) | `English`. Switches all UI strings instantaneously without restarting the app.
- **App Info Footer:** Displays app version (`BuildConfig.VERSION_NAME`) and backup directory path.

---

### Tab 1: `Sau OTA` (Device Dashboard + Post-OTA 3-Partition Flasher)

#### A. Device Info Card (Aquamorphic Hero)
- **Gradient Hero Header:** Displays Marketing Name + Model Code (e.g., **`OnePlus 12 (CPH2573)`** via `ro.vendor.oplus.market.name` + `Build.MODEL`), Android version (`Android 17 (API 37)`), and OS Build ID pill (`getprop ro.build.display.id`, e.g., `CPH2573_17.0.0.100(EX01)`).
- **Active → Target (Inactive) Slot Flow:** Side-by-side rounded tiles connected by an arrow (`_b → _a`).
- **Root Provider & VAB / OTA Status Banner:** `su -v` (Magisk / KernelSU / APatch) and `snapshotctl dump` status.

#### B. Section: Flash 3 phân vùng sau OTA (Đích: Inactive Slot)
Dedicated solely to flashing the 3 critical partitions to the **Inactive Slot** after an OTA update:
- **Highlighted Card** with ColorOS Blue border (`highlightBorder`).
- **Header:** `Flash sau OTA (Đích: Slot [X])`
- **Quick Import Action:** `"Nạp từ bản Backup gần nhất"` pill button — automatically loads `init_boot.img`, `recovery.img`, and `abl.img` from the latest backup folder in `/sdcard/OnePlus Guard/Backup/` (or active profile) into the 3 slots in one tap.
- **3 Configurable Partition Rows:**
  1. `init_boot.img` (Root / Magisk / KernelSU / APatch)
  2. `recovery.img` (TWRP / Custom Recovery)
  3. `abl.img` (Bootloader — tagged red `"Bootloader"`)
  - Checkbox (enabled when a valid `.img` is configured), file size, source, **1-line clickable SHA-256** (tap to copy full 64-char hash), `"Chọn"` / `"Đổi"` pill button (`OpenDocument`), and `"×"` clear icon.
- **Primary Pill CTA:** `"Flash [N] phân vùng vào Slot [X]"` -> opens `ConfirmFlashBottomSheet` (with explicit red Anti-Rollback / Hard-Brick warning whenever `abl` is selected).

---

### Tab 2: `Backup` (Active Slot Partition Scanner & Backup)
Completely separated from flashing, dedicated to inspecting and backing up partitions from the current **Active Slot**:

- **Header Summary:** Active Slot badge (`_a` / `_b`), total scanned partitions, and destination path hint (`/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <timestamp>/`).
- **Toolbar Actions:**
  - **"Quét lại"** — rescans `/dev/block/by-name/` for core partitions present on the device.
  - **"Quét SHA"** — on-demand SHA-256 calculation for the currently displayed Active Slot partitions (never runs heavy hashing automatically on app launch to keep startup instant).
  - **"Chọn tất cả / Bỏ chọn"** toggle.
- **Smart Core Partition List:**
  - Automatically detects which core partitions actually exist on the device's Active Slot (or non-A/B):
    - `init_boot` — *Khởi tạo Root (Magisk / KernelSU / APatch)*
    - `recovery` — *Recovery gốc hoặc TWRP*
    - `abl` — *Android Bootloader (Giữ Fastboot)*
    - `boot` — *Kernel / Boot image*
    - `vendor_boot` — *Vendor Ramdisk & Kernel modules*
    - `dtbo` — *Device Tree Blob Overlay*
    - `vbmeta` — *Android Verified Boot (AVB)*
    - `vbmeta_system` — *AVB cho phân vùng System*
    - `vbmeta_vendor` — *AVB cho phân vùng Vendor*
    - `xbl` — *Primary Bootloader (Qualcomm XBL)*
  - Optional **"Quét thêm phân vùng khác"** sheet listing additional `/dev/block/by-name/` entries (safely excluding massive `super` and `userdata` partitions).
- **Per-Partition Row UI:**
  - Multi-select Checkbox.
  - Partition name + slot suffix (e.g., `init_boot_b`) + real size (`blockdev --getsize64`, e.g., `8.00 MB`).
  - Human-readable definition subtitle.
  - Clickable **SHA-256** line (shows `"Chưa quét SHA"` until scanned/backed up; tap to copy full hash once available).
  - Compact **"Backup"** pill button on each row for 1-tap single-partition backup.
- **Sticky / Bottom Action CTA:** `"Backup [N] phân vùng đã chọn"` pill button.
- **Backup Output Format:**
  - Saves every backed-up `.img` to:
    ```text
    /sdcard/OnePlus Guard/Backup/<OS_DISPLAY_ID> - <yyyy-MM-dd_HH-mm-ss>/<partition>.img
    ```
  - Automatically generates `sha256sums.txt` in the same folder.
  - Logs the exact full folder path and each file's SHA-256 in `FlashLogBottomSheet`.

---

### Tab 3: `Thủ công` (Manual Partition Flasher)
- **Partition Selector:** Opens `PartitionPickerBottomSheet` (presets + custom partition name with regex validation).
- **Target Slot Segmented Control:** `Inactive` (Default) | `Active` | `No Suffix`.
- **Image File Picker:** `"Chọn file .img"` (`OpenDocument` -> stages in `cacheDir/manual_flash.img` with sparse-image check).
- **Action Button:** Outlined ColorOS Blue pill button `"Flash phân vùng đã chọn"`.

---

### Shared `FlashLogBottomSheet`
- Non-dismissible while `isRunning == true`.
- Dynamic title reflecting live state:
  - Running: `"Đang Flash ..."` / `"Đang Backup ..."`
  - Success: `"Đã Flash xong ..."` / `"Đã Backup xong ..."`
  - Failed: `"Flash thất bại..."` / `"Backup thất bại"`
- Rounded-cap `LinearProgressIndicator` + step/path subtitle.
- Dark `#121212` Monospace `12.sp` auto-scrolling terminal with top-right Copy button.
- Completion actions: `"Đóng"` (`weight(0.85f)`) + `"Khởi động lại"` (`weight(1.45f)`, `maxLines = 1`, with inline confirmation) when flashing succeeds.

---

## 5. Core Root, Safety & Flashing Logic (`libsu`)
1. `Shell.FLAG_MOUNT_MASTER` initialized in `OneplusGuardApp`.
2. **Pre-Flight Safety Gate (before every `dd`):**
   - Validate partition name (`^[a-zA-Z0-9_]+$`) & slot suffix (`_a`, `_b`, `""`).
   - Reject Android Sparse Images (`3A FF 26 ED`).
   - Verify target block device exists (`[ -b "$TARGET" ] || [ -L "$TARGET" ]`).
   - Verify `0 < FILE_SIZE <= blockdev --getsize64 "$TARGET"`.
3. **Flashing & Fast Verification:**
   - `dd if="$SRC" of="$TARGET" bs=4096 conv=fsync`
   - `sync; blockdev --flushbufs "$TARGET" 2>/dev/null || true`
   - `head -c "$FILE_SIZE" "$TARGET" | sha256sum | awk '{print $1}'` (NEVER `dd bs=1`).
4. **Backup & Latest Backup Loader:**
   - Dumps from Active Slot via `dd bs=4096` + `sync`, computes SHA-256, writes to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <timestamp>/` + `sha256sums.txt`.
   - Latest Backup Loader scans `/sdcard/OnePlus Guard/Backup/` (sorted newest-first) for `init_boot.img`, `recovery.img`, and `abl.img`, copies/validates them into `filesDir/guard_profile/`, and populates Tab 1 (`Sau OTA`).
