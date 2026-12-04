package com.example.data

import com.example.model.ProductCategory
import com.example.model.SaleUnit

data class ProductCatalogCandidate(
    val name: String,
    val barcode: String,
    val category: ProductCategory,
    val unit: SaleUnit,
    val suggestedImageKey: String,
    val imageUrl: String?,
    val sourceLabel: String
)

sealed interface CatalogLookupUiState {
    data object Idle : CatalogLookupUiState
    data class Searching(val label: String) : CatalogLookupUiState
    data class ResultsReady(
        val statusMessage: String,
        val candidates: List<ProductCatalogCandidate>
    ) : CatalogLookupUiState
    data class NotFound(val message: String) : CatalogLookupUiState
    data class ConnectionError(val message: String) : CatalogLookupUiState
}

object ProductCatalogMapper {
    fun mapToCandidate(
        product: OpenFoodFactsProduct,
        fallbackBarcode: String = "",
        sourceLabel: String
    ): ProductCatalogCandidate? {
        val rawName = product.productNameEs?.takeIf { it.isNotBlank() }
            ?: product.productName?.takeIf { it.isNotBlank() }
            ?: return null
        val cleanBrand = product.brands
            ?.substringBefore(",")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val fullName = if (cleanBrand != null && !rawName.contains(cleanBrand, ignoreCase = true)) {
            "${rawName.trim()} ($cleanBrand)".take(80)
        } else {
            rawName.trim().take(80)
        }
        val category = ProduceCatalogSuggester.suggestCategory(fullName, product.categoriesTags)
        val unit = ProduceCatalogSuggester.suggestUnit(fullName, category)
        val imageKey = ProduceCatalogSuggester.suggestImageKey(fullName, category)
        val remoteImage = listOfNotNull(
            product.imageFrontUrl?.trim(),
            product.imageUrl?.trim()
        ).firstOrNull { url ->
            url.startsWith("https://", ignoreCase = true)
        }?.take(1000)

        return ProductCatalogCandidate(
            name = fullName,
            barcode = product.code?.trim().orEmpty().ifBlank { fallbackBarcode.trim() },
            category = category,
            unit = unit,
            suggestedImageKey = imageKey,
            imageUrl = remoteImage,
            sourceLabel = sourceLabel
        )
    }
}
