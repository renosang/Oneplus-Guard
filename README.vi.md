<div align="center">

# 🛡️ OnePlus Guard

**Công cụ Root phong cách ColorOS 17 Aquamorphic — Bảo vệ khe Sau OTA, Sao lưu phân vùng, Kiểm tra OTA & Trích xuất Payload**

<p>
  <a href="README.md">
    <img src="https://img.shields.io/badge/%F0%9F%8C%90%20English-Chuy%E1%BB%83n%20ng%C3%B4n%20ng%E1%BB%AF-2E3440?style=for-the-badge" alt="Switch to English" />
  </a>
  <a href="README.vi.md">
    <img src="https://img.shields.io/badge/%F0%9F%87%BB%F0%9F%87%B3%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-%C4%90ang%20xem-0066FF?style=for-the-badge" alt="Tiếng Việt (Đang xem)" />
  </a>
</p>

<p>
  <a href="https://github.com/renosang/Oneplus-Guard/releases/tag/v1.3.0">
    <img src="https://img.shields.io/badge/Phi%C3%AAn%20b%E1%BA%A3n-v1.3.0-0066FF?style=flat-square&logo=github" alt="Phiên bản v1.3.0" />
  </a>
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-34C759?style=flat-square&logo=android&logoColor=white" alt="Android 12+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Root-KernelSU%20%7C%20Magisk%20%7C%20APatch-FF9500?style=flat-square" alt="Hỗ trợ Root" />
</p>

