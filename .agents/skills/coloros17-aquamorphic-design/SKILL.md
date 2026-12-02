---
name: coloros17-aquamorphic-design
description: >-
  ColorOS 17 Aquamorphic Design System specification for Jetpack Compose (Material 3)
  in OnePlus Guard. Use this skill whenever creating or modifying themes, colors,
  typography, 3-tab navigation, cards, buttons, segmented controls, bottom sheets,
  or screen layouts to ensure strict visual consistency across Light and Dark modes.
---

# ColorOS 17 Aquamorphic Design System (Jetpack Compose)

Follow these exact visual tokens, shapes, spacing, and 3-tab component blueprints when building any UI for **OnePlus Guard**.

## 1. Color Palette (Light & Dark Mode)
Provided via `LocalAquamorphicColors` (`AquamorphicTheme.colors`) alongside `MaterialTheme`:

| Token | Light Mode | Dark Mode | Usage |
| :--- | :--- | :--- | :--- |
| `background` | `#F6F7F9` | `#000000` | Main scaffold / screen canvas |
| `cardSurface` | `#FFFFFF` | `#1C1C1E` | Primary card containers, bottom nav & sheets |
| `secondarySurface` | `#EEF0F4` | `#2C2C2E` | Pill controls, icon buttons, row containers |
| `cardBorder` | `#E5E7EB` | `#2C2C2E` | `1.dp` hairline border on cards |
| `primary` | `#0066FF` | `#0A84FF` | ColorOS Blue — primary CTA, active tab & slot |
| `primaryContainer` | `#E6F0FF` | `#0D2545` | Soft blue pill badges & active nav indicator |
| `highlightBorder` | `#0066FF` (35% alpha) | `#0A84FF` (45% alpha) | Border for the Post-OTA Flash card |
| `success` | `#34C759` | `#30D158` | Rooted dot, SHA-256 match, VAB Idle |
| `warning` | `#FF9500` | `#FF9F0A` | VAB Merging / caution badges |
| `danger` | `#FF3B30` | `#FF453A` | No Root dot, `abl` warning, EDL 9008 |
| `textPrimary` | `#111827` | `#F5F5F7` | Titles, primary values |
| `textSecondary` | `#6B7280` | `#9CA3AF` | Subtitles, metadata, labels |
| `terminalBg` | `#121212` | `#0D0D0F` | Terminal log container (always dark) |

---

## 2. Shapes, Radii, Scrolling & Typography
- **Brand Spelling:** Always render **`OnePlus Guard`** (capital `P`).
- **Cards:** `RoundedCornerShape(24.dp)`, `1.dp` hairline border (or `1.5.dp` `highlightBorder`), `20.dp` internal padding, `0.dp` shadow elevation.
- **Scrolling:** Use `Column(Modifier.verticalScroll(rememberScrollState()))` for fixed-section tab screens (prevents ColorOS scrolling-screenshot duplication issues seen with `LazyColumn`).
- **Buttons & Pills:** Full pill `RoundedCornerShape(50)`, `50.dp`–`52.dp` height for primary CTAs. Always set `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis` on side-by-side action buttons so labels never wrap or clip.
- **ModalBottomSheet:** `RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)`, `cardSurface` color, `navigationBarsPadding()` + `imePadding()`.
- **Typography:**
  - App Title (`OnePlus Guard`): `22.sp`, `FontWeight.Bold`, `-0.3.sp` tracking.
  - Card Title: `17.sp`–`18.sp`, `FontWeight.SemiBold`/`Bold`.
  - Row Title / CTA: `15.sp`, `FontWeight.SemiBold`.
  - Metadata / Definition: `12.sp`–`13.sp`, `textSecondary`.
  - Technical Values (SHA-256, Build ID, slot suffix, device paths, terminal): `FontFamily.Monospace`, `11.sp`–`12.sp`.

---

## 3. 3-Tab Navigation & Screen Blueprints

### Shared Top App Bar
- **Left:** `"OnePlus Guard"` (`22.sp` Bold) + Root Status Pill Badge (`8.dp` dot + `"Rooted"` / `"No Root"`).
- **Right:** Circular Refresh Button (`38.dp`) + Circular Settings Button (`38.dp`, opens `SettingsBottomSheet`) + Circular Power Button (`38.dp`, opens `PowerMenuBottomSheet`).

