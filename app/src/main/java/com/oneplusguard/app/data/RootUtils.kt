package com.oneplusguard.app.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.topjohnwu.superuser.Shell
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.ceil

object RootUtils {

    private val PARTITION_REGEX = Regex("^[a-zA-Z0-9_]+$")
    private val VALID_SUFFIXES = setOf("_a", "_b", "")
    private val SPARSE_MAGIC = byteArrayOf(0x3A, 0xFF.toByte(), 0x26, 0xED.toByte())

    private val FATAL_SHELL_ERRORS = listOf(
        "Permission denied",
        "Operation not permitted",
        "No space left on device",
        "I/O error",
        "Read-only file system"
    )

    fun isValidPartitionName(name: String): Boolean =
        name.isNotBlank() && PARTITION_REGEX.matches(name)

    fun isValidSlotSuffix(suffix: String): Boolean = suffix in VALID_SUFFIXES

    fun computeInactiveSlot(activeSlot: String): String = when (activeSlot.trim()) {
        "_a" -> "_b"
        "_b" -> "_a"
        else -> ""
    }

    fun isAndroidSparseImage(firstFourBytes: ByteArray): Boolean {
        if (firstFourBytes.size < 4) return false
        return firstFourBytes[0] == SPARSE_MAGIC[0] &&
            firstFourBytes[1] == SPARSE_MAGIC[1] &&
            firstFourBytes[2] == SPARSE_MAGIC[2] &&
            firstFourBytes[3] == SPARSE_MAGIC[3]
    }

    fun isAndroidSparseImage(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        val header = ByteArray(4)
        FileInputStream(file).use { input ->
            val read = input.read(header)
            if (read < 4) return false
        }
        return isAndroidSparseImage(header)
    }

    fun hasFatalShellError(output: String): Boolean =
        FATAL_SHELL_ERRORS.any { output.contains(it, ignoreCase = true) }

    fun parseRootMethodParts(suVersionOutput: String): Pair<String, String> {
        val raw = suVersionOutput.trim()
        if (raw.isEmpty()) return "Root (su)" to ""
        val verToken = raw.substringBefore(':').trim()
        val versionFormatted = if (verToken.isNotBlank() && verToken != raw) {
            if (verToken.startsWith("v", ignoreCase = true)) verToken else "v$verToken"
        } else {
            ""
        }
        return when {
            raw.contains("MAGISK", ignoreCase = true) -> "Magisk" to versionFormatted
            raw.contains("KernelSU", ignoreCase = true) -> "KernelSU" to versionFormatted
            raw.contains("APatch", ignoreCase = true) -> "APatch" to versionFormatted
            else -> raw to ""
        }
    }

    fun parseRootMethod(suVersionOutput: String): String {
        val (name, ver) = parseRootMethodParts(suVersionOutput)
        return if (ver.isNotBlank()) "$name ($ver)" else name
    }

