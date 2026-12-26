package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object DeviceAndImageUtils {
    private const val MAX_IMAGE_DIM = 600
    private const val MAX_BASE64_BYTES = 180_000

    /**
     * Privacy-safe SHA-256 hashed Android ID for device blocking/unblocking without privileged permissions.
     */
    @SuppressLint("HardwareIds")
    fun computeDeviceHash(context: Context): String {
        val raw = Settings.Secure.getString(
            context.applicationContext.contentResolver,
            Settings.Secure.ANDROID_ID,
        ).orEmpty().ifBlank { "unknown-device" }
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null
            compressBitmapToBase64(rawBitmap)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun compressBitmapToBase64(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val scaled = scaleDownIfNeeded(bitmap, MAX_IMAGE_DIM)
        var quality = 76
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_BASE64_BYTES && quality >= 30)
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = if (base64.contains(",")) base64.substringAfter(",") else base64
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Bytes(base64: String): ByteArray? {
        if (base64.isBlank()) return null
        return try {
            val clean = if (base64.contains(",")) base64.substringAfter(",") else base64
            Base64.decode(clean, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / largest.toFloat()
        val w = max(1, (bitmap.width * scale).toInt())
        val h = max(1, (bitmap.height * scale).toInt())
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (max(width, height) / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    /**
     * Checks if donor's blue tick is currently active based on last donation and admin-configured expiry days.
     */
    fun isBlueTickActive(lastDonationEpochMs: Long, durationDays: Int, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastDonationEpochMs <= 0L || durationDays <= 0) return false
        val elapsedMs = nowMs - lastDonationEpochMs
        if (elapsedMs < 0L) return false
        val maxMs = durationDays.toLong() * 86_400_000L
        return elapsedMs < maxMs
    }

    fun blueTickDaysRemaining(lastDonationEpochMs: Long, durationDays: Int, nowMs: Long = System.currentTimeMillis()): Int {
        if (!isBlueTickActive(lastDonationEpochMs, durationDays, nowMs)) return 0
        val elapsedMs = nowMs - lastDonationEpochMs
        val maxMs = durationDays.toLong() * 86_400_000L
        val remainingMs = max(0L, maxMs - elapsedMs)
        return ((remainingMs + 86_399_999L) / 86_400_000L).toInt()
    }

    fun daysSinceDonation(lastDonationEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (lastDonationEpochMs <= 0L) return Int.MAX_VALUE
        val elapsedMs = max(0L, nowMs - lastDonationEpochMs)
        return (elapsedMs / 86_400_000L).toInt()
    }

    fun isEligibleToDonate(lastDonationEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastDonationEpochMs <= 0L) return true
        return daysSinceDonation(lastDonationEpochMs, nowMs) >= 90
    }

    fun formatLiveElapsed(lastDonationEpochMs: Long, strings: AppStrings, language: AppLanguage, nowMs: Long = System.currentTimeMillis()): String {
        if (lastDonationEpochMs <= 0L) return strings.neverDonated
        val elapsedMs = max(0L, nowMs - lastDonationEpochMs)
        val totalMinutes = elapsedMs / 60_000L
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes / 60L) % 24L
        val minutes = totalMinutes % 60L
        val dStr = localizeDigits(days.toString(), language)
        val hStr = localizeDigits(hours.toString(), language)
        val mStr = localizeDigits(minutes.toString(), language)
        return when {
            days > 0 -> "$dStr ${strings.daysWord} $hStr ${strings.hoursWord} ${strings.agoWord}"
            hours > 0 -> "$hStr ${strings.hoursWord} $mStr ${strings.minutesWord} ${strings.agoWord}"
            else -> "$mStr ${strings.minutesWord} ${strings.agoWord}"
        }
    }

    fun formatDate(epochMs: Long, language: AppLanguage): String {
        if (epochMs <= 0L) return "—"
        val pattern = "dd MMM yyyy"
        val formatted = SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(epochMs))
        return localizeDigits(formatted, language)
    }

    fun formatRelativeTimestamp(timestampMs: Long, language: AppLanguage, strings: AppStrings): String {
        val diff = max(0L, System.currentTimeMillis() - timestampMs)
        val mins = diff / 60_000L
        val hours = mins / 60L
        val days = hours / 24L
        return when {
            days > 0 -> "${localizeDigits(days.toString(), language)} ${strings.daysWord} ${strings.agoWord}"
            hours > 0 -> "${localizeDigits(hours.toString(), language)} ${strings.hoursWord} ${strings.agoWord}"
            mins > 0 -> "${localizeDigits(mins.toString(), language)} ${strings.minutesWord} ${strings.agoWord}"
            else -> if (language == AppLanguage.BN) "এইমাত্র" else "Just now"
        }
    }

    fun localizeDigits(input: String, language: AppLanguage): String {
        if (language == AppLanguage.EN) return input
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(bnDigits[ch - '0']) else append(ch)
            }
        }
    }

    fun durationToDays(value: Int, unit: String): Int {
        val safe = max(1, min(3650, value))
        return when (unit) {
            "months" -> min(3650, safe * 30)
            "years" -> min(3650, safe * 365)
            else -> safe
        }
    }

    /**
     * Uses FusedLocationProviderClient + Geocoder to auto-detect Division, District, and Upazila.
     */
    @SuppressLint("MissingPermission")
    suspend fun detectBangladeshLocation(context: Context): Result<Triple<String, String, String>> = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val client = LocationServices.getFusedLocationProviderClient(appCtx)
            val location = try {
                val cts = CancellationTokenSource()
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).awaitResult()
            } catch (_: Exception) {
                null
            } ?: client.lastLocation.awaitResult()
                ?: return@withContext Result.failure(IllegalStateException("Location unavailable"))

            val geocoder = Geocoder(appCtx, Locale.ENGLISH)
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(location.latitude, location.longitude, 1) { list ->
                        cont.resume(list.firstOrNull()) { _, _, _ -> }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            } ?: return@withContext Result.failure(IllegalStateException("Could not resolve address"))

            Result.success(
                BangladeshLocations.matchGeocodedAddress(
                    rawAdmin = address.adminArea,
                    rawSubAdmin = address.subAdminArea,
                    rawLocality = listOfNotNull(address.locality, address.subLocality, address.thoroughfare).joinToString(" "),
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
