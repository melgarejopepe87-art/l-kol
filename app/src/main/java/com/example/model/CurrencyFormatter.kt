package com.example.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Formatea montos oficialmente en Guaraníes Paraguayos (₲) sin decimales y con punto como
 * separador de miles: ej. ₲ 10.000, ₲ 25.000, ₲ 150.000, ₲ 1.000.000.
 */
fun formatGuaranies(amount: Double): String {
    val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0L else amount.roundToLong()
    val symbols = DecimalFormatSymbols(Locale("es", "PY")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val formatter = DecimalFormat("#,##0", symbols)
    return if (safeAmount < 0L) {
        "-₲ ${formatter.format(abs(safeAmount))}"
    } else {
        "₲ ${formatter.format(safeAmount)}"
    }
}

/**
 * Formatea un monto en Guaraníes para rellenar campos de texto numéricos editables sin ".0".
 */
fun formatGuaraniesInput(amount: Double): String {
    if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) return ""
    return amount.roundToLong().toString()
}

fun roundGuaranies(amount: Double): Double {
    if (amount.isNaN() || amount.isInfinite()) return 0.0
    return amount.roundToLong().toDouble()
}

/**
 * Interpreta entradas numéricas en Guaraníes admitiendo:
 * - Enteros simples: "10000" -> 10000.0
 * - Separadores de miles paraguayos: "10.000", "1.000.000" -> 10000.0, 1000000.0
 * - Valores decimales programáticos heredados: "1500.0", "15.50" -> redondeados al Guaraní entero
 */
fun parseGuaraniesInput(raw: String): Double {
    val cleaned = raw
        .replace("₲", "")
        .replace("Gs.", "", ignoreCase = true)
        .replace("Gs", "", ignoreCase = true)
        .replace("USD", "", ignoreCase = true)
        .replace("$", "")
        .trim()
        .replace(" ", "")
    if (cleaned.isEmpty()) return 0.0

    val normalized = when {
        // Múltiples puntos como separadores de miles: 1.000.000 -> 1000000
        cleaned.count { it == '.' } > 1 -> cleaned.replace(".", "").replace(",", ".")
        // Formato paraguayo con un solo punto y exactamente 3 dígitos después: 10.000, 250.000
        Regex("^\\d+\\.\\d{3}$").matches(cleaned) -> cleaned.replace(".", "")
        // Formato con comas de miles y 3 dígitos: 10,000
        cleaned.count { it == ',' } > 1 -> cleaned.replace(",", "").replace(".", "")
        Regex("^\\d+,\\d{3}$").matches(cleaned) -> cleaned.replace(",", "")
        else -> cleaned.replace(",", ".")
    }
    val parsed = normalized.toDoubleOrNull() ?: return 0.0
    return if (parsed <= 0.0) 0.0 else parsed.roundToLong().toDouble()
}

data class LegacyCurrencyCandidate(
    val entityType: String,
    val id: String,
    val name: String,
    val currentAmount: Double,
    val reason: String
)

enum class CurrencyMigrationFactorOption(
    val label: String,
    val factor: Double
) {
    FACTOR_1000("Multiplicar × 1.000", 1000.0),
    FACTOR_7000("Multiplicar × 7.000", 7000.0),
    FACTOR_7500("Multiplicar × 7.500", 7500.0),
    FACTOR_8000("Multiplicar × 8.000", 8000.0)
}

/**
 * Detecta registros guardados previamente que contengan centavos decimales o montos
 * sospechosamente pequeños (ej. < 100) para ofrecer una revisión manual explícita sin
 * alterar montos silenciosamente.
 */
fun detectLegacyCurrencyCandidates(
    products: List<Product>,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    transactions: List<StoreTransaction>
): List<LegacyCurrencyCandidate> {
    val candidates = mutableListOf<LegacyCurrencyCandidate>()

    fun hasFraction(v: Double): Boolean = v > 0.0 && abs(v - v.roundToLong().toDouble()) > 0.001
    fun isLegacyLike(v: Double): Boolean = hasFraction(v) || (v > 0.0 && v < 100.0)

    products.forEach { p ->
        when {
            isLegacyLike(p.salePrice) -> candidates += LegacyCurrencyCandidate(
                entityType = "Producto",
                id = p.id,
                name = p.name,
                currentAmount = p.salePrice,
                reason = "Precio de venta (${p.salePrice}) con formato anterior"
            )
            isLegacyLike(p.costPrice) -> candidates += LegacyCurrencyCandidate(
                entityType = "Producto",
                id = p.id,
                name = p.name,
                currentAmount = p.costPrice,
                reason = "Costo (${p.costPrice}) con formato anterior"
            )
        }
    }

    customers.forEach { c ->
        if (isLegacyLike(c.totalDebt)) {
            candidates += LegacyCurrencyCandidate(
                entityType = "Cliente (Fiado)",
                id = c.id,
                name = c.name,
                currentAmount = c.totalDebt,
                reason = "Saldo (${c.totalDebt}) con formato anterior"
            )
        }
    }

    suppliers.forEach { s ->
        if (isLegacyLike(s.totalDebt)) {
            candidates += LegacyCurrencyCandidate(
                entityType = "Proveedor",
                id = s.id,
                name = s.name,
                currentAmount = s.totalDebt,
                reason = "Saldo por pagar (${s.totalDebt}) con formato anterior"
            )
        }
    }

    transactions.take(50).forEach { tx ->
        if (hasFraction(tx.totalAmount) || (tx.totalAmount > 0.0 && tx.totalAmount < 100.0)) {
            candidates += LegacyCurrencyCandidate(
                entityType = tx.typeEnum.label,
                id = tx.id,
                name = tx.description.ifBlank { tx.typeEnum.label },
                currentAmount = tx.totalAmount,
                reason = "Movimiento (${tx.totalAmount}) con formato anterior"
            )
        }
    }

    return candidates
}
