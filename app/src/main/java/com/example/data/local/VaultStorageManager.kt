package com.example.data.local

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

data class ImportedFileResult(
    val file: File,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val packageName: String?,
    val versionName: String?,
    val appLabel: String? = null,
    val iconPath: String? = null
)

data class BottleInspection(
    val packageName: String,
    val bottleSizeBytes: Long,
    val hasBaseApk: Boolean,
    val nativeAbis: List<String>,
    val dexCount: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val relativeBottlePath: String
)

class VaultStorageManager(private val context: Context) {

    val vaultRoot: File by lazy {
        File(context.filesDir, "vault").apply { mkdirs() }
    }

    val bottlesRoot: File by lazy {
        File(vaultRoot, "bottles").apply { mkdirs() }
    }

    fun categoryDir(category: String): File {
        val clean = when (category.uppercase()) {
            "APKS" -> "apks"
            "MEDIA" -> "media"
            "EDITS" -> "edits"
            "STREAMS" -> "streams"
            "DRIVERS" -> "drivers"
            "BOTTLES" -> "bottles"
            else -> "downloads"
        }
        return File(vaultRoot, clean).apply { mkdirs() }
    }

    fun bottleDirFor(packageName: String): File {
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(bottlesRoot, safePkg).apply { mkdirs() }
    }

    fun getBottleBaseApk(packageName: String): File? {
        val apk = File(bottleDirFor(packageName), "base.apk")
        return apk.takeIf { it.exists() }
    }

    fun resolveFile(relativePath: String): File {
        return File(vaultRoot, relativePath)
    }

