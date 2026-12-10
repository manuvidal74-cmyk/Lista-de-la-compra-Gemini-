package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBerry
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTerracotta
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StoreCategory(
    val labelEs: String,
    val icon: ImageVector,
) {
    SUPERMARKET("Supermercado", Icons.Rounded.LocalGroceryStore),
    MARKET("Frutería / Mercado", Icons.Rounded.Storefront),
    BAKERY("Panadería", Icons.Rounded.BakeryDining),
    BUTCHER("Carnicería / Pescadería", Icons.Rounded.Restaurant),
    PHARMACY("Farmacia / Parafarmacia", Icons.Rounded.LocalPharmacy),
    OTHER("Otro comercio", Icons.Rounded.ShoppingBag);

    companion object {
        fun fromRaw(raw: String?): StoreCategory =
            entries.firstOrNull { it.name == raw } ?: SUPERMARKET
    }
}

enum class StoreColor(
    val labelEs: String,
    val color: Color,
) {
    EMERALD("Esmeralda", AccentEmerald),
    TERRACOTTA("Terracota", AccentTerracotta),
    AMBER("Ámbar", AccentAmber),
    COBALT("Cobalto", AccentCobalt),
    BERRY("Frambuesa", AccentBerry),
    TEAL("Turquesa", AccentTeal);

    companion object {
        fun fromRaw(raw: String?): StoreColor =
            entries.firstOrNull { it.name == raw } ?: EMERALD
    }
}

val AISLE_SUGGESTIONS: List<String> = listOf(
    "Fruta y verdura",
    "Lácteos",
    "Panadería",
    "Carnes y pescado",
    "Despensa",
    "Bebidas",
    "Congelados",
    "Limpieza",
    "Higiene",
    "Otros"
)

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = StoreCategory.SUPERMARKET.name,
    val colorKey: String = StoreColor.EMERALD.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedCategory: StoreCategory
        get() = StoreCategory.fromRaw(category)

    val resolvedColor: StoreColor
        get() = StoreColor.fromRaw(colorKey)
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = "",
    val name: String = "",
    val quantity: String = "",
    val aisle: String = "",
    val note: String = "",
    val checked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
