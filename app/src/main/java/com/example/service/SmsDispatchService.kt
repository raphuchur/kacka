package com.example.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmsRecipient(
    val displayName: String,
    val phoneNumber: String
)

data class SmsDispatchResult(
    val sentCount: Int,
    val failedRecipients: List<SmsRecipient>,
    val errorDetail: String? = null
)

class SmsDispatchService(private val context: Context) {

    fun hasSendSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun sendDirectSms(
        recipients: List<SmsRecipient>,
        messageBody: String
    ): SmsDispatchResult = withContext(Dispatchers.IO) {
        if (!hasSendSmsPermission()) {
            return@withContext SmsDispatchResult(
                sentCount = 0,
                failedRecipients = recipients,
                errorDetail = "SMS-Berechtigung fehlt."
            )
        }

        val smsManager = resolveSmsManager()
            ?: return@withContext SmsDispatchResult(
                sentCount = 0,
                failedRecipients = recipients,
                errorDetail = "Kein SMS-Dienst auf diesem Gerät verfügbar."
            )

        var sentCount = 0
        val failed = mutableListOf<SmsRecipient>()
        var lastError: String? = null

        for (recipient in recipients) {
            val sanitizedPhone = recipient.phoneNumber.trim()
            if (sanitizedPhone.isBlank()) {
                failed.add(recipient)
                continue
            }
            try {
                val parts = smsManager.divideMessage(messageBody)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(
                        sanitizedPhone,
                        null,
                        parts,
                        null,
                        null
                    )
                } else {
                    smsManager.sendTextMessage(
                        sanitizedPhone,
                        null,
                        messageBody,
                        null,
                        null
                    )
                }
                sentCount++
            } catch (ex: Exception) {
                failed.add(recipient)
                lastError = ex.localizedMessage ?: "SMS-Versand fehlgeschlagen"
            }
        }

        if (sentCount > 0) {
            triggerSuccessHaptic()
        }

        SmsDispatchResult(
            sentCount = sentCount,
            failedRecipients = failed,
            errorDetail = lastError
        )
    }

    fun openSmsAppFallback(
        recipients: List<SmsRecipient>,
        messageBody: String
    ): Boolean {
        if (recipients.isEmpty()) return false
        val numbers = recipients.mapNotNull { it.phoneNumber.trim().takeIf(String::isNotBlank) }
            .joinToString(";")
        if (numbers.isBlank()) return false

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(numbers, ";+")}")
            putExtra("sms_body", messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openMapsUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun resolveSmsManager(): SmsManager? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
        }.getOrNull()
    }

    private fun triggerSuccessHaptic() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(70L)
                }
            }
        }
    }

    companion object {
        private val PLACEHOLDER_REGEX = Regex("\\{(standort|location)\\}", RegexOption.IGNORE_CASE)

        fun buildMessageBody(template: String, mapsUrl: String?): String {
            val trimmed = template.trim()
            return if (mapsUrl != null) {
                if (PLACEHOLDER_REGEX.containsMatchIn(trimmed)) {
                    trimmed.replace(PLACEHOLDER_REGEX, mapsUrl)
                } else {
                    "$trimmed\n$mapsUrl"
                }
            } else {
                trimmed
                    .replace(PLACEHOLDER_REGEX, "")
                    .replace(Regex("\\s{2,}"), " ")
                    .trimEnd(':', '-', ' ')
                    .trim()
            }
        }
    }
}
