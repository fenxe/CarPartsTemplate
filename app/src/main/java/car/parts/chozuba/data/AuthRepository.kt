
package car.parts.chozuba.data

import kotlinx.serialization.Serializable
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

@Serializable
private data class ProfileRoleDto(
    val role: String
)

object AuthRepository {

    suspend fun signIn(
        email: String,
        password: String
    ) {
        SupabaseProvider.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() {
        SupabaseProvider.client.auth.signOut()
    }

    suspend fun isCurrentUserAdmin(): Boolean {

        val client = SupabaseProvider.client

        val user = client.auth.currentUserOrNull()
            ?: return false

        val profile = client
            .from("profiles")
            .select(
                columns = Columns.list("role")
            ) {
                filter {
                    eq("id", user.id)
                }
            }
            .decodeSingle<ProfileRoleDto>()

        return profile.role == "admin"
    }
}
