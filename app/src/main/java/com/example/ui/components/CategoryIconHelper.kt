package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.CustomCategory
import com.example.model.ProductCategory

data class CategoryIconChoice(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconHelper {
    val customIconChoices: List<CategoryIconChoice> = listOf(
        CategoryIconChoice("frutas", "Frutas/Agro", Icons.Rounded.Eco),
        CategoryIconChoice("almacen", "Almacén", Icons.Rounded.Storefront),
        CategoryIconChoice("cocina", "Cocina", Icons.Rounded.Restaurant),
        CategoryIconChoice("limpieza", "Limpieza", Icons.Rounded.CleaningServices),
        CategoryIconChoice("bebida", "Bebidas/Frío", Icons.Rounded.AcUnit),
        CategoryIconChoice("panaderia", "Panadería", Icons.Rounded.BakeryDining),
        CategoryIconChoice("carnes", "Carnes", Icons.Rounded.SetMeal),
        CategoryIconChoice("cafe", "Cafetería", Icons.Rounded.LocalCafe),
        CategoryIconChoice("mascotas", "Mascotas", Icons.Rounded.Pets),
        CategoryIconChoice("electronica", "Varios", Icons.Rounded.Devices),
        CategoryIconChoice("otros", "General", Icons.Rounded.Category)
    )

    fun iconForBuiltIn(category: ProductCategory): ImageVector = when (category) {
        ProductCategory.FRUTAS_VERDURAS -> Icons.Rounded.Eco
        ProductCategory.ALMACEN -> Icons.Rounded.Storefront
        ProductCategory.COCINA -> Icons.Rounded.Restaurant
        ProductCategory.LIMPIEZA -> Icons.Rounded.CleaningServices
        ProductCategory.COSAS_FRIAS -> Icons.Rounded.AcUnit
    }

    fun iconForKey(key: String?): ImageVector =
        customIconChoices.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Inventory2

    fun iconForCustomCategory(cat: CustomCategory): ImageVector = iconForKey(cat.iconKey)
}