[Tính năng](#-tính-năng-nổi-bật) •
[Quy trình Sau OTA](#-quy-trình-chuẩn-sau-khi-cập-nhật-ota) •
[Kiến trúc an toàn](#-kiến-trúc-an-toàn--kiểm-chứng) •
[Thư mục lưu trữ](#-cấu-trúc-thư-mục-lưu-trữ) •
[Tải v1.3.0](https://github.com/renosang/Oneplus-Guard/releases/tag/v1.3.0)

</div>

---

## ✨ Tại sao nên dùng OnePlus Guard?

**OnePlus Guard** là ứng dụng Root gọn nhẹ, đa thiết bị viết bằng **Kotlin**, **Jetpack Compose (giao diện ColorOS 17 Aquamorphic Material 3)** và **libsu** dành cho các dòng máy OnePlus chạy **ColorOS 17 / OxygenOS 15–17** (phân vùng A/B & Virtual A/B).

- **Chống mất Fastboot trên ColorOS 17+:** Các bản cập nhật OTA ColorOS 17 ghi đè phân vùng `abl.img` ở khe chờ, dễ làm mất hoặc khóa chế độ Fastboot sau khi khởi động lại.
- **Giữ Root & TWRP xuyên suốt mọi bản OTA:** Nạp thẳng bộ 3 phân vùng `init_boot.img`, `recovery.img` và `abl.img` vào **Khe chờ (Inactive Slot)** chỉ với 1 chạm trước khi khởi động lại — không cần patch lại từ đầu.
- **Trợ lý OTA toàn diện:** Kiểm tra bản cập nhật chính thức từ máy chủ OnePlus/OPPO theo từng vùng, kiểm tra trực tiếp **Anti-Rollback (ARB)** trước khi tải, xem Changelog ngay trong app và trích xuất từng phân vùng từ `payload.bin` qua mạng.
- **Gọn nhẹ & Đa thiết bị:** Không nhúng sẵn tệp `.img` trong APK (bản phát hành chỉ ~3.4 MB).

> [!IMPORTANT]
> Luôn thực hiện bước nạp phân vùng ở tab **Sau OTA** ngay sau khi cập nhật hệ thống cài xong và **trước khi bấm Khởi động lại**.

---

## 📱 Tính năng nổi bật

OnePlus Guard sở hữu thanh điều hướng **5 Tab dạng viên thuốc nổi (Floating Pill)** mượt mà, hỗ trợ đầy đủ chế độ Sáng, Tối và **AMOLED Đen tuyệt đối**.

### 1. Thiết bị
- **Thẻ tổng quan thiết bị:** Hình dáng máy OnePlus vẽ vector trực quan kèm tên máy, mã model, phiên bản Android, API và chạm để sao chép mã Build.
- **Lưới phần cứng 2×2 đồng đều:** Vi xử lý (SoC), RAM / Bộ nhớ, Trình quản lý Root (`KernelSU` / `KernelSU Next` / `APatch` / `Magisk`) và trạng thái **Hỗ trợ Virtual A/B**.
- **Sơ đồ khe trực quan:** Hiển thị rõ luồng `Khe đang chạy → Khe chờ (Đích)`.
- **Menu Nguồn & Cài đặt nhanh:** Khởi động lại, Fastbootd, Bootloader, EDL 9008 (xác nhận 2 lớp), cùng tùy chọn Giao diện, AMOLED đen sâu, đổi ngôn ngữ **Tiếng Việt / English** tức thì, Tự động kiểm tra ARB và Phản hồi rung.

### 2. Cập nhật & Trích xuất Payload
- **Kiểm tra OTA 1 chạm theo khu vực:** Chỉ cần chọn Vùng (`IN`, `EU`, `GLO`, `CN`, `NA`) và Kênh (`Chính thức` hoặc `Beta`) — ứng dụng tự động ánh xạ đúng mã phần cứng từng khu vực từ danh mục thiết bị tích hợp (ví dụ OnePlus 12 → `PJD110`, `CPH2573`, `CPH2581`, `CPH2583`).
- **Bảng chi tiết `my_manifest`:** Hiển thị phiên bản Android, Bản vá bảo mật, kích thước gói, Định danh NV, ID dự án, MD5, **Trạng thái ARB trực tiếp** (đọc từ `xbl_config.img` qua HTTP Range) và **xem Nhật ký thay đổi (Changelog) ngay trong app**.
- **Nút Tải xuống nổi góc dưới phải:** Hiển thị tiến độ vòng tròn trực quan kèm bảng Quản lý tải xuống riêng cho các tệp Firmware.
- **Trích xuất phân vùng từ `payload.bin`:** Trích xuất từng tệp `.img` trực tiếp từ URL OTA qua **HTTP Range** (không cần tải cả bản ROM 7–8 GB) hoặc từ tệp `.zip` trên máy.

### 3. Sau OTA
- **Nạp nhanh 3 phân vùng vào Khe chờ:** Flash đồng thời `init_boot.img` (Root), `recovery.img` (TWRP) và `abl.img` (Fastboot) sang Khe chờ (Inactive Slot).
- **Tự động nạp từ bản sao lưu:** Điền nhanh cả 3 phân vùng từ thư mục sao lưu gần nhất chỉ với 1 chạm, hoặc chọn tệp thủ công qua trình chọn tệp hệ thống kèm mã SHA-256.

### 4. Sao lưu
- **Bố cục ghim gọn gàng:** Tiêu đề và nút thao tác luôn cố định phía trên thanh điều hướng; danh sách phân vùng Khe đang chạy (`init_boot`, `recovery`, `abl`, `boot`, `vendor_boot`, `dtbo`, `vbmeta`, `xbl`...) cuộn độc lập với dung lượng chính xác (`blockdev --getsize64`) và mô tả đầy đủ.
- **Tự động tính SHA-256:** Tự động quét mã kiểm tra SHA-256 ngầm cho các phân vùng đang hiển thị.
- **Sao lưu đơn lẻ hoặc hàng loạt:** Lưu tệp `.img` kèm `sha256sums.txt` vào thư mục theo phiên bản ROM & thời gian, hỗ trợ mở rộng thêm các phân vùng khác.

### 5. Thủ công
- Nạp bất kỳ tệp raw `.img` nào vào phân vùng phổ biến hoặc phân vùng tùy chỉnh theo chế độ **Khe chờ (Inactive)**, **Khe đang chạy (Active)** hoặc **Không hậu tố (No Suffix)**.

---

## 🔄 Quy trình chuẩn sau khi cập nhật OTA

```mermaid
flowchart LR
    A["1. Tab Sao lưu<br/>Lưu init_boot, recovery, abl"] --> B["2. Cài đặt OTA<br/>Chạy cập nhật (KHÔNG khởi động lại)"]
    B --> C["3. Tab Sau OTA<br/>Nạp bản sao lưu & Flash Khe chờ"]
    C --> D["4. Xác minh SHA-256<br/>Khởi động lại an toàn"]
```

---

## 🔒 Kiến trúc an toàn & Kiểm chứng

Mọi thao tác ghi phân vùng cấp thấp (`dd`) đều trải qua các lớp bảo vệ nghiêm ngặt:

| Lớp bảo vệ | Cơ chế thực thi |
| :--- | :--- |
| **Chặn ảnh Sparse** | Từ chối Android Sparse Image (`0x3AFF26ED`) trước khi ghi để tránh hỏng phân vùng. |
| **Kiểm tra đường dẫn & kích thước** | Chuẩn hóa tên phân vùng/hậu tố khe và đối chiếu `0 < FILE_SIZE <= blockdev --getsize64`. |
| **Ghi đồng bộ & đối chiếu SHA-256** | Ghi bằng `dd bs=4096 conv=fsync`, xả bộ đệm UFS (`sync` + `blockdev --flushbufs`) và kiểm tra lại bằng `head -c "$SIZE" \| sha256sum`. |
| **Cô lập tiến trình Root** | Thực thi qua `libsu` với cờ `Shell.FLAG_MOUNT_MASTER`. |
| **Cảnh báo tác vụ nguy hiểm** | Bảng xác nhận ARB riêng khi nạp `abl.img` và xác nhận 2 lớp trước khi vào chế độ **EDL 9008**. |

> [!CAUTION]
> **Sử dụng với trách nhiệm cá nhân.** Việc flash các phân vùng cấp thấp — đặc biệt là `abl.img` (Bootloader) — bằng tệp không tương thích, bị lỗi hoặc dính Anti-Rollback (ARB) có thể gây Hard-Brick (EDL 9008). Luôn kiểm tra kỹ độ tương thích với đúng mã máy và phiên bản ColorOS trước khi thực hiện.

---

## 📂 Cấu trúc thư mục lưu trữ

```text
/sdcard/OnePlus Guard/
├── Backup/
│   └── <OS_VERSION> - <yyyy-MM-dd_HH-mm-ss>/
│       ├── init_boot.img
│       ├── recovery.img
│       ├── abl.img
│       └── sha256sums.txt
├── Firmware/
│   └── <gói_firmware>.zip
└── Extracted/
    └── <phiên_bản> - <yyyy-MM-dd_HH-mm-ss>/
        └── <phân_vùng>.img
```

---

## 🛠️ Yêu cầu & Biên dịch từ mã nguồn

- **Yêu cầu:** Android 12 trở lên (API 31+), đã có quyền Root (**KernelSU**, **Magisk** hoặc **APatch**), thiết bị hỗ trợ A/B hoặc Virtual A/B.

<details>
<summary><strong>Hướng dẫn tự biên dịch (JDK 17 + Android SDK 35)</strong></summary>

```bash
# Chạy kiểm thử đơn vị và build bản Debug APK
./gradlew testDebugUnitTest assembleDebug

# Build bản phát hành Release APK (tối ưu R8)
./gradlew assembleRelease
```

</details>

---

## 🙌 Ghi nhận & Giấy phép

- Giao thức truy vấn OTA, bộ trích xuất `payload.bin` qua HTTP Range, bộ phân tích ARB `xbl_config`, trình đọc changelog, danh mục thiết bị `oneplus.json` và chuyển động thanh điều hướng viên thuốc nổi được tham khảo và tùy biến từ [OTA-Pulse](https://github.com/RemuruSama/OTA-Pulse) (Giấy phép Apache-2.0).
- Động cơ Lời bài hát Fluid Cloud (LSPosed API 100–102), bộ phân tích lời đa nguồn và hook SystemUI được tham khảo và tích hợp từ [Color-lyric](https://github.com/Luckyumimi/Color-lyric) (Giấy phép Apache-2.0).
- Các tùy biến hệ thống ColorOS / OxygenOS (System, SystemUI, Launcher và ứng dụng hệ thống qua LSPosed / YukiHookAPI) được port trực tiếp từ [LuckyTool-Reborn](https://github.com/Zechariah0825/LuckyTool-Reborn) phát triển từ [luckyzyx/LuckyTool](https://github.com/luckyzyx/LuckyTool) (Giấy phép GNU GPL-3.0).
- Tầng thực thi lệnh Root sử dụng [topjohnwu/libsu](https://github.com/topjohnwu/libsu).
- Phát hành theo giấy phép [GNU General Public License v3.0](LICENSE).
- Nhật ký thay đổi các phiên bản: [CHANGELOG.md](CHANGELOG.md).

