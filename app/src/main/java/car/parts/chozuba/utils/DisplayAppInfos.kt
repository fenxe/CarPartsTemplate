package car.parts.chozuba.utils

import android.content.Context
import java.io.File
import java.util.Locale


fun getDirectorySize(file: File?): Long {
    if (file == null || !file.exists()) return 0L

    if (file.isFile) return file.length()

    return file.listFiles()?.sumOf { getDirectorySize(it) } ?: 0L
}

fun getInstalledAppSize(context: Context): Long {
    val appInfo = context.applicationInfo

    var totalSize = 0L

    // Base APK
    totalSize += File(appInfo.sourceDir).length()

    // Split APKs, if present
    appInfo.splitSourceDirs?.forEach { path ->
        totalSize += File(path).length()
    }

    // Extracted native libraries
    totalSize += getDirectorySize(File(appInfo.nativeLibraryDir))

    return totalSize
}

fun getAppCacheSize(context: Context): Long {
    return getDirectorySize(context.cacheDir) +
            getDirectorySize(context.externalCacheDir) +
            getDirectorySize(context.codeCacheDir)
}

fun formatAppInstalledSize(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024

    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.2f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun getAppUserDataSize(context: Context): Long {
    val internalDataSize = (
            getDirectorySize(File(context.applicationInfo.dataDir)) -
                    getDirectorySize(context.cacheDir) -
                    getDirectorySize(context.codeCacheDir)
            ).coerceAtLeast(0L)

    val externalDataSize = context.getExternalFilesDirs(null)
        .filterNotNull()
        .sumOf { getDirectorySize(it) }

    return internalDataSize + externalDataSize
}