    fun parseVabStatus(
        snapshotDump: String,
        virtualAbEnabled: String,
        sysUpdateState: String
    ): VabStatus {
        val dump = snapshotDump.lowercase()
        val updateState = sysUpdateState.trim().lowercase()

        if (dump.contains("update state: merging") || dump.contains("state: merging")) {
            return VabStatus(
                state = VabState.MERGING,
                label = "Đang hợp nhất Virtual A/B",
                detail = "Hệ thống đang hợp nhất phân vùng sau OTA, hãy chờ hoàn tất"
            )
        }
        if (dump.contains("update state: unverified") ||
            dump.contains("update state: initiated") ||
            dump.contains("state: unverified") ||
            dump.contains("state: initiated")
        ) {
            return VabStatus(
                state = VabState.OTA_PENDING_REBOOT,
                label = "OTA chờ khởi động lại",
                detail = "Sẵn sàng nạp phân vùng bảo vệ sang khe chờ trước khi khởi động lại"
            )
        }
        if (dump.contains("update state: none") ||
            dump.contains("state: none") ||
            dump.contains("update state: merged") ||
            dump.contains("state: merged")
        ) {
            return VabStatus(
                state = VabState.IDLE,
                label = "Thiết bị hỗ trợ Virtual A/B",
                detail = "Không phát hiện tiến trình merge"
            )
        }
        if (updateState.isNotEmpty() && updateState != "0" && updateState != "idle") {
            return VabStatus(
                state = VabState.OTA_PENDING_REBOOT,
                label = "Trạng thái OTA: $sysUpdateState",
                detail = "Phát hiện cờ cập nhật hệ thống"
            )
        }
        if (virtualAbEnabled.trim().equals("true", ignoreCase = true)) {
            return VabStatus(
                state = VabState.IDLE,
                label = "Thiết bị hỗ trợ Virtual A/B",
                detail = "Không phát hiện tiến trình merge"
            )
        }
        return VabStatus(
            state = VabState.UNKNOWN,
            label = "Không rõ cơ chế OTA",
            detail = "Không đọc được trạng thái snapshotctl trên ROM hiện tại"
        )
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun formatShaMiddleEllipsis(hash: String): String {
        val clean = hash.trim()
        return if (clean.length > 20) "${clean.take(8)}...${clean.takeLast(8)}" else clean
    }

    fun resolveChipsetName(
        socModel: String,
        boardPlatform: String,
        cpuInfoProp: String = ""
    ): String {
        val code = socModel.trim().uppercase()
        val platform = boardPlatform.trim().lowercase()
        val cpuInfo = cpuInfoProp.trim()

        // 1. Exact SoC model code ALWAYS takes precedence over shared board platform codenames
        //    (e.g., SM7675 / SM8635 can share "pineapple" board platform with SM8650).
        val byCode = when {
            code.contains("SM8850") -> "Snapdragon 8 Elite Gen 5"
            code.contains("SM8845") -> "Snapdragon 8 Gen 5"
            code.contains("SM8750") -> "Snapdragon 8 Elite"
            code.contains("SM8735") -> "Snapdragon 8s Gen 4"
            code.contains("SM8650") -> "Snapdragon 8 Gen 3"
            code.contains("SM8635") -> "Snapdragon 8s Gen 3"
            code.contains("SM8550") -> "Snapdragon 8 Gen 2"
            code.contains("SM8475") -> "Snapdragon 8+ Gen 1"
            code.contains("SM8450") -> "Snapdragon 8 Gen 1"
            code.contains("SM8350") -> "Snapdragon 888"
            code.contains("SM8250") -> "Snapdragon 865 / 870"
            code.contains("SM7675") -> "Snapdragon 7+ Gen 3"
            code.contains("SM7550") -> "Snapdragon 7 Gen 3"
            code.contains("SM7475") -> "Snapdragon 7+ Gen 2"
            code.contains("SM7435") -> "Snapdragon 7s Gen 2"
            code.contains("SM7635") -> "Snapdragon 7s Gen 3"
            code.contains("SM6450") -> "Snapdragon 6 Gen 1"
            code.contains("SM6375") -> "Snapdragon 695"
            code.contains("MT6993") -> "Dimensity 9500"
            code.contains("MT6991") -> "Dimensity 9400"
            code.contains("MT6989") -> "Dimensity 9300"
            code.contains("MT6985") -> "Dimensity 9200"
            code.contains("MT6983") -> "Dimensity 9000"
            code.contains("MT6899") -> "Dimensity 8400"
            code.contains("MT6897") -> "Dimensity 8300"
            code.contains("MT6895") -> "Dimensity 8100 / 8200"
            code.contains("MT6877") -> "Dimensity 1080 / 900"
            else -> null
        }
        if (byCode != null) return byCode

        // 2. If ColorOS exposes a human-readable CPU name (e.g. "Snapdragon 8 Elite"), use it.
        if (cpuInfo.isNotBlank() &&
            (cpuInfo.contains("Snapdragon", ignoreCase = true) ||
                cpuInfo.contains("Dimensity", ignoreCase = true) ||
                cpuInfo.contains("MediaTek", ignoreCase = true) ||
                cpuInfo.contains("Qualcomm", ignoreCase = true))
        ) {
            return cpuInfo
                .removePrefix("Qualcomm ")
                .removePrefix("MediaTek ")
                .trim()
        }

        // 3. If socModel itself is non-blank (e.g. a newer/unlisted SMxxxx or MTxxxx code),
        //    show the real code instead of guessing from a shared board platform!
        if (code.isNotBlank() && code != "UNKNOWN") return socModel.trim()

        // 4. Fallback to board platform only when socModel is unavailable.
        return when (platform) {
            "canoe" -> "Snapdragon 8 Elite Gen 5"
            "sun" -> "Snapdragon 8 Elite"
            "pineapple" -> "Snapdragon 8 Gen 3"
            "cliffs" -> "Snapdragon 8s Gen 3"
            "kalama" -> "Snapdragon 8 Gen 2"
            "cape" -> "Snapdragon 8+ Gen 1"
            "taro" -> "Snapdragon 8 Gen 1"
            "lahaina" -> "Snapdragon 888"
            "kona" -> "Snapdragon 865"
            else -> if (platform.isNotBlank()) platform.uppercase() else (Build.HARDWARE ?: "Unknown SoC")
        }
    }

    private fun fetchRamAndStorage(context: Context): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = if (memInfo.totalMem > 0L) {
            val rawGb = memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            val standardTiers = listOf(4, 6, 8, 12, 16, 18, 24, 32)
            standardTiers.firstOrNull { it >= ceil(rawGb).toInt() } ?: ceil(rawGb).toInt()
        } else 0

        val statFs = StatFs(Environment.getDataDirectory().path)
        val rawStorageGb = statFs.totalBytes.toDouble() / (1000.0 * 1000.0 * 1000.0)
        val storageLabel = when {
            rawStorageGb > 600.0 -> "1 TB"
            rawStorageGb > 300.0 -> "512 GB"
            rawStorageGb > 150.0 -> "256 GB"
            rawStorageGb > 70.0 -> "128 GB"
            rawStorageGb > 35.0 -> "64 GB"
            else -> "${ceil(rawStorageGb).toInt()} GB"
        }

        return if (totalRamGb > 0) "$totalRamGb GB / $storageLabel" else storageLabel
    }

