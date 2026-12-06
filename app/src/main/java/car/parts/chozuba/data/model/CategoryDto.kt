
package car.parts.chozuba.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val slug: String
)

@Serializable
data class CategoryWriteDto(
    val name: String,
    val slug: String
)