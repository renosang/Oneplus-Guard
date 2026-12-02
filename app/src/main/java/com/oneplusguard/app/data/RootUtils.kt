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

    fun resolveChipsetName(socModel: String, boardPlatform: String): String {
        val code = socModel.trim().uppercase()
        val platform = boardPlatform.trim().lowercase()
        return when {
            code.contains("SM8750") || platform == "sun" -> "Snapdragon 8 Elite"
            code.contains("SM8650") || platform == "pineapple" -> "Snapdragon 8 Gen 3"
            code.contains("SM8635") || platform == "cliffs" -> "Snapdragon 8s Gen 3"
            code.contains("SM8550") || platform == "kalama" -> "Snapdragon 8 Gen 2"
            code.contains("SM8475") || platform == "cape" -> "Snapdragon 8+ Gen 1"
            code.contains("SM8450") || platform == "taro" -> "Snapdragon 8 Gen 1"
            code.contains("SM8350") || platform == "lahaina" -> "Snapdragon 888"
            code.contains("SM7675") -> "Snapdragon 7+ Gen 3"
            code.contains("SM7550") -> "Snapdragon 7 Gen 3"
            code.contains("MT6991") -> "Dimensity 9400"
            code.contains("MT6989") -> "Dimensity 9300"
            code.contains("MT6985") -> "Dimensity 9200"
            code.contains("MT6983") -> "Dimensity 9000"
            code.isNotBlank() -> code
            platform.isNotBlank() -> platform.uppercase()
            else -> Build.HARDWARE ?: "Unknown SoC"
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

        val socProp = runSingleLine("getprop ro.soc.model").ifBlank { socFromBuild }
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
            chipset = resolveChipsetName(socProp, boardPlatform),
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
}