    fun fetchDeviceInfo(context: Context): DeviceInfo {
        val model = Build.MODEL ?: "Unknown"
        val device = Build.DEVICE ?: "unknown"
        val androidVer = "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}"
        val socFromBuild = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else ""
        val ramStorage = fetchRamAndStorage(context)

        // Trigger shell creation to accurately evaluate root grant
        val shell = Shell.getShell()
        val isRooted = shell.isRoot

        if (!isRooted) {
            return DeviceInfo(
                isRooted = false,
                marketName = "",
                model = model,
                device = device,
                androidVersion = androidVer,
                osDisplayId = Build.DISPLAY ?: "Unknown",
                chipset = resolveChipsetName(socFromBuild, ""),
                ramStorage = ramStorage,
                activeSlot = "",
                inactiveSlot = "",
                rootMethod = "Chưa có quyền Root",
                vabStatus = VabStatus(
                    state = VabState.UNKNOWN,
                    label = "Chưa có Root",
                    detail = "Cấp quyền Root (Magisk / KernelSU / APatch) để đọc thông tin khe và VAB."
                )
            )
        }

        val marketName = listOf(
            "ro.vendor.oplus.market.name",
            "ro.vendor.oplus.market.enname",
            "ro.oplus.market.name",
            "ro.product.marketname"
        ).firstNotNullOfOrNull { prop ->
            runSingleLine("getprop $prop").takeIf { it.isNotBlank() }
        }.orEmpty()

        val socProp = listOf(
            "ro.soc.model",
            "ro.hardware.chipname",
            "ro.boot.hardware.soc"
        ).firstNotNullOfOrNull { prop ->
            runSingleLine("getprop $prop").takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        } ?: socFromBuild
        val cpuInfoProp = listOf(
            "ro.vendor.oplus.cpu.info",
            "ro.oplus.cpu.info"
        ).firstNotNullOfOrNull { prop ->
            runSingleLine("getprop $prop").takeIf { it.isNotBlank() }
        }.orEmpty()
        val boardPlatform = runSingleLine("getprop ro.board.platform")
        val displayId = runSingleLine("getprop ro.build.display.id").ifBlank { Build.DISPLAY ?: "Unknown" }
        val activeSlot = runSingleLine("getprop ro.boot.slot_suffix")
        val inactiveSlot = computeInactiveSlot(activeSlot)
        val suVersion = runSingleLine("su -v")
        val snapshotDump = runMultiLine("snapshotctl dump 2>/dev/null")
        val vabEnabled = runSingleLine("getprop ro.virtual_ab.enabled")
        val sysUpdateState = runSingleLine("getprop sys.update.state")

        val (rootName, rootVer) = parseRootMethodParts(suVersion)
        return DeviceInfo(
            isRooted = true,
            marketName = marketName,
            model = model,
            device = device,
            androidVersion = androidVer,
            osDisplayId = displayId,
            chipset = resolveChipsetName(socProp, boardPlatform, cpuInfoProp),
            ramStorage = ramStorage,
            activeSlot = activeSlot,
            inactiveSlot = inactiveSlot,
            rootMethod = rootName,
            rootVersion = rootVer,
            vabStatus = parseVabStatus(snapshotDump, vabEnabled, sysUpdateState)
        )
    }

