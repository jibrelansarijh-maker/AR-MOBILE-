package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.model.ShopConstants
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object ShopUtils {
    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }
    }

    fun formatInr(amount: Double): String {
        return inrFormat.format(amount.toLong())
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(date)
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun buildProductWhatsAppMessage(
        productName: String,
        price: Double,
        quantity: Int
    ): String {
        return "Hello ${ShopConstants.BUSINESS_NAME},\n" +
            "I want to enquire about:\n" +
            "• Product: $productName\n" +
            "• Price: ${formatInr(price)}\n" +
            "• Quantity: $quantity\n" +
            "Please share availability and best offer."
    }

    fun buildRepairWhatsAppMessage(
        serviceName: String,
        price: Double
    ): String {
        return "Hello ${ShopConstants.BUSINESS_NAME},\n" +
            "I need mobile repair service:\n" +
            "• Service: $serviceName\n" +
            "• Listed Price: ${formatInr(price)}\n" +
            "Please let me know available slots."
    }

    fun openWhatsApp(context: Context, message: String) {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/${ShopConstants.WHATSAPP_NUMBER}?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openDialer(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${ShopConstants.PHONE_RAW}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openShopLocationInMaps(context: Context) {
        val encodedAddress = URLEncoder.encode(
            "${ShopConstants.BUSINESS_NAME}, ${ShopConstants.ADDRESS}",
            "UTF-8"
        )
        val uri = Uri.parse("geo:0,0?q=$encodedAddress")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun encodeImageUriToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to read selected image")
                val original = inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: error("Unsupported image format")

                val maxDim = 360
                val scale = if (max(original.width, original.height) > maxDim) {
                    maxDim.toFloat() / max(original.width, original.height).toFloat()
                } else {
                    1f
                }
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(original, targetW, targetH, true)
                } else {
                    original
                }

                val out = ByteArrayOutputStream()
                var quality = 78
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 75_000 && quality > 40) {
                    out.reset()
                    quality -= 12
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (scaled !== original) scaled.recycle()
                original.recycle()
                "data:image/jpeg;base64,$base64"
            }
        }
}
