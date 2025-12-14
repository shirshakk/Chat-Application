package com.example.chatapplication.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

object CameraHelper {

    /**
     * Creates a temporary file for camera image capture
     */
    fun createImageFile(context: Context): File {
        val timestamp = System.currentTimeMillis()
        val storageDir = context.cacheDir
        return File.createTempFile(
            "JPEG_${timestamp}_",
            ".jpg",
            storageDir
        )
    }

    /**
     * Converts image URI to base64 string with compression and resizing
     * @param context Application context
     * @param imageUri URI of the image
     * @param maxWidth Maximum width for resizing (default 800px)
     * @param quality JPEG compression quality (0-100, default 70)
     * @return Base64 encoded string of the image
     */
    fun convertImageToBase64(
        context: Context,
        imageUri: Uri,
        maxWidth: Int = 800,
        quality: Int = 70
    ): String? {
        return try {
            // Decode image from URI
            val inputStream = context.contentResolver.openInputStream(imageUri)
            var bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            // Fix orientation based on EXIF data
            bitmap = fixImageOrientation(context, imageUri, bitmap)

            // Resize image if needed
            bitmap = resizeImage(bitmap, maxWidth)

            // Compress to JPEG and convert to base64
            val byteArrayOutputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, byteArrayOutputStream)
            val byteArray = byteArrayOutputStream.toByteArray()

            Base64.encodeToString(byteArray, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Converts File to base64 string with compression and resizing
     */
    fun convertFileToBase64(
        file: File,
        maxWidth: Int = 800,
        quality: Int = 70
    ): String? {
        return try {
            var bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap == null) return null

            // Fix orientation based on EXIF data
            bitmap = fixImageOrientation(file, bitmap)

            // Resize image if needed
            bitmap = resizeImage(bitmap, maxWidth)

            // Compress to JPEG and convert to base64
            val byteArrayOutputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, byteArrayOutputStream)
            val byteArray = byteArrayOutputStream.toByteArray()

            Base64.encodeToString(byteArray, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Decodes base64 string to Bitmap
     */
    fun decodeBase64ToBitmap(base64String: String): Bitmap? {
        return try {
            val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Resizes bitmap to fit within maxWidth while maintaining aspect ratio
     */
    private fun resizeImage(bitmap: Bitmap, maxWidth: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxWidth) {
            return bitmap
        }

        val ratio = width.toFloat() / height.toFloat()
        val newWidth = maxWidth
        val newHeight = (newWidth / ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Fixes image orientation based on EXIF data for URI
     */
    private fun fixImageOrientation(context: Context, imageUri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val exif = inputStream?.let { ExifInterface(it) }
            inputStream?.close()

            val orientation = exif?.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            ) ?: ExifInterface.ORIENTATION_UNDEFINED

            rotateImageIfRequired(bitmap, orientation)
        } catch (e: IOException) {
            bitmap
        }
    }

    /**
     * Fixes image orientation based on EXIF data for File
     */
    private fun fixImageOrientation(file: File, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(file.absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )

            rotateImageIfRequired(bitmap, orientation)
        } catch (e: IOException) {
            bitmap
        }
    }

    /**
     * Rotates bitmap based on orientation value
     */
    private fun rotateImageIfRequired(bitmap: Bitmap, orientation: Int): Bitmap {
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            else -> bitmap
        }
    }

    /**
     * Rotates bitmap by specified degrees
     */
    private fun rotateImage(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