    fun flashPartition(
        item: FlashJobItem,
        onStepProgress: (Float, String) -> Unit,
        onLog: (String, LogLevel) -> Unit
    ): Boolean {
        val targetLabel = "${item.partition}${item.slotSuffix}"
        onStepProgress(0.05f, "Kiểm tra an toàn: $targetLabel")
        onLog("━━━ Bắt đầu flash: $targetLabel ━━━", LogLevel.INFO)

        if (!Shell.getShell().isRoot) {
            onLog("LỖI: Không có quyền Root!", LogLevel.ERROR)
            return false
        }
        if (!isValidPartitionName(item.partition)) {
            onLog("LỖI: Tên phân vùng không hợp lệ: '${item.partition}'", LogLevel.ERROR)
            return false
        }
        if (!isValidSlotSuffix(item.slotSuffix)) {
            onLog("LỖI: Hậu tố slot không hợp lệ: '${item.slotSuffix}'", LogLevel.ERROR)
            return false
        }

        val srcFile = File(item.sourceFilePath)
        if (!srcFile.exists() || srcFile.length() <= 0L) {
            onLog("LỖI: File nguồn không tồn tại hoặc rỗng (${item.sourceFilePath})", LogLevel.ERROR)
            return false
        }
        if (isAndroidSparseImage(srcFile)) {
            onLog(
                "LỖI AN TOÀN: Phát hiện Android Sparse Image (0x3AFF26ED). " +
                    "Lệnh dd chỉ hỗ trợ raw .img để tránh hỏng phân vùng!",
                LogLevel.ERROR
            )
            return false
        }

        val fileSize = srcFile.length()
        val targetDevice = "/dev/block/by-name/${item.partition}${item.slotSuffix}"
        val quotedSrc = shellQuote(srcFile.absolutePath)
        val quotedTarget = shellQuote(targetDevice)

        // Check block device existence
        val existResult = Shell.cmd("[ -b $quotedTarget ] || [ -L $quotedTarget ]").exec()
        if (!existResult.isSuccess) {
            onLog("LỖI: Không tìm thấy phân vùng đích $targetDevice", LogLevel.ERROR)
            return false
        }
        onLog("✓ Đã xác nhận block device: $targetDevice", LogLevel.INFO)

        // Check target partition size
        val partSizeStr = runSingleLine("blockdev --getsize64 $quotedTarget")
        val partSize = partSizeStr.toLongOrNull()
        if (partSize == null || partSize <= 0L) {
            onLog("LỖI: Không đọc được kích thước phân vùng $targetDevice (output: '$partSizeStr')", LogLevel.ERROR)
            return false
        }
        if (fileSize > partSize) {
            onLog(
                "LỖI AN TOÀN: Kích thước file ($fileSize bytes) lớn hơn phân vùng đích ($partSize bytes)!",
                LogLevel.ERROR
            )
            return false
        }
        onLog(
            "✓ Kích thước hợp lệ: ${formatBytes(fileSize)} / ${formatBytes(partSize)}",
            LogLevel.INFO
        )

        // Step 1.5: Ensure target block device is writable (ColorOS 15-17 Virtual A/B often sets inactive slot RO=1)
        val realTarget = runSingleLine("readlink -f $quotedTarget 2>/dev/null").ifBlank { targetDevice }
        val roBefore = runSingleLine("blockdev --getro $quotedTarget 2>/dev/null")
        if (roBefore == "1" || roBefore.isBlank()) {
            onLog("Phân vùng $targetLabel đang ở trạng thái chỉ đọc (RO=${roBefore.ifBlank { "?" }}) — đang mở khóa ghi...", LogLevel.WARNING)
            Shell.cmd("blockdev --setrw $quotedTarget 2>/dev/null || true").exec()
            if (realTarget != targetDevice) {
                val quotedReal = shellQuote(realTarget)
                Shell.cmd("blockdev --setrw $quotedReal 2>/dev/null || true").exec()
            }
            val devNode = realTarget.substringAfterLast('/')
            if (Regex("^[a-zA-Z0-9_]+$").matches(devNode)) {
                Shell.cmd(
                    "if [ -w /sys/class/block/$devNode/force_ro ]; then echo 0 > /sys/class/block/$devNode/force_ro 2>/dev/null || true; fi"
                ).exec()
            }
            val roAfter = runSingleLine("blockdev --getro $quotedTarget 2>/dev/null")
            if (roAfter == "0") {
                onLog("✓ Đã mở khóa quyền ghi block device (RO=0)", LogLevel.INFO)
            } else {
                onLog("⚠ Cảnh báo: blockdev --getro vẫn trả về '${roAfter.ifBlank { "?" }}' — kernel/update_engine có thể đang khóa phân vùng.", LogLevel.WARNING)
            }
        }

        // Step 2: Execute dd with 4096 block size and conv=fsync
        onStepProgress(0.35f, "Đang ghi dd vào $targetLabel...")
        onLog("$ dd if=${srcFile.name} of=$targetDevice bs=4096 conv=fsync", LogLevel.INFO)

        val ddResult = Shell.cmd("dd if=$quotedSrc of=$quotedTarget bs=4096 conv=fsync 2>&1").exec()
        val ddOutput = (ddResult.out + ddResult.err).joinToString("\n").trim()
        if (ddOutput.isNotBlank()) {
            ddOutput.lines().forEach { line ->
                onLog("  $line", if (ddResult.isSuccess) LogLevel.INFO else LogLevel.ERROR)
            }
        }
        if (!ddResult.isSuccess || hasFatalShellError(ddOutput)) {
            onLog("LỖI: Quá trình ghi dd thất bại (exit=${ddResult.code})", LogLevel.ERROR)
            return false
        }

        // Step 3: Flush buffers to UFS storage
        onStepProgress(0.65f, "Đồng bộ & xả bộ đệm (sync + flushbufs)...")
        val syncResult = Shell.cmd("sync; blockdev --flushbufs $quotedTarget 2>/dev/null || true").exec()
        if (!syncResult.isSuccess) {
            onLog("LỖI: Lệnh sync thất bại!", LogLevel.ERROR)
            return false
        }
        onLog("✓ Đã đồng bộ dữ liệu xuống bộ nhớ UFS và xả page cache", LogLevel.INFO)

        // Step 4: Fast SHA-256 verification using head -c
        onStepProgress(0.85f, "Đang xác minh SHA-256 cho $targetLabel...")
        val srcHash = item.sha256?.takeIf { it.length == 64 }
            ?: runSingleLine("sha256sum $quotedSrc | awk '{print \$1}'")
        val dstHash = runSingleLine("head -c $fileSize $quotedTarget | sha256sum | awk '{print \$1}'")

        onLog("  SRC SHA-256: $srcHash", LogLevel.INFO)
        onLog("  DST SHA-256: $dstHash", LogLevel.INFO)

        if (srcHash.isBlank() || dstHash.isBlank() || !srcHash.equals(dstHash, ignoreCase = true)) {
            onLog("LỖI XÁC MINH: SHA-256 không khớp! KHÔNG khởi động lại trước khi kiểm tra lại.", LogLevel.ERROR)
            return false
        }

        onStepProgress(1.0f, "Hoàn tất $targetLabel")
        onLog("✓ THÀNH CÔNG: $targetLabel khớp SHA-256 100%!", LogLevel.SUCCESS)
        return true
    }

