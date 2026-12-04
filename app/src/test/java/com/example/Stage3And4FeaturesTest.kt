package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.model.BalancePeriod
import com.example.model.CartItem
import com.example.model.Customer
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.SaleLineItem
import com.example.model.SaleUnit
import com.example.model.StoreTransaction
import com.example.model.Supplier
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.todayUtcMidnightMillis
import com.example.ui.screens.BalanceScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.MercadoVerdeTheme
import com.example.viewmodel.BalanceSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class Stage3And4FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = todayUtcMidnightMillis()
    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun inventoryScreen_filtersByExpiringSoonAndExpiredAndDuplicates() {
        var duplicatedId: String? = null
        val products = listOf(
            Product(
                id = "soon",
                name = "Leche Fresca",
                category = ProductCategory.COSAS_FRIAS.name,
                unit = SaleUnit.LITER.name,
                salePrice = 1.80,
                stock = 8.0,
                minStock = 2.0,
                expirationDateMillis = today + 2L * dayMs
            ),
            Product(
                id = "exp",
                name = "Yogurt Natural",
                category = ProductCategory.COSAS_FRIAS.name,
                unit = SaleUnit.UNID.name,
                salePrice = 1.20,
                stock = 4.0,
                minStock = 2.0,
                expirationDateMillis = today - 2L * dayMs
            ),
            Product(
                id = "ok",
                name = "Arroz Blanco",
                category = ProductCategory.ALMACEN.name,
                unit = SaleUnit.KG.name,
                salePrice = 1.50,
                stock = 20.0,
                minStock = 5.0,
                expirationDateMillis = null
            )
        )

        composeRule.setContent {
            MercadoVerdeTheme {
                InventoryScreen(
                    productsState = UiState.Success(products),
                    onOpenScanner = {},
                    onOpenAddProduct = {},
                    onEditProduct = {},
                    onDuplicateProduct = { duplicatedId = it.id }
                )
            }
        }

        composeRule.onNodeWithTag("inventory_filter_expiring_soon").performClick()
        composeRule.onNodeWithText("Leche Fresca").assertIsDisplayed()
        composeRule.onNodeWithText("Yogurt Natural").assertDoesNotExist()
        composeRule.onNodeWithText("Arroz Blanco").assertDoesNotExist()

        composeRule.onNodeWithTag("inventory_duplicate_soon").performClick()
        assertEquals("soon", duplicatedId)

        composeRule.onNodeWithTag("inventory_filter_expired").performClick()
        composeRule.onNodeWithText("Yogurt Natural").assertIsDisplayed()
        composeRule.onNodeWithText("Leche Fresca").assertDoesNotExist()
    }

    @Test
    fun posCheckout_supportsCardPaymentAndDiscount() {
        val product = Product(
            id = "p1",
            name = "Cubeta Huevo 30u",
            category = ProductCategory.ALMACEN.name,
            unit = SaleUnit.BOX.name,
            salePrice = 35000.0,
            costPrice = 25000.0,
            stock = 12.0,
            minStock = 2.0
        )
        var capturedMethod: PaymentMethod? = null
        var capturedDiscount: Double? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                PosScreen(
                    productsState = UiState.Success(listOf(product)),
                    customersState = UiState.Success(emptyList()),
                    cartItems = listOf(CartItem(product, 2.0)), // ₲ 70.000 subtotal
                    isBusy = false,
                    lastReceiptText = null,
                    onOpenScanner = {},
                    onOpenAddProduct = {},
                    onSetCartQuantity = { _, _ -> },
                    onIncrementUnit = {},
                    onDecrementUnit = {},
                    onClearCart = {},
                    onCheckout = { method, _, discount, _ ->
                        capturedMethod = method
                        capturedDiscount = discount
                    },
                    onCreateQuickCustomer = { _, _, _ -> },
                    onDismissReceipt = {},
                    weightPromptProduct = null,
                    onSetWeightPromptProduct = {}
                )
            }
        }

        composeRule.onNodeWithTag("pos_floating_cart_bar").performClick()
        composeRule.onNodeWithTag("checkout_discount_input").performTextInput("5000")
        composeRule.onNodeWithTag("payment_method_CARD").performClick()
        composeRule.onNodeWithTag("confirm_sale_button").performClick()

        assertEquals(PaymentMethod.CARD, capturedMethod)
        assertEquals(5000.0, capturedDiscount ?: 0.0, 0.001)
    }

    @Test
    fun balanceScreen_separatesRevenueCostProfitAndSupportsReturns() {
        val saleItems = SaleLineItem.encodeList(
            listOf(SaleLineItem("p1", "Manzana Roja", SaleUnit.KG.name, 2.0, 4.0, 2.5))
        )
        val saleTx = StoreTransaction(
            id = "tx1",
            type = TransactionType.SALE.name,
            totalAmount = 8.0,
            costTotal = 5.0,
            paymentMethod = PaymentMethod.CASH.name,
            description = "Manzana Roja (2 kg)",
            itemsJson = saleItems,
            itemCount = 1L
        )
        var returnedTxId: String? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                BalanceScreen(
                    transactionsState = UiState.Success(listOf(saleTx)),
                    summary = BalanceSummary(
                        totalSales = 100000.0,
                        totalCogs = 60000.0,
                        totalExpenses = 15000.0
                    ),
                    selectedPeriod = BalancePeriod.TODAY,
                    isBusy = false,
                    onSelectPeriod = {},
                    onRecordExpense = { _, _, _, _ -> },
                    onReturnSale = { returnedTxId = it.id },
                    onDeleteTransaction = {}
                )
            }
        }

        composeRule.onNodeWithText("₲ 25.000").assertIsDisplayed() // Net Profit (100.000 - 60.000 - 15.000)
        composeRule.onNodeWithText("₲ 100.000").assertIsDisplayed() // Ingresos
        composeRule.onNodeWithText("₲ 60.000").assertIsDisplayed() // Costos
        composeRule.onNodeWithText("₲ 40.000").assertIsDisplayed() // Ganancia bruta
        composeRule.onNodeWithText("₲ 15.000").assertIsDisplayed() // Gastos

        composeRule.onNodeWithTag("return_sale_tx1").performClick()
        composeRule.onNodeWithText("Confirmar devolución").performClick()
        assertEquals("tx1", returnedTxId)
    }

    @Test
    fun customersScreen_displaysDocumentAndHistoryDialog() {
        val customer = Customer(
            id = "c1",
            name = "María González",
            phone = "0981123456",
            documentId = "4123987",
            totalDebt = 12.50
        )
        val tx = StoreTransaction(
            id = "tx_fiado",
            type = TransactionType.SALE.name,
            totalAmount = 12.50,
            paymentMethod = PaymentMethod.CREDIT.name,
            description = "Venta fiada: Queso + Pan",
            customerId = "c1",
            customerName = "María González"
        )

        composeRule.setContent {
            MercadoVerdeTheme {
                CustomersScreen(
                    customersState = UiState.Success(listOf(customer)),
                    transactionsState = UiState.Success(listOf(tx)),
                    isBusy = false,
                    onSaveCustomer = { _, _, _, _, _, _ -> },
                    onRecordPayment = { _, _, _, _ -> },
                    onDeleteCustomer = {}
                )
            }
        }

        composeRule.onNodeWithText("Doc: 4123987").assertIsDisplayed()
        composeRule.onNodeWithTag("customer_history_c1").performClick()
        composeRule.onNodeWithText("Venta fiada: Queso + Pan").assertIsDisplayed()
    }

    @Test
    fun suppliersScreen_opensPurchaseFlowAndSubmitsStockEntry() {
        val product = Product(
            id = "p1",
            name = "Gaseosa 2L",
            category = ProductCategory.COSAS_FRIAS.name,
            unit = SaleUnit.UNID.name,
            salePrice = 2.50,
            costPrice = 1.75,
            stock = 4.0,
            minStock = 2.0
        )
        val supplier = Supplier(
            id = "s1",
            name = "Distribuidora Guaraní",
            phone = "021555000",
            address = "Av. Eusebio Ayala 123",
            suppliedProductsNote = "Gaseosas y aguas",
            totalDebt = 25.0
        )
        var recordedQty: Double? = null
        var recordedSupplierName: String? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                SuppliersScreen(
                    suppliersState = UiState.Success(listOf(supplier)),
                    productsState = UiState.Success(listOf(product)),
                    transactionsState = UiState.Success(emptyList()),
                    isBusy = false,
                    onBack = {},
                    onSaveSupplier = { _, _, _, _, _, _, _ -> },
                    onRecordStockPurchase = { _, qty, _, sup, _, _, onDone ->
                        recordedQty = qty
                        recordedSupplierName = sup?.name
                        onDone()
                    },
                    onRecordSupplierPayment = { _, _, _, _ -> },
                    onDeleteSupplier = {}
                )
            }
        }

        composeRule.onNodeWithText("Distribuidora Guaraní").assertIsDisplayed()
        composeRule.onNodeWithTag("open_stock_purchase_button").performClick()
        composeRule.onNodeWithTag("confirm_stock_purchase_button").performClick()

        assertNotNull(recordedQty)
        assertTrue((recordedQty ?: 0.0) > 0.0)
        assertEquals(null, recordedSupplierName)
    }
}
