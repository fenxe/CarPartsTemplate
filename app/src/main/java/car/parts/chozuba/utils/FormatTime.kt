package car.parts.chozuba.utils

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatStockMovementDate(dateTime: String): String {
    return try {
        val instant = OffsetDateTime.parse(dateTime).toInstant()

        val formatter = DateTimeFormatter
            .ofPattern("MMMM d, yyyy • h:mm a", Locale.getDefault())
            .withZone(ZoneId.systemDefault())

        formatter.format(instant)
    } catch (_: Exception) {
        dateTime
    }
}