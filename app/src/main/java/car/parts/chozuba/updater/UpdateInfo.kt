package car.parts.chozuba.updater

data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val apk: String,
    val changelog: String,
    val releaseNotes: String
)