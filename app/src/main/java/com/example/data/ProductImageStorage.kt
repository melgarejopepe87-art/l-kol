package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

object ProductImageStorage {
    private const val DIR_NAME = "product_images"
    internal const val MAX_WIDTH_PX = 1024
    internal const val JPEG_QUALITY = 85

    fun imagesDirectory(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun isLocalAppImageUri(imageUrl: String?): Boolean {
        val clean = imageUrl?.trim() ?: return false
        return clean.startsWith("file://", ignoreCase = true) && clean.contains("/$DIR_NAME/")
    }

    fun isTemporaryOrLocalUri(imageUrl: String?): Boolean {
        val clean = imageUrl?.trim() ?: return false
        if (clean.isEmpty()) return false
        return clean.startsWith("content://", ignoreCase = true) ||
            clean.startsWith("file://", ignoreCase = true)
    }

    fun localFileFromUri(imageUrl: String?): File? {
        val clean = imageUrl?.trim() ?: return null
        if (!clean.startsWith("file://", ignoreCase = true)) return null
        val path = runCatching { Uri.parse(clean).path }.getOrNull() ?: return null
        return File(path)
    }

    fun persistPickedImage(context: Context, sourceUri: Uri): String? {
        if (isLocalAppImageUri(sourceUri.toString())) {
            val existing = localFileFromUri(sourceUri.toString())
            if (existing != null && existing.exists() && existing.length() > 0L) {
                return Uri.fromFile(existing).toString()
            }
        }
        return runCatching {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return null
            if (rawBytes.isEmpty()) return null
            persistEncodedBytes(context, rawBytes)
        }.getOrNull()
    }

    fun persistCameraFile(context: Context, sourceFile: File): String? {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
        return runCatching {
            val rawBytes = sourceFile.readBytes()
            val saved = persistEncodedBytes(context, rawBytes)
            if (saved != null) {
                runCatching { sourceFile.delete() }
            }
            saved
        }.getOrNull()
    }

    suspend fun uploadProductImage(
        localFileUri: String,
        productId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanId = productId.trim()
        if (cleanId.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("ID de producto inválido para subir la imagen."))
        }
        val localFile = localFileFromUri(localFileUri)
            ?.takeIf { it.exists() && it.length() > 0L }
            ?: return@withContext Result.failure(IllegalStateException("No se encontró el archivo local de la imagen."))
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(
                IllegalStateException("Iniciá sesión con Google en Configuración para subir imágenes a la nube.")
            )
        return@withContext try {
            val storageRef = FirebaseStorage.getInstance()
                .reference
                .child("users/$uid/products/$cleanId.jpg")
            val metadata = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .build()
            storageRef.putFile(Uri.fromFile(localFile), metadata).awaitStorageTask()
            val downloadUrl = storageRef.downloadUrl.awaitStorageTask().toString().trim()
            if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
                Result.failure(IllegalStateException("Firebase Storage devolvió una URL inválida."))
            } else {
                Result.success(downloadUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            val detail = when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHENTICATED,
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Sin permiso en Firebase Storage (users/$uid/products/$cleanId.jpg)."
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND,
                StorageException.ERROR_OBJECT_NOT_FOUND ->
                    "Firebase Storage no está activado o configurado en el proyecto."
                else -> e.localizedMessage ?: "No se pudo subir la imagen a Firebase Storage."
            }
            Result.failure(IllegalStateException(detail, e))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "No se pudo subir la imagen a la nube. Verificá tu conexión.",
                    e
                )
            )
        }
    }

    internal fun persistEncodedBytes(context: Context, rawBytes: ByteArray): String? {
        if (rawBytes.isEmpty()) return null
        val dir = imagesDirectory(context)
        val destFile = File(dir, "prod_${UUID.randomUUID()}.jpg")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            // Non-bitmap or test stub payload: preserve raw bytes cleanly on internal disk
            FileOutputStream(destFile).use { out ->
                out.write(rawBytes)
            }
            return Uri.fromFile(destFile).toString()
        }

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_WIDTH_PX)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return run {
                FileOutputStream(destFile).use { out -> out.write(rawBytes) }
                Uri.fromFile(destFile).toString()
            }

        try {
            val orientation = runCatching {
                ExifInterface(ByteArrayInputStream(rawBytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val rotated = applyExifOrientation(bitmap, orientation)
            if (rotated !== bitmap) {
                bitmap.recycle()
                bitmap = rotated
            }

            val scaled = downscaleToMaxWidthIfNeeded(bitmap, MAX_WIDTH_PX)
            if (scaled !== bitmap) {
                bitmap.recycle()
                bitmap = scaled
            }

            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.flush()
            }
            return Uri.fromFile(destFile).toString()
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxWidth: Int): Int {
        var inSampleSize = 1
        var curW = width
        var curH = height
        // Keep both sides >= maxWidth before EXIF rotation so rotated portrait photos stay crisp up to 1024px wide.
        while (curW / 2 >= maxWidth && curH / 2 >= maxWidth) {
            inSampleSize *= 2
            curW /= 2
            curH /= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun downscaleToMaxWidthIfNeeded(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth || bitmap.width <= 0) return bitmap
        val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
        val targetW = maxWidth
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private suspend fun <T> Task<T>.awaitStorageTask(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { exception ->
                if (cont.isActive) cont.resumeWithException(exception)
            }
            addOnCanceledListener {
                cont.cancel()
            }
        }
}
