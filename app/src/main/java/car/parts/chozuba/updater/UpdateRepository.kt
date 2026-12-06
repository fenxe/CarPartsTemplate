
package car.parts.chozuba.updater

import android.content.Context
import car.parts.chozuba.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.core.content.edit

object UpdateRepository {

    private const val BASE_URL =
        "https://car-parts-updater.cievemote.workers.dev"   // use your own keys latest download- "https://car-parts-updater.cievemote.workers.dev/download" changelog- "https://car-parts-updater.cievemote.workers.dev/changelog"

    private const val LAST_AUTO_CHECK = "last_auto_update_check"


    suspend fun getLatestUpdate(): UpdateInfo =
        withContext(Dispatchers.IO) {

            val connection = URL("$BASE_URL/latest")
                .openConnection() as HttpURLConnection

            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("Unable to check for updates.")
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val json = JSONObject(response)

                // Retrieve the actual changelog text.
                val changelogConnection = URL("$BASE_URL/changelog")
                    .openConnection() as HttpURLConnection

                val changelogText = try {
                    changelogConnection.requestMethod = "GET"
                    changelogConnection.connectTimeout = 15000
                    changelogConnection.readTimeout = 15000

                    if (changelogConnection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw Exception("Unable to retrieve release notes.")
                    }

                    changelogConnection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                } finally {
                    changelogConnection.disconnect()
                }

                UpdateInfo(
                    version = json.getString("version"),
                    versionCode = json.getInt("versionCode"),
                    apk = json.getString("apk"),
                    changelog = changelogText,
                    releaseNotes = json.getString("releaseNotes")
                )

            } finally {
                connection.disconnect()
            }
        }


    suspend fun checkForUpdate(): UpdateInfo? {
        val latest = getLatestUpdate()

        return if (latest.versionCode > BuildConfig.VERSION_CODE) {
            latest
        } else {
            null
        }
    }


    fun shouldAutoCheck(
        context: Context,
        intervalMinutes: Int
    ): Boolean {
        val prefs = context.getSharedPreferences(
            "car_parts_settings",
            Context.MODE_PRIVATE
        )

        val lastCheck = prefs.getLong(LAST_AUTO_CHECK, 0L)

        if (lastCheck == 0L) return true

        val cooldownMillis = intervalMinutes * 60L * 1000L
        val elapsedMillis = System.currentTimeMillis() - lastCheck

        return elapsedMillis >= cooldownMillis
    }

    fun saveAutoCheckTime(context: Context) {
        context.getSharedPreferences(
            "car_parts_settings",
            Context.MODE_PRIVATE
        ).edit {
            putLong(
                LAST_AUTO_CHECK,
                System.currentTimeMillis()
            )
        }
    }

}