    fun backupPartitionFromActiveSlot(
        partition: GuardPartition,
        activeSlot: String,
        destFile: File,
        onLog: (String, LogLevel) -> Unit
    ): PartitionFileMeta? {
        if (!Shell.getShell().isRoot) {
            onLog("LỖI: Không có quyền Root để backup!", LogLevel.ERROR)
            return null
        }
        if (!isValidSlotSuffix(activeSlot) || activeSlot.isBlank()) {
            onLog("LỖI: Không xác định được Active Slot hiện tại!", LogLevel.ERROR)
            return null
        }

        val srcDevice = "/dev/block/by-name/${partition.partitionName}$activeSlot"
        val quotedSrc = shellQuote(srcDevice)
        val quotedDst = shellQuote(destFile.absolutePath)

        onLog("Đang backup ${partition.partitionName}$activeSlot...", LogLevel.INFO)

        val existResult = Shell.cmd("[ -b $quotedSrc ] || [ -L $quotedSrc ]").exec()
        if (!existResult.isSuccess) {
            onLog("Bỏ qua: Không tìm thấy phân vùng $srcDevice trên thiết bị này.", LogLevel.WARNING)
            return null
        }

        destFile.parentFile?.mkdirs()
        val ddResult = Shell.cmd(
            "dd if=$quotedSrc of=$quotedDst bs=4096 2>&1 && sync && chmod 644 $quotedDst"
        ).exec()
        val ddOutput = (ddResult.out + ddResult.err).joinToString("\n").trim()
        if (!ddResult.isSuccess || hasFatalShellError(ddOutput)) {
            onLog("LỖI backup ${partition.partitionName}: $ddOutput", LogLevel.ERROR)
            destFile.delete()
            return null
        }

        val sizeBytes = destFile.length()
        if (sizeBytes <= 0L) {
            onLog("LỖI: File backup ${partition.defaultFileName} có dung lượng 0 bytes.", LogLevel.ERROR)
            destFile.delete()
            return null
        }

        val sha256 = runSingleLine("sha256sum $quotedDst | awk '{print \$1}'")
            .ifBlank { computeFileSha256(destFile) }

        onLog(
            "✓ Đã backup ${partition.defaultFileName} (${formatBytes(sizeBytes)}, SHA256: ${sha256.take(12)}...)",
            LogLevel.SUCCESS
        )

        return PartitionFileMeta(
            partitionName = partition.partitionName,
            fileName = partition.defaultFileName,
            filePath = destFile.absolutePath,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            source = "Backup ($activeSlot)",
            device = Build.DEVICE ?: "unknown",
            timestampMillis = System.currentTimeMillis()
        )
    }

    fun sanitizeFolderComponent(raw: String): String =
        raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
            .ifBlank { "UnknownROM" }

    fun buildSdcardBackupDir(osDisplayId: String, timestamp: String): String {
        val safeVersion = sanitizeFolderComponent(osDisplayId)
        val safeTime = sanitizeFolderComponent(timestamp)
        return "/sdcard/OnePlus Guard/Backup/$safeVersion - $safeTime"
    }

    fun scanCoreActivePartitions(activeSlot: String): List<BackupPartitionItem> {
        if (!Shell.getShell().isRoot) return emptyList()
        val suffix = activeSlot.trim()
        val preselected = setOf("init_boot", "recovery", "abl")
        val results = mutableListOf<BackupPartitionItem>()

        for (def in CorePartitionCatalog.corePartitions) {
            val candidates = if (suffix.isNotBlank()) {
                listOf("${def.baseName}$suffix", def.baseName)
            } else {
                listOf(def.baseName)
            }
            val found = candidates.firstOrNull { blockName ->
                val path = "/dev/block/by-name/$blockName"
                Shell.cmd("[ -b ${shellQuote(path)} ] || [ -L ${shellQuote(path)} ]").exec().isSuccess
            } ?: continue

            val blockPath = "/dev/block/by-name/$found"
            val size = runSingleLine("blockdev --getsize64 ${shellQuote(blockPath)}").toLongOrNull() ?: 0L
            if (size <= 0L) continue

            results.add(
                BackupPartitionItem(
                    baseName = def.baseName,
                    blockName = found,
                    blockPath = blockPath,
                    sizeBytes = size,
                    sha256 = null,
                    isSelected = def.baseName in preselected,
                    isDangerous = def.isDangerous
                )
            )
        }
        return results
    }

