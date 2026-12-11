package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBerry
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.Saffron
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

enum class AisleColor(
    val labelEs: String,
    val color: Color,
) {
    EMERALD("Verde", AccentEmerald),
    COBALT("Azul", Color(0xFF4D8FE8)),
    AMBER("Ámbar", Saffron),
    TERRACOTTA("Naranja", AccentTerracotta),
    BERRY("Rosa", AccentBerry),
    PURPLE("Morado", Color(0xFF9C7CE8)),
    TEAL("Turquesa", Color(0xFF26A69A)),
    SLATE("Gris", Color(0xFF8A9A93));

    companion object {
        fun fromRaw(raw: String?): AisleColor =
            entries.firstOrNull { it.name == raw } ?: SLATE
    }
}

data class DefaultAisleSpec(
    val name: String,
    val colorKey: AisleColor,
    val sortOrder: Int,
)

val DEFAULT_AISLE_SPECS: List<DefaultAisleSpec> = listOf(
    DefaultAisleSpec("Fruta y verdura", AisleColor.EMERALD, 0),
    DefaultAisleSpec("Lácteos", AisleColor.COBALT, 1),
    DefaultAisleSpec("Panadería", AisleColor.AMBER, 2),
    DefaultAisleSpec("Carnes y pescado", AisleColor.TERRACOTTA, 3),
    DefaultAisleSpec("Despensa", AisleColor.AMBER, 4),
    DefaultAisleSpec("Bebidas", AisleColor.TEAL, 5),
    DefaultAisleSpec("Congelados", AisleColor.COBALT, 6),
    DefaultAisleSpec("Limpieza", AisleColor.PURPLE, 7),
    DefaultAisleSpec("Higiene", AisleColor.BERRY, 8),
    DefaultAisleSpec("Otros", AisleColor.SLATE, 9),
)

val AISLE_SUGGESTIONS: List<String> = DEFAULT_AISLE_SPECS.map { it.name }

data class StarterHabitualSpec(
    val name: String,
    val quantity: String,
    val aisle: String,
)

val STARTER_HABITUAL_SPECS: List<StarterHabitualSpec> = listOf(
    StarterHabitualSpec("Leche", "6 L", "Lácteos"),
    StarterHabitualSpec("Huevos", "12 uds", "Lácteos"),
    StarterHabitualSpec("Yogures", "4 uds", "Lácteos"),
    StarterHabitualSpec("Pan", "1 barra", "Panadería"),
    StarterHabitualSpec("Manzanas", "1 kg", "Fruta y verdura"),
    StarterHabitualSpec("Plátanos", "1 kg", "Fruta y verdura"),
    StarterHabitualSpec("Pechuga de pollo", "500 g", "Carnes y pescado"),
    StarterHabitualSpec("Aceite de oliva", "1 L", "Despensa"),
    StarterHabitualSpec("Agua mineral", "1 pack", "Bebidas"),
    StarterHabitualSpec("Pastillas lavavajillas", "", "Limpieza"),
    StarterHabitualSpec("Papel higiénico", "1 pack", "Higiene"),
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

@Keep
@IgnoreExtraProperties
data class CustomAisle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorKey: String = AisleColor.SLATE.name,
    val sortOrder: Int = 0,
    val baseKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedColor: AisleColor
        get() = AisleColor.fromRaw(colorKey)
}

@Keep
@IgnoreExtraProperties
data class HabitualItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val quantity: String = "",
    val aisle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserConfig(
    val userId: String = "",
    val aislesInitialized: Boolean = false,
    val habitualsInitialized: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