    suspend fun computeVaultUsedBytes(): Long = withContext(Dispatchers.IO) {
        vaultRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun computeCategoryBreakdown(): Map<String, Long> = withContext(Dispatchers.IO) {
        val categories = listOf("APKS", "MEDIA", "EDITS", "STREAMS", "DRIVERS", "BOTTLES")
        categories.associateWith { cat ->
            categoryDir(cat).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
    }

    suspend fun importUriToVault(
        uri: Uri,
        category: String,
        quotaBytes: Long
    ): Result<ImportedFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "imported_${System.currentTimeMillis()}"
            var reportedSize = -1L

            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            val currentUsed = computeVaultUsedBytes()
            if (quotaBytes > 0L && reportedSize > 0 && currentUsed + reportedSize > quotaBytes) {
                throw IllegalStateException("Parent Storage Quota exceeded. Switch to Unlimited or free space in File Manager.")
            }

            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetDir = categoryDir(category)
            var destFile = File(targetDir, safeName)
            if (destFile.exists()) {
                val stem = destFile.nameWithoutExtension
                val ext = destFile.extension
                val suffix = System.currentTimeMillis() % 10000
                destFile = File(targetDir, if (ext.isNotEmpty()) "${stem}_$suffix.$ext" else "${stem}_$suffix")
            }

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var totalCopied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalCopied += read
                        if (quotaBytes > 0L && currentUsed + totalCopied > quotaBytes) {
                            destFile.delete()
                            throw IllegalStateException("Parent Storage Quota exceeded during import.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: throw IllegalStateException("Unable to read selected file.")

            val mimeType = resolver.getType(uri) ?: guessMimeType(destFile.name)
            var finalFile = destFile
            var pkgName: String? = null
            var verName: String? = null
            var appLabel: String? = null
            var iconPath: String? = null
            if (destFile.extension.equals("apk", ignoreCase = true) || category.equals("APKS", ignoreCase = true)) {
                val meta = parseAndProvisionBottle(destFile, displayName)
                if (meta != null) {
                    finalFile = meta.bottleApkFile
                    pkgName = meta.packageName
                    verName = meta.versionName
                    appLabel = meta.appLabel
                    iconPath = meta.iconPath
                }
            }

            ImportedFileResult(
                file = finalFile,
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = finalFile.length(),
                packageName = pkgName,
                versionName = verName,
                appLabel = appLabel,
                iconPath = iconPath
            )
        }
    }

    private data class ApkBottleMeta(
        val bottleApkFile: File,
        val packageName: String,
        val versionName: String,
        val appLabel: String,
        val iconPath: String?
    )

    private fun parseAndProvisionBottle(importedFile: File, fallbackName: String): ApkBottleMeta? {
        return try {
            val pm = context.packageManager
            val apkPath = importedFile.absolutePath
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, 0)
            } ?: return null

            val pkg = info.packageName ?: return null
            val ver = info.versionName ?: "1.0"
            val appInfo = info.applicationInfo?.apply {
                sourceDir = apkPath
                publicSourceDir = apkPath
            }
            val label = appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                ?: fallbackName.substringBeforeLast('.')

            // Move the imported APK strictly inside its isolated private Bottle directory (`filesDir/vault/bottles/<pkg>/base.apk`)
            val bottleDir = bottleDirFor(pkg)
            val bottleApk = File(bottleDir, "base.apk")
            if (importedFile.absolutePath != bottleApk.absolutePath) {
                if (bottleApk.exists()) bottleApk.delete()
                if (!importedFile.renameTo(bottleApk)) {
                    importedFile.copyTo(bottleApk, overwrite = true)
                    importedFile.delete()
                }
            }

            // Re-bind resources against moved bottleApk path so icon extraction always succeeds
            val movedAppInfo = info.applicationInfo?.apply {
                sourceDir = bottleApk.absolutePath
                publicSourceDir = bottleApk.absolutePath
            }

            var savedIconPath: String? = null
            runCatching {
                val drawable = movedAppInfo?.loadIcon(pm) ?: appInfo?.loadIcon(pm)
                if (drawable != null) {
                    val bmp = drawableToBitmap(drawable)
                    val iconFile = File(bottleDir, "app_icon.png")
                    FileOutputStream(iconFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    savedIconPath = iconFile.absolutePath
                }
            }

            writeBottleConfig(bottleDir, pkg, label, ver, "720p", 60, keepAlive = false)
            ApkBottleMeta(bottleApk, pkg, ver, label, savedIconPath)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun inspectBottle(packageName: String): BottleInspection? = withContext(Dispatchers.IO) {
        val bottleDir = bottleDirFor(packageName)
        if (!bottleDir.exists()) return@withContext null
        val totalSize = bottleDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val baseApk = File(bottleDir, "base.apk")
        var abis = emptyList<String>()
        var dexCount = 0
        var minSdk = 0
        var targetSdk = 0

        if (baseApk.exists()) {
            runCatching {
                val abiSet = linkedSetOf<String>()
                ZipFile(baseApk).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val name = entries.nextElement().name
                        if (name.endsWith(".dex")) dexCount++
                        if (name.startsWith("lib/") && name.count { it == '/' } >= 2) {
                            abiSet.add(name.substringAfter("lib/").substringBefore('/'))
                        }
                    }
                }
                abis = abiSet.toList()
            }
            runCatching {
                val pm = context.packageManager
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(baseApk.absolutePath, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(baseApk.absolutePath, 0)
                }
                val appInfo = info?.applicationInfo
                if (appInfo != null) {
                    minSdk = appInfo.minSdkVersion
                    targetSdk = appInfo.targetSdkVersion
                }
            }
        }

        BottleInspection(
            packageName = packageName,
            bottleSizeBytes = totalSize,
            hasBaseApk = baseApk.exists(),
            nativeAbis = abis,
            dexCount = dexCount,
            minSdk = minSdk,
            targetSdk = targetSdk,
            relativeBottlePath = "vault/bottles/${bottleDir.name}/"
        )
    }

    fun writeBottleConfig(
        bottleDir: File,
        packageName: String,
        appLabel: String,
        versionName: String,
        resolution: String,
        fps: Int,
        keepAlive: Boolean
    ) {
        runCatching {
            bottleDir.mkdirs()
            val cfg = File(bottleDir, "bottle_config.json")
            cfg.writeText(
                """
                {
                  "packageName": "${packageName.replace("\"", "")}",
                  "appLabel": "${appLabel.replace("\"", "")}",
                  "version": "${versionName.replace("\"", "")}",
                  "bottleIsolation": "filesDir/vault/bottles",
                  "externalSystemInstall": false,
                  "resolution": "$resolution",
                  "targetFps": $fps,
                  "keepAliveBackground": $keepAlive
                }
                """.trimIndent()
            )
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    suspend fun deleteVaultFile(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val target = resolveFile(relativePath)
        if (target.exists() && target.canonicalPath.startsWith(vaultRoot.canonicalPath)) {
            target.delete()
        } else {
            false
        }
    }

    suspend fun renameVaultFile(relativePath: String, newName: String): File? = withContext(Dispatchers.IO) {
        val source = resolveFile(relativePath)
        if (!source.exists()) return@withContext null
        val sanitized = newName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (sanitized.isBlank()) return@withContext null
        val dest = File(source.parentFile, sanitized)
        if (source.renameTo(dest)) dest else null
    }

    fun createShareIntent(relativePath: String, mimeType: String): Intent? {
        val file = resolveFile(relativePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun clearTempCaches(): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        context.cacheDir.walkTopDown().filter { it.isFile }.forEach { f ->
            val len = f.length()
            if (f.delete()) cleared += len
        }
        cleared
    }

    private fun guessMimeType(name: String): String = when {
        name.endsWith(".apk", true) -> "application/vnd.android.package-archive"
        name.endsWith(".mp4", true) -> "video/mp4"
        name.endsWith(".png", true) -> "image/png"
        name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
        name.endsWith(".json", true) -> "application/json"
        name.endsWith(".zip", true) -> "application/zip"
        else -> "application/octet-stream"
    }
}
