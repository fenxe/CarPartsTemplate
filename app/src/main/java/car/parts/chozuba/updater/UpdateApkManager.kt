
package car.parts.chozuba.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object UpdateApkManager {

    private const val APK_FILE_NAME = "CarParts_update.apk"

    fun getApkFile(context: Context): File {
        return File(context.cacheDir, APK_FILE_NAME)
    }

    fun deleteOldApk(context: Context) {
        getApkFile(context).delete()
    }

    fun cleanup(context: Context) {
        deleteOldApk(context)
    }


    suspend fun getApkSize(downloadUrl: String): Long =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null

            try {
                connection = URL(downloadUrl).openConnection() as HttpURLConnection
                connection.requestMethod = "HEAD"
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = true

                connection.connect()

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("Unable to retrieve APK size.")
                }

                connection.contentLengthLong

            } finally {
                connection?.disconnect()
            }
        }



    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Long, Long) -> Unit
    ): File = withContext(Dispatchers.IO) {

        val apkFile = getApkFile(context)
        apkFile.delete()

        var connection: HttpURLConnection? = null

        try {
            connection = URL(downloadUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = true

            val responseCode = connection.responseCode

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Download failed. HTTP error: $responseCode")
            }

            val totalBytes = connection.contentLengthLong

            connection.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->

                    val buffer = ByteArray(8192)
                    var downloadedBytes = 0L

                    while (true) {
                        currentCoroutineContext().ensureActive()

                        val bytesRead = input.read(buffer)

                        if (bytesRead == -1) break

                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        withContext(Dispatchers.Main) {
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                }
            }

            if (!apkFile.exists() || apkFile.length() == 0L) {
                throw IOException("Downloaded APK is empty.")
            }

            if (totalBytes > 0 && apkFile.length() != totalBytes) {
                throw IOException("Downloaded APK is incomplete.")
            }

            apkFile

        } catch (e: Exception) {
            apkFile.delete()
            throw e

        } finally {
            connection?.disconnect()
        }
    }


    fun installApk(context: Context, apkFile: File) {
        require(apkFile.exists()) {
            "Downloaded APK could not be found."
        }

        val apkUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(installIntent)
    }


}
