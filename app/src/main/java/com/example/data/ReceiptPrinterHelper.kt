package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.nio.charset.Charset
import java.util.UUID

data class PairedPrinterInfo(
    val name: String,
    val address: String
)

object ReceiptPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): Result<List<PairedPrinterInfo>> {
        if (!hasBluetoothConnectPermission(context)) {
            return Result.failure(SecurityException("Se requiere permiso de Bluetooth para ver impresoras vinculadas."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = manager?.adapter
        if (adapter == null) {
            return Result.failure(IllegalStateException("Este dispositivo no tiene Bluetooth disponible."))
        }
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Activa el Bluetooth del teléfono para conectar la impresora."))
        }
        val paired = adapter.bondedDevices
            ?.map { device: BluetoothDevice ->
                PairedPrinterInfo(
                    name = device.name?.takeIf { it.isNotBlank() } ?: "Impresora (${device.address})",
                    address = device.address
                )
            }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
        return Result.success(paired)
    }

    @SuppressLint("MissingPermission")
    suspend fun printEscPosReceipt(
        context: Context,
        printerAddress: String,
        receiptText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasBluetoothConnectPermission(context)) {
            return@withContext Result.failure(SecurityException("Permiso de Bluetooth no concedido."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth no disponible."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Activa el Bluetooth antes de imprimir."))
        }
        val device = try {
            adapter.getRemoteDevice(printerAddress)
        } catch (_: IllegalArgumentException) {
            return@withContext Result.failure(IllegalArgumentException("Dirección de impresora inválida."))
        }

        val socket = try {
            device.createRfcommSocketToServiceRecord(SPP_UUID)
        } catch (e: IOException) {
            return@withContext Result.failure(IOException("No se pudo abrir conexión con la impresora: ${e.message}"))
        }

        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            coroutineScope {
                val connectDeferred = async(Dispatchers.IO) { socket.connect() }
                try {
                    withTimeout(8_000L) {
                        connectDeferred.await()
                    }
                } catch (t: TimeoutCancellationException) {
                    runCatching { socket.close() }
                    connectDeferred.cancel()
                    throw IOException(
                        "Tiempo de espera agotado al conectar con la impresora Bluetooth.",
                        t
                    )
                }
            }
            val out = socket.outputStream
            out.write(buildEscPosBytes(receiptText))
            out.flush()
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(IOException("No se pudo imprimir. Verifica que la impresora térmica esté encendida (${e.localizedMessage})."))
        } finally {
            try {
                socket.close()
            } catch (_: IOException) {
            }
        }
    }

    fun buildEscPosBytes(receiptText: String): ByteArray {
        val buffer = java.io.ByteArrayOutputStream()
        // ESC @ Initialize printer
        buffer.write(byteArrayOf(0x1B, 0x40))
        // ESC t 0 (PC437/ASCII safe compatibility mode)
        buffer.write(byteArrayOf(0x1B, 0x74, 0x00))

        val charset = Charset.forName("ISO-8859-1")
        val lines = receiptText.lines()
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            val isEmphasis = trimmed.startsWith("TOTAL:") ||
                trimmed.contains("VENTA ANULADA") ||
                trimmed.startsWith("Ticket:")
            val isHeaderBanner = trimmed.isNotEmpty() &&
                rawLine.startsWith("  ") &&
                trimmed == trimmed.uppercase(java.util.Locale.getDefault()) &&
                !trimmed.startsWith("=") &&
                !trimmed.startsWith("-")

            if (isEmphasis || isHeaderBanner) {
                // ESC E 1 (Bold ON)
                buffer.write(byteArrayOf(0x1B, 0x45, 0x01))
            }
            val cleanLine = normalizeForThermalPrinter(rawLine)
            buffer.write(cleanLine.toByteArray(charset))
            buffer.write(0x0A)
            if (isEmphasis || isHeaderBanner) {
                // ESC E 0 (Bold OFF)
                buffer.write(byteArrayOf(0x1B, 0x45, 0x00))
            }
        }
        // Feed lines + partial paper cut command (GS V A 16)
        buffer.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A))
        buffer.write(byteArrayOf(0x1D, 0x56, 0x41, 0x10))
        return buffer.toByteArray()
    }

    fun normalizeForThermalPrinter(text: String): String {
        return text
            .replace("Ñ", "N")
            .replace("ñ", "n")
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
            .replace("Á", "A")
            .replace("É", "E")
            .replace("Í", "I")
            .replace("Ó", "O")
            .replace("Ú", "U")
            .replace("ü", "u")
            .replace("Ü", "U")
            .replace("¡", "!")
            .replace("¿", "?")
            .replace("·", "-")
            .replace("—", "-")
            .replace("₲", "Gs.")
    }
}
