
package car.parts.chozuba.data

import android.content.Context
import androidx.core.content.edit

object WishlistPreferences {

    private const val PREFS_NAME = "car_parts_preferences"
    private const val KEY_WISHLIST = "wishlist_product_ids"

    fun getWishlist(context: Context): Set<String> {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return preferences
            .getStringSet(KEY_WISHLIST, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun saveWishlist(
        context: Context,
        productIds: Set<String>
    ) {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        preferences.edit {
            putStringSet(KEY_WISHLIST, productIds.toSet())
        }
    }
}