    fun scanExtraDevicePartitions(
        activeSlot: String,
        existingBaseNames: Set<String>
    ): List<BackupPartitionItem> {
        if (!Shell.getShell().isRoot) return emptyList()
        val suffix = activeSlot.trim()
        val inactiveSuffix = computeInactiveSlot(suffix)
        val rawNames = Shell.cmd("ls -1 /dev/block/by-name 2>/dev/null").exec().out
            .map { it.trim() }
            .filter { it.isNotBlank() && isValidPartitionName(it) }

        val results = mutableListOf<BackupPartitionItem>()
        val seenBases = existingBaseNames.toMutableSet()

        for (entry in rawNames.sorted()) {
            // Skip inactive slot duplicates
            if (inactiveSuffix.isNotBlank() && entry.endsWith(inactiveSuffix)) continue

            val baseName = if (suffix.isNotBlank() && entry.endsWith(suffix)) {
                entry.removeSuffix(suffix)
            } else {
                entry
            }

            if (baseName in seenBases || baseName.lowercase() in CorePartitionCatalog.excludedOversized) {
                continue
            }
            val blockPath = "/dev/block/by-name/$entry"
            val size = runSingleLine("blockdev --getsize64 ${shellQuote(blockPath)}").toLongOrNull() ?: 0L
            // Skip empty or > 512 MB partitions by default to avoid filling storage
            if (size <= 0L || size > 512L * 1024L * 1024L) continue

            seenBases.add(baseName)
            results.add(
                BackupPartitionItem(
                    baseName = baseName,
                    blockName = entry,
                    blockPath = blockPath,
                    sizeBytes = size,
                    sha256 = null,
                    isSelected = false,
                    isDangerous = CorePartitionCatalog.isDangerous(baseName)
                )
            )
        }
        return results
    }

    fun computePartitionSha256(blockPath: String): String? {
        if (!Shell.getShell().isRoot) return null
        val hash = runSingleLine("sha256sum ${shellQuote(blockPath)} | awk '{print \$1}'")
        return hash.takeIf { it.length == 64 }
    }

    fun backupPartitionToSdcard(
        item: BackupPartitionItem,
        sdcardDir: String,
        onLog: (String, LogLevel) -> Unit
    ): String? {
        if (!Shell.getShell().isRoot) {
            onLog("LỖI: Không có quyền Root để backup!", LogLevel.ERROR)
            return null
        }
        val fileName = "${item.baseName}.img"
        val dstPath = "$sdcardDir/$fileName"
        val quotedDir = shellQuote(sdcardDir)
        val quotedSrc = shellQuote(item.blockPath)
        val quotedDst = shellQuote(dstPath)

        onLog("Đang backup ${item.blockName} (${formatBytes(item.sizeBytes)})...", LogLevel.INFO)
        val ddRes = Shell.cmd(
            "mkdir -p $quotedDir && dd if=$quotedSrc of=$quotedDst bs=4096 2>&1 && sync"
        ).exec()
        val output = (ddRes.out + ddRes.err).joinToString("\n").trim()
        if (!ddRes.isSuccess || hasFatalShellError(output)) {
            onLog("LỖI backup ${item.blockName}: $output", LogLevel.ERROR)
            return null
        }

        val sha256 = runSingleLine("sha256sum $quotedDst | awk '{print \$1}'")
        if (sha256.length != 64) {
            onLog("LỖI: Không tính được SHA-256 cho $dstPath", LogLevel.ERROR)
            return null
        }

        onLog("✓ $fileName (${formatBytes(item.sizeBytes)})", LogLevel.SUCCESS)
        onLog("  SHA-256: $sha256", LogLevel.INFO)
        onLog("  ↳ $dstPath", LogLevel.INFO)
        return sha256
    }

    fun findLatestBackupDirWithOtaImages(): String? {
        if (!Shell.getShell().isRoot) return null
        val rootDir = "/sdcard/OnePlus Guard/Backup"
        val dirs = Shell.cmd("ls -1dt ${shellQuote(rootDir)}/*/ 2>/dev/null").exec().out
            .map { it.trim().trimEnd('/') }
            .filter { it.isNotBlank() }

        val targetNames = listOf("init_boot.img", "recovery.img", "abl.img")
        for (dir in dirs) {
            val hasAny = targetNames.any { name ->
                Shell.cmd("[ -f ${shellQuote("$dir/$name")} ]").exec().isSuccess
            }
            if (hasAny) return dir
        }
        return null
    }

    fun copyRootFileToAppPrivate(srcPath: String, destFile: File): Boolean {
        if (!Shell.getShell().isRoot) return false
        destFile.parentFile?.mkdirs()
        val quotedSrc = shellQuote(srcPath)
        val quotedDst = shellQuote(destFile.absolutePath)
        val res = Shell.cmd("cp $quotedSrc $quotedDst && sync && chmod 644 $quotedDst").exec()
        return res.isSuccess && destFile.exists() && destFile.length() > 0L
    }

    fun exportBackupFileToSdcard(
        srcFile: File,
        sdcardDir: String,
        fileName: String,
        onLog: (String, LogLevel) -> Unit
    ): Boolean {
        if (!Shell.getShell().isRoot) return false
        val dstPath = "$sdcardDir/$fileName"
        val quotedDir = shellQuote(sdcardDir)
        val quotedSrc = shellQuote(srcFile.absolutePath)
        val quotedDst = shellQuote(dstPath)

        val res = Shell.cmd("mkdir -p $quotedDir && cp $quotedSrc $quotedDst && sync").exec()
        return if (res.isSuccess) {
            onLog("  ↳ Đã lưu ra bộ nhớ: $dstPath", LogLevel.INFO)
            true
        } else {
            val err = (res.out + res.err).joinToString(" ").trim()
            onLog("  ⚠ Không thể chép ra /sdcard ($err)", LogLevel.WARNING)
            false
        }
    }

