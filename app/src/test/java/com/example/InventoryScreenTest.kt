package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.model.UiState
import com.example.model.todayUtcMidnightMillis
import com.example.ui.screens.InventoryScreen
import com.example.ui.theme.MercadoVerdeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class InventoryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = todayUtcMidnightMillis()
    private val threeDaysLater = today + 3L * 24L * 60L * 60L * 1000L

    private val sampleProducts = listOf(
        Product(
            id = "p1",
            name = "Tomate Perita",
            barcode = "4062",
            category = ProductCategory.FRUTAS_VERDURAS.name,
            unit = SaleUnit.KG.name,
            salePrice = 15000.0,
            costPrice = 9000.0,
            stock = 12.0,
            minStock = 3.0,
            suggestedImageKey = "tomate"
        ),
        Product(
            id = "p2",
            name = "Coca-Cola 2L",
            barcode = "75010553",
            category = ProductCategory.COSAS_FRIAS.name,
            unit = SaleUnit.UNID.name,
            salePrice = 12500.0,
            costPrice = 9500.0,
            stock = 1.0,
            minStock = 5.0,
            suggestedImageKey = "bebida_fria",
            expirationDateMillis = threeDaysLater
        )
    )

    @Test
    fun inventoryScreen_displaysNewCategoriesQuickButtonExpirationAndLowStockAlert() {
        var adjustedId: String? = null
        var adjustedDelta: Double? = null
        var quickCreateOpened = false

        composeRule.setContent {
            MercadoVerdeTheme {
                InventoryScreen(
                    productsState = UiState.Success(sampleProducts),
                    onOpenScanner = {},
                    onOpenAddProduct = {},
                    onOpenQuickCreate = { quickCreateOpened = true },
                    onEditProduct = {},
                    onAdjustStock = { product, delta ->
                        adjustedId = product.id
                        adjustedDelta = delta
                    }
                )
            }
        }

        // Verify quick create button and new filter chips (without Abarrotes)
        composeRule.onNodeWithTag("inventory_quick_create_button").assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_filter_all").assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_filter_low_stock").assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_filter_FRUTAS_VERDURAS").assertIsDisplayed()
        composeRule.onNodeWithText("Abarrotes").assertDoesNotExist()

        composeRule.onNodeWithTag("inventory_quick_create_button").performClick()
        assertTrue(quickCreateOpened)

        composeRule.onNodeWithTag("inventory_summary_card").assertIsDisplayed()
        composeRule.onNodeWithText("Coca-Cola 2L").assertIsDisplayed()
        composeRule.onNodeWithText("₲ 12.500").assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_expiration_p2", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_stock_badge_p2", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Stock bajo: 1 unid").assertIsDisplayed()
        composeRule.onNodeWithTag("inventory_threshold_text_p2", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Mínimo recomendado: 5 unid").assertIsDisplayed()

        composeRule.onNodeWithTag("inventory_product_card_p1").performScrollTo()
        composeRule.onNodeWithText("Tomate Perita").assertIsDisplayed()
        composeRule.onNodeWithText("₲ 15.000").assertIsDisplayed()
        composeRule.onNodeWithText("Cantidad: 12.00 kg").assertIsDisplayed()

        composeRule.onNodeWithTag("inventory_increment_p1").performClick()
        assertEquals("p1", adjustedId)
        assertEquals(0.5, adjustedDelta ?: 0.0, 0.001)

        composeRule.onNodeWithTag("inventory_filter_COSAS_FRIAS").performScrollTo().performClick()
        composeRule.onNodeWithText("Coca-Cola 2L").assertIsDisplayed()
        composeRule.onNodeWithText("Tomate Perita").assertDoesNotExist()
    }
}
