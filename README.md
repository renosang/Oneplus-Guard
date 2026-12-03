<div align="center">

# OnePlus Guard

**ColorOS 17 Aquamorphic Root Utility — Post-OTA Slot Flasher, Partition Backup, OTA Checker & Payload Extractor**

[![Version](https://img.shields.io/badge/Release-v1.0.0-0066FF?style=for-the-badge)](https://github.com/renosang/Oneplus-Guard/releases)
[![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-34C759?style=for-the-badge)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge)](https://kotlinlang.org)
[![Root](https://img.shields.io/badge/Root-Magisk%20%7C%20KernelSU%20%7C%20APatch-FF9500?style=for-the-badge)](https://github.com/topjohnwu/libsu)

**Language / Ngôn ngữ:** [English](#english) · [Tiếng Việt](#tiếng-việt)

</div>

---

<a name="english"></a>
## English

### Overview & Motivation
**OnePlus Guard** is a lightweight, universal Android root utility built with **Kotlin**, **Jetpack Compose (ColorOS 17 Aquamorphic style)**, and **libsu** for OnePlus / ColorOS / OxygenOS A/B (Virtual A/B) devices.

1. **Preserve Fastboot on ColorOS 17+:** ColorOS 17 OTA updates overwrite `abl.img` on the inactive slot, which can lock out or disable Fastboot access after rebooting.
2. **Keep Root & TWRP Across Every OTA:** No more re-patching `init_boot.img` and re-flashing TWRP (`recovery.img`) from scratch after every update. Right after an OTA finishes installing — **before rebooting** — flash your verified `init_boot`, `recovery`, and `abl` images straight to the **inactive slot** in one tap.
3. **Complete OTA Companion:** Query official ColorOS / OxygenOS OTA servers across regions (`IN`, `EU`, `GLO`, `CN`, `NA`), verify **Anti-Rollback (ARB)** directly from `xbl_config.img` over HTTP Range, read official changelogs in-app, download full firmwares, and extract individual partitions from remote OTA URLs or local ZIPs.
4. **Universal & Lightweight:** Zero `.img` files are bundled inside the APK — works across multiple OnePlus devices.

---

### Features (5-Tab Floating Pill Layout)

| Tab | Key Capabilities |
| :--- | :--- |
| **1. Device (`Thiết bị`)** | Vector OnePlus hero card (`OnePlus 12` / `CPH2573`), Android & Build ID (tap to copy), 2×2 hardware grid (Chipset, RAM/Storage, Root Manager, Virtual A/B status), visual `Active → Target` slot flow, and OTA-Pulse style Settings (`Auto`/`Light`/`Dark` + AMOLED Pure Black, instant EN/VI switch, Auto ARB Detection, Haptic Feedback). |
| **2. Updates (`Cập nhật`)** | 1-tap Region (`IN` \| `EU` \| `GLO` \| `CN` \| `NA`) & Channel (`Official` \| `Beta`) selector powered by `oneplus.json` regional variant mapping; OTA Details sheet with live **ARB status**, Security Patch, size, NV ID, Project ID, MD5, and **in-app Changelog viewer**; bottom-right **Floating Download FAB** with circular progress ring & Download Manager saving to `/sdcard/OnePlus Guard/Firmware/`; **Payload Partition Extractor** (`payload.bin` via HTTP Range URL or local `.zip`). |
| **3. Post-OTA (`Sau OTA`)** | Dedicated 3-partition flasher (`init_boot.img`, `recovery.img`, `abl.img`) targeting the Inactive Slot, with 1-tap **Load from Latest Backup**, `OpenDocument` file picker, and tap-to-copy SHA-256. |
| **4. Backup (`Sao lưu`)** | Pinned header & bottom CTA with an independently scrollable Active Slot partition list (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `xbl`, etc.), exact sizes (`blockdev --getsize64`), full descriptions, automatic background SHA-256 for visible partitions, 1-tap single or batch backup to `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <timestamp>/` + `sha256sums.txt`, and extra partition discovery. |
| **5. Manual (`Thủ công`)** | Flash any raw `.img` to common or custom partitions targeting `Inactive Slot`, `Active Slot`, or `No Suffix`. |

---

### Safety & Verification Architecture
- **Pre-Flight Safety Gate (before every `dd`):**
  - Rejects **Android Sparse Images** (`0x3AFF26ED`) to prevent partition corruption.
  - Sanitizes partition names & slot suffixes; verifies target block device existence.
  - Verifies `0 < FILE_SIZE <= blockdev --getsize64 "$TARGET"`.
- **Reliable Flashing & Fast SHA-256 Verification:**
  - Runs `libsu` with `Shell.FLAG_MOUNT_MASTER`.
  - Flashes via `dd bs=4096 conv=fsync`, flushes UFS & kernel page cache (`sync` + `blockdev --flushbufs`), and verifies integrity via fast `head -c "$SIZE" | sha256sum`.
- **Explicit Warnings:** Anti-Rollback (ARB) confirmation sheet for `abl` flashing, and double confirmation for **EDL (9008)** reboot in the Power Menu (`Reboot`, `Fastbootd`, `Bootloader`, `EDL 9008`).

---

### Storage Paths
- **Firmware Downloads:** `/sdcard/OnePlus Guard/Firmware/<firmware_name>.zip`
- **Partition Backups:** `/sdcard/OnePlus Guard/Backup/<OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/`
- **Extracted Partitions:** `/sdcard/OnePlus Guard/Extracted/<version> - <yyyy-MM-dd_HH-mm-ss>/`

---

### Requirements & Building
- **Requirements:** Android 12+ (API 31+), Root (**Magisk**, **KernelSU**, or **APatch**), A/B or Virtual A/B device.
- **Build from source (JDK 17 + Android SDK 35):**
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ./gradlew assembleRelease
  ```

---

<a name="tiếng-việt"></a>
## Tiếng Việt

### Tổng quan & Mục đích
**OnePlus Guard** là ứng dụng Root gọn nhẹ, đa thiết bị viết bằng **Kotlin** và **Jetpack Compose (phong cách ColorOS 17 Aquamorphic)** dành cho các máy OnePlus / ColorOS / OxygenOS phân vùng A/B (Virtual A/B).

1. **Chống mất Fastboot trên ColorOS 17+:** Các bản cập nhật OTA ColorOS 17 ghi đè phân vùng `abl.img` ở khe chờ, dễ làm mất hoặc khóa chế độ Fastboot sau khi khởi động lại.
2. **Giữ Root & TWRP xuyên suốt mọi bản OTA:** Không còn phải patch lại `init_boot.img` và cài lại TWRP (`recovery.img`) từ đầu sau mỗi lần cập nhật. Ngay khi OTA cài xong — **trước khi bấm Khởi động lại** — mở OnePlus Guard để nạp 3 phân vùng `init_boot`, `recovery`, `abl` thẳng sang **khe chờ (Inactive Slot)** chỉ với 1 chạm.
3. **Trợ lý OTA toàn diện:** Kiểm tra bản cập nhật OTA chính thức theo từng khu vực (`IN`, `EU`, `GLO`, `CN`, `NA`), tự động kiểm tra **ARB (Anti-Rollback)** trực tiếp từ `xbl_config.img` qua HTTP Range, xem Changelog ngay trong app, tải Firmware trực tiếp và trích xuất phân vùng từ URL OTA hoặc tệp ZIP cục bộ.
4. **Đa thiết bị & Nhẹ:** Không nhúng sẵn tệp `.img` trong APK, áp dụng linh hoạt cho nhiều dòng máy OnePlus.

---

### Tính năng nổi bật (Giao diện 5 Tab viên thuốc nổi)

| Tab | Chức năng chính |
| :--- | :--- |
| **1. Thiết bị** | Hero Card vẽ vector dáng máy OnePlus (`OnePlus 12` / `CPH2573`), phiên bản Android & mã Build (chạm để copy), lưới phần cứng 2×2 (Vi xử lý, RAM/Bộ nhớ, Trình quản lý Root, Hỗ trợ Virtual A/B), luồng `Khe đang chạy → Khe chờ (Đích)`, và menu Cài đặt (`Tự động`/`Sáng`/`Tối` + AMOLED đen sâu, đổi ngôn ngữ Anh/Việt tức thì, Tự động kiểm tra ARB, Phản hồi rung). |
| **2. Cập nhật** | Chọn nhanh Khu vực (`IN` \| `EU` \| `GLO` \| `CN` \| `NA`) & Kênh (`Official` \| `Beta`) tự ánh xạ đúng biến thể phần cứng từ `oneplus.json` (vd OnePlus 12: `CPH2573IN`, `CPH2581EEA`, `CPH2581`, `PJD110`, `CPH2583`); bảng chi tiết OTA hiển thị **Chính thức/Beta**, **Bản vá bảo mật**, **Trạng thái ARB**, kích thước, NV ID, ID dự án, MD5 và **xem Changelog trực tiếp trong app**; nút **Download nổi góc dưới phải** có vòng tròn tiến độ & trình Quản lý tải xuống lưu vào `/sdcard/OnePlus Guard/Firmware/`; **Trích xuất phân vùng** từ URL OTA (HTTP Range không cần tải cả gói 7 GB) hoặc tệp `.zip` trên máy. |
| **3. Sau OTA** | Nạp nhanh 3 phân vùng `init_boot.img`, `recovery.img`, `abl.img` sang khe chờ (Inactive Slot), hỗ trợ **Nạp từ bản sao lưu gần nhất** 1 chạm, chọn tệp thủ công qua `OpenDocument` và chạm để copy SHA-256. |
| **4. Sao lưu** | Ghim cố định tiêu đề & nút thao tác phía trên NavBar, vùng danh sách phân vùng cuộn độc lập hiển thị dung lượng thực (`blockdev --getsize64`), mô tả đầy đủ không cắt chữ, tự động tính SHA-256 cho các phân vùng đang hiển thị, sao lưu từng mục hoặc nhiều mục vào `/sdcard/OnePlus Guard/Backup/<Phiên bản ROM> - <Ngày giờ>/` kèm `sha256sums.txt`, và nút quét thêm phân vùng khác. |
| **5. Thủ công** | Nạp bất kỳ tệp raw `.img` nào vào phân vùng phổ biến hoặc tùy chỉnh theo chế độ `Khe chờ`, `Khe chạy` hoặc `Không hậu tố`. |

---

### Quy trình chuẩn sau khi cập nhật OTA
1. **Trước khi OTA (Tab `Sao lưu`):** Sao lưu bộ `init_boot`, `recovery`, `abl` đang chạy ổn định từ Khe đang chạy.
2. **Cài đặt OTA:** Tải và cài đặt bản cập nhật ColorOS như bình thường. **KHÔNG bấm Khởi động lại khi hoàn tất.**
3. **Sau khi OTA (Tab `Sau OTA`):** Bấm **Nạp từ bản sao lưu gần nhất** (hoặc chọn 3 tệp `.img`), kiểm tra đúng **Khe chờ (Đích)** rồi bấm **Flash 3 phân vùng**. Đợi xác minh SHA-256 đạt **100%**, sau đó bấm **Khởi động lại**.

---

### Cảnh báo an toàn / Disclaimer
> **Sử dụng với trách nhiệm cá nhân (Use at your own risk).** Việc flash các phân vùng cấp thấp — đặc biệt là `abl.img` (Bootloader) — bằng tệp không tương thích, bị lỗi hoặc dính Anti-Rollback (ARB) có thể gây Hard-Brick (EDL 9008). Luôn kiểm tra kỹ độ tương thích với model máy và phiên bản ColorOS trước khi thực hiện.

---

### Credits & License
- OTA query protocol, `payload.bin` HTTP Range extractor, ARB `xbl_config` parser, changelog parser, `oneplus.json` catalog, and floating pill navigation motion were selectively referenced and adapted from [OTA-Pulse](https://github.com/RemuruSama/OTA-Pulse) (Apache-2.0 License).
- Root shell execution powered by [topjohnwu/libsu](https://github.com/topjohnwu/libsu).
- See [CHANGELOG.md](CHANGELOG.md) for full release notes.