    fun writeBackupChecksumsToSdcard(
        sdcardDir: String,
        checksums: List<Pair<String, String>>
    ): Boolean {
        if (!Shell.getShell().isRoot || checksums.isEmpty()) return false
        val content = checksums.joinToString("\n") { (fileName, hash) -> "$hash  $fileName" }
        val dstPath = "$sdcardDir/sha256sums.txt"
        val quotedDir = shellQuote(sdcardDir)
        val quotedDst = shellQuote(dstPath)
        val quotedContent = shellQuote(content)
        return Shell.cmd("mkdir -p $quotedDir && printf '%s\\n' $quotedContent > $quotedDst && sync")
            .exec().isSuccess
    }

    fun executePowerAction(action: PowerAction): Boolean {
        if (!Shell.getShell().isRoot) return false
        if (action == PowerAction.REFRESH_ALL) {
            val activeScopes = runCatching {
                com.luckyzyx.luckytool.ui.service.XposedServiceBridge.activeScopePackages()
            }.getOrDefault(emptyList())
            val skipPkgs = setOf(
                "android",
                "system",
                "com.android.systemui",
                "com.oneplusguard.app",
                "com.oneplusguard.app.debug"
            )
            val cmds = mutableListOf<String>()
            val appTargets = (activeScopes + listOf("com.oppo.launcher", "com.android.launcher"))
                .distinct()
                .filter { it.isNotBlank() && it !in skipPkgs && it.matches(Regex("[a-zA-Z0-9._]+")) }
            for (pkg in appTargets) {
                cmds.add("am force-stop '$pkg' 2>/dev/null || true")
            }
            cmds.add("killall com.android.systemui 2>/dev/null || pkill -f com.android.systemui 2>/dev/null || true")
            return Shell.cmd(*cmds.toTypedArray()).exec().isSuccess
        }
        val result = Shell.cmd(action.command).exec()
        return result.isSuccess
    }

    private fun runSingleLine(command: String): String {
        val res = Shell.cmd(command).exec()
        return res.out.firstOrNull()?.trim().orEmpty()
    }

    private fun runMultiLine(command: String): String {
        val res = Shell.cmd(command).exec()
        return res.out.joinToString("\n").trim()
    }

