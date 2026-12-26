package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TelegramBotService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
) {
    private fun sanitizeToken(token: String): String = token.trim()
    private fun sanitizeChatId(chatId: String): String = chatId.trim()

    suspend fun testBotConnection(botToken: String, chatId: String): Result<String> = withContext(Dispatchers.IO) {
        val token = sanitizeToken(botToken)
        val targetChat = sanitizeChatId(chatId)
        if (token.isBlank() || targetChat.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Bot token and chat ID are required"))
        }
        try {
            val meReq = Request.Builder()
                .url("https://api.telegram.org/bot$token/getMe")
                .get()
                .build()
            val meBody = client.newCall(meReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Telegram error (${resp.code}): $text"))
                }
                text
            }
            val botUsername = JSONObject(meBody).optJSONObject("result")?.optString("username").orEmpty()

            val msgResult = sendTextMessage(
                botToken = token,
                chatId = targetChat,
                text = "Eidgah Blood Bank Telegram Bot connected successfully! (@$botUsername)",
            )
            if (msgResult.isFailure) return@withContext msgResult
            Result.success("Connected to @$botUsername")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendTextMessage(botToken: String, chatId: String, text: String): Result<String> = withContext(Dispatchers.IO) {
        val token = sanitizeToken(botToken)
        val targetChat = sanitizeChatId(chatId)
        try {
            val payload = JSONObject().apply {
                put("chat_id", targetChat)
                put("text", text)
            }.toString()
            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$token/sendMessage")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Result.failure(IllegalStateException("Telegram sendMessage failed (${resp.code}): $respText"))
                } else {
                    Result.success("Sent")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendVerificationBundle(
        botToken: String,
        chatId: String,
        doc: VerificationDoc,
    ): Result<String> = withContext(Dispatchers.IO) {
        val token = sanitizeToken(botToken)
        val targetChat = sanitizeChatId(chatId)
        if (token.isBlank() || targetChat.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Telegram bot is not configured yet"))
        }
        val summary = buildString {
            appendLine("🩸 Eidgah Blood Bank — New Donor Verification")
            appendLine("Name: ${doc.fullName}")
            appendLine("Blood Group: ${doc.bloodGroup}")
            appendLine("Phone: ${doc.phone}")
            appendLine("Email: ${doc.email}")
            appendLine("Location: ${doc.upazila}, ${doc.district}, ${doc.division}")
            appendLine("UID: ${doc.userId}")
        }
        val textRes = sendTextMessage(token, targetChat, summary)
        if (textRes.isFailure) return@withContext textRes

        val photos = listOf(
            "live_selfie.jpg" to ("Live Selfie — ${doc.fullName}" to doc.selfieBase64),
            "nid_front.jpg" to ("NID Front — ${doc.fullName}" to doc.nidFrontBase64),
            "nid_back.jpg" to ("NID Back — ${doc.fullName}" to doc.nidBackBase64),
        )
        var sentCount = 0
        for ((filename, pair) in photos) {
            val (caption, base64) = pair
            val bytes = DeviceAndImageUtils.decodeBase64Bytes(base64) ?: continue
            val res = sendPhotoBytes(token, targetChat, filename, bytes, caption)
            if (res.isFailure) return@withContext Result.failure(
                res.exceptionOrNull() ?: IllegalStateException("sendPhoto failed")
            )
            sentCount++
        }
        Result.success("Sent summary + $sentCount verification photo(s) to Telegram")
    }

    private fun sendPhotoBytes(
        token: String,
        chatId: String,
        filename: String,
        bytes: ByteArray,
        caption: String,
    ): Result<Unit> {
        return try {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId)
                .addFormDataPart("caption", caption)
                .addFormDataPart(
                    "photo",
                    filename,
                    bytes.toRequestBody("image/jpeg".toMediaType()),
                )
                .build()
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$token/sendPhoto")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Result.failure(IllegalStateException("sendPhoto failed (${resp.code})"))
                } else {
                    Result.success(Unit)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