### Shared Bottom Navigation Bar (3 Tabs)
ColorOS 17 Aquamorphic style (`cardSurface`, `1.dp` top `cardBorder`, pill `primaryContainer` indicator, `primary` active tint, `textSecondary` inactive tint):
1. **`Sau OTA`** (`Icons.Rounded.Shield`) — Device Info Hero Card + Post-OTA 3-Partition Flash Card.
2. **`Backup`** (`Icons.Rounded.Backup`) — Active Slot Partition Scanner & Single/Multi Backup.
3. **`Thủ công`** (`Icons.Rounded.Memory`) — Manual Partition Flash Card.

---

### Tab 1 (`Sau OTA`):
1. **`DeviceInfoCard` (Aquamorphic Hero):**
   - Subtle diagonal blue gradient hero box (`primary` 14% → `#00C6FF` 6%) with `44.dp` rounded blue device icon, prominent **`OnePlus 12 (CPH2573)`** (`info.displayDeviceTitle`), Android version subtitle, and monospace OS Build ID pill (`CPH2573_17.0.0.100(EX01)`).
   - **Active Slot → Arrow → Đích (Inactive)** comparison row.
   - Root Provider pill + semantic **VAB / OTA Status** banner.
2. **`PostOtaFlashCard` (Highlighted Blue Border):**
   - Header: `Flash 3 phân vùng sau OTA (Đích: Slot [X])`.
   - Tonal pill button: `"Nạp từ bản Backup gần nhất"` (1-tap auto-loads `init_boot.img`, `recovery.img`, `abl.img` from latest `/sdcard/OnePlus Guard/Backup/` folder).
   - 3 partition rows (`init_boot.img`, `recovery.img`, `abl.img` with red `"Bootloader"` tag):
     - Checkbox, filename, source + size, **1-line clickable SHA-256** (`SHA: xxxxxxxxxxxx...` + tiny copy icon), `"Chọn"`/`"Đổi"` pill, `"×"` clear icon.
   - Primary ColorOS Blue pill CTA: `"Flash [N] phân vùng vào Slot [X]"`.

### Tab 2 (`Backup`):
- **Active Slot Backup Header Card:** Shows Active Slot (`_a`/`_b`), scanned partition count, destination hint (`/sdcard/OnePlus Guard/Backup/...`), and pill toolbar buttons: **`Quét SHA`** + **`Chọn tất cả`**.
- **Partition Scanner Rows:** Each detected partition displays:
  - Checkbox (for batch backup).
  - Partition name + suffix (e.g., `init_boot_b`) + size pill (`8.00 MB`).
  - Human-readable definition (e.g., *Root / Magisk / KernelSU / APatch*).
  - Clickable 1-line SHA-256 (shows `"Chưa quét SHA"` until scanned or backed up; tap to copy full 64-char hash).
  - Compact **"Backup"** pill button for 1-tap individual backup.
- **Footer Actions:** Optional `"Quét thêm phân vùng khác"` link/button + prominent ColorOS Blue pill CTA `"Backup [N] phân vùng đã chọn"`.

### Tab 3 (`Thủ công`):
- **`ManualFlashCard`:** Partition picker trigger (`PartitionPickerBottomSheet`), 3-option Aquamorphic pill segmented control (`Inactive` | `Active` | `No Suffix`), `.img` picker row with filename/size/SHA-256, Outlined ColorOS Blue pill CTA `"Flash phân vùng đã chọn"`.

---

## 4. Bottom Sheets (Mandatory Rules)
1. **`SettingsBottomSheet`:** Aquamorphic `ModalBottomSheet` with two pill segmented controls:
   - **Theme Mode:** `Tự động / Auto` | `Sáng / Light` | `Tối / Dark` (also updates edge-to-edge status/nav bar icon contrast).
   - **Language:** `Tiếng Việt` | `English` (instant UI update via `LocalAppStrings`).
   - App version & backup path info row at the bottom.
2. **`PowerMenuBottomSheet`:** 4 root power rows; `EDL (9008)` styled in `danger` red with inline double confirmation.
3. **`ConfirmFlashBottomSheet`:** Lists target slot, partitions, sizes, and SHA-256. Prominent red warning box mentioning **Anti-Rollback (ARB)** & Hard-Brick whenever `abl` or `xbl` is included.
4. **`FlashLogBottomSheet`:**
   - Non-dismissible while `isRunning == true`.
   - **Dynamic title** matching state (`"Đang Flash ..."` → `"Đã Flash xong ..."`, `"Đang Backup ..."` → `"Đã Backup xong ..."`).
   - Rounded-cap `LinearProgressIndicator` + step/path subtitle.
   - Dark `#121212` Monospace `12.sp` terminal box with top-right Copy button.
   - Completion buttons: `"Đóng"` (`weight(0.85f)`) + `"Khởi động lại"` (`weight(1.45f)`, `maxLines = 1`, `softWrap = false`).