    private fun shellQuote(value: String): String =
        "'${value.replace("'", "'\\''")}'"

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.2f MB", mb)
    }

    /**
     * Analyzes flash/backup log lines when an operation fails and returns a
     * concise, user-friendly explanation of the root cause and suggested fix.
     */
    fun diagnoseFlashError(logs: List<LogLine>, isVi: Boolean): FlashErrorDiagnosis {
        val combined = logs.joinToString("\n") { it.message }
        val lower = combined.lowercase()

        return when {
            lower.contains("operation not permitted") -> FlashErrorDiagnosis(
                title = if (isVi) "Phân vùng đang bị khóa ghi (EPERM)" else "Partition Write-Protected (EPERM)",
                cause = if (isVi) {
                    "Kernel hoặc tiến trình cập nhật OTA (update_engine) đang khóa phân vùng đích ở chế độ chỉ đọc hoặc chặn ghi trực tiếp."
                } else {
                    "The kernel or OTA update_engine is locking the target partition read-only or blocking direct block writes."
                },
                suggestion = if (isVi) {
                    "1. Chờ tiến trình cài đặt OTA hoàn tất 100% (hiện nút Khởi động lại) rồi thử lại.\n" +
                        "2. Mở KernelSU/Magisk → kiểm tra đã cấp Root đầy đủ và tắt \"Umount modules\" cho OnePlus Guard.\n" +
                        "3. Nếu kernel vẫn chặn ghi khe chờ, hãy flash qua Fastboot hoặc TWRP."
                } else {
                    "1. Ensure the system OTA installation is 100% finished before flashing.\n" +
                        "2. In KernelSU/Magisk, verify full Root grant and disable \"Umount modules\" for OnePlus Guard.\n" +
                        "3. If the kernel still blocks inactive-slot writes, flash via Fastboot or TWRP."
                }
            )

            lower.contains("read-only file system") -> FlashErrorDiagnosis(
                title = if (isVi) "Hệ thống tệp chỉ đọc (Read-Only)" else "Read-Only File System",
                cause = if (isVi) {
                    "Phân vùng đích hoặc bộ nhớ lưu trữ đang ở trạng thái chỉ đọc."
                } else {
                    "The target partition or storage volume is mounted read-only."
                },
                suggestion = if (isVi) {
                    "Chờ tiến trình Virtual A/B merge hoàn tất hoặc khởi động lại máy rồi thực hiện lại."
                } else {
                    "Wait for Virtual A/B merge to finish or reboot the device and try again."
                }
            )

            lower.contains("permission denied") -> FlashErrorDiagnosis(
                title = if (isVi) "Từ chối quyền truy cập (Permission Denied)" else "Permission Denied",
                cause = if (isVi) {
                    "Ứng dụng chưa có đủ quyền Root hoặc SELinux chặn truy cập tệp nguồn / phân vùng đích."
                } else {
                    "Insufficient Root privileges or SELinux blocked access to the source file or target block device."
                },
                suggestion = if (isVi) {
                    "Kiểm tra lại quyền Root của OnePlus Guard trong KernelSU / Magisk / APatch và chọn lại tệp .img."
                } else {
                    "Re-verify Root permission for OnePlus Guard in KernelSU / Magisk / APatch and re-pick the .img file."
                }
            )

            lower.contains("sparse image") || lower.contains("0x3aff26ed") -> FlashErrorDiagnosis(
                title = if (isVi) "Sai định dạng ảnh (Android Sparse Image)" else "Unsupported Android Sparse Image",
                cause = if (isVi) {
                    "Tệp .img đang ở định dạng Sparse (chỉ dùng cho Fastboot), không thể ghi trực tiếp bằng dd."
                } else {
                    "The selected .img is an Android Sparse Image (Fastboot-only) and cannot be written with raw dd."
                },
                suggestion = if (isVi) {
                    "Dùng tệp raw .img được trích xuất từ payload.bin hoặc bản sao lưu tạo bởi tab Sao lưu."
                } else {
                    "Use a raw .img extracted from payload.bin or backed up from the Backup tab."
                }
            )

            lower.contains("no space left") || lower.contains("lớn hơn phân vùng đích") -> FlashErrorDiagnosis(
                title = if (isVi) "Kích thước ảnh vượt quá phân vùng" else "Image Larger Than Target Partition",
                cause = if (isVi) {
                    "Tệp .img lớn hơn dung lượng thực tế của phân vùng đích."
                } else {
                    "The .img file exceeds the target partition's block size."
                },
                suggestion = if (isVi) {
                    "Kiểm tra lại xem bạn đã chọn đúng tệp .img cho đúng phân vùng và đúng model máy chưa."
                } else {
                    "Double-check that you selected the right .img for the matching partition and device model."
                }
            )

            lower.contains("sha-256 không khớp") || lower.contains("lỗi xác minh") -> FlashErrorDiagnosis(
                title = if (isVi) "Xác minh SHA-256 không khớp" else "SHA-256 Verification Mismatch",
                cause = if (isVi) {
                    "Dữ liệu đọc lại từ phân vùng sau khi ghi không khớp với tệp gốc."
                } else {
                    "Data read back from the partition did not match the source image checksum."
                },
                suggestion = if (isVi) {
                    "KHÔNG khởi động lại ngay! Hãy thử Flash lại lần nữa hoặc kiểm tra lại tệp .img gốc xem có bị hỏng không."
                } else {
                    "Do NOT reboot yet! Retry flashing or verify that the source .img file is not corrupted."
                }
            )

            lower.contains("i/o error") || lower.contains("input/output error") -> FlashErrorDiagnosis(
                title = if (isVi) "Lỗi đọc/ghi bộ nhớ (I/O Error)" else "Storage I/O Error",
                cause = if (isVi) {
                    "Xảy ra lỗi I/O khi đọc tệp nguồn hoặc ghi xuống bộ nhớ UFS."
                } else {
                    "An I/O error occurred while reading the source file or writing to UFS storage."
                },
                suggestion = if (isVi) {
                    "Kiểm tra lại tệp .img (sao lưu/tải lại mới) và đảm bảo bộ nhớ còn đủ dung lượng trống."
                } else {
                    "Re-verify or re-download the .img file and ensure sufficient free storage space."
                }
            )

            lower.contains("không tìm thấy phân vùng đích") -> FlashErrorDiagnosis(
                title = if (isVi) "Không tìm thấy phân vùng đích" else "Target Partition Not Found",
                cause = if (isVi) {
                    "Thiết bị không có phân vùng hoặc hậu tố khe (_a/_b) như đã chọn."
                } else {
                    "The target block device or slot suffix (_a/_b) does not exist on this device."
                },
                suggestion = if (isVi) {
                    "Kiểm tra lại tên phân vùng và chọn đúng chế độ khe (Khe chờ / Không hậu tố)."
                } else {
                    "Verify the partition name and slot target (Inactive Slot vs. No Suffix)."
                }
            )

            else -> {
                val lastError = logs.lastOrNull { it.level == LogLevel.ERROR }?.message
                    ?: (if (isVi) "Lệnh hệ thống trả về mã lỗi không xác định." else "System command exited with an error.")
                FlashErrorDiagnosis(
                    title = if (isVi) "Không thể hoàn tất quá trình Flash" else "Flash Operation Failed",
                    cause = lastError,
                    suggestion = if (isVi) {
                        "Nhấn biểu tượng Sao chép góc phải khung log để kiểm tra chi tiết hoặc gửi báo lỗi."
                    } else {
                        "Tap the Copy button on the log box to inspect full details or report the issue."
                    }
                )
            }
        }
    }
}

data class FlashErrorDiagnosis(
    val title: String,
    val cause: String,
    val suggestion: String
)

