package com.advancegaming.app.data.auth

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrevoEmailService @Inject constructor() {

    private val firestore get() = FirebaseFirestore.getInstance()

    companion object {
        const val DEFAULT_BREVO_API_KEY = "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"
        const val DEFAULT_SENDER_EMAIL = "mr.ariyanahmad@gmail.com"
        const val DEFAULT_SENDER_NAME = "Advance Gaming"
    }

    suspend fun sendOtpEmail(recipientEmail: String, recipientName: String, otpCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            // Firestore থেকে Brevo API Key ও Sender Email ডাইনামিকালি লোড (ফলব্যাক হিসেবে ডিফল্ট কী)
            val configDoc = runCatching {
                firestore.collection("adminSettings").document("appConfig").get().await()
            }.getOrNull()

            val apiKey = configDoc?.getString("brevoApiKey")?.trim()?.ifBlank { DEFAULT_BREVO_API_KEY } ?: DEFAULT_BREVO_API_KEY
            val senderEmail = configDoc?.getString("brevoSenderEmail")?.trim()?.ifBlank { DEFAULT_SENDER_EMAIL } ?: DEFAULT_SENDER_EMAIL
            val senderName = configDoc?.getString("brevoSenderName")?.trim()?.ifBlank { DEFAULT_SENDER_NAME } ?: DEFAULT_SENDER_NAME
            val customLogoUrl = configDoc?.getString("appLogoUrl")?.trim().orEmpty()

            if (apiKey.isBlank()) {
                Log.w("BrevoEmailService", "Brevo API Key not configured in adminSettings/appConfig")
                throw IllegalStateException("ইমেইল সার্ভিস কনফিগার করা নেই। অ্যাডমিনের সাথে যোগাযোগ করুন।")
            }

            // ওটিপি কোড অবশ্যই পিওর ইংরেজি ডিজিটে (0-9) নিশ্চিত করা
            val englishOtp = otpCode.map { char ->
                when (char) {
                    in '০'..'৯' -> '0' + (char - '০')
                    else -> char
                }
            }.joinToString("")

            val logoHtml = if (customLogoUrl.isNotBlank()) {
                """<img src="$customLogoUrl" alt="Advance Gaming" style="width: 72px; height: 72px; border-radius: 50%; object-fit: cover; margin-bottom: 12px; box-shadow: 0 4px 14px rgba(37,99,235,0.3);" />"""
            } else {
                """
                <div style="display: inline-block; width: 68px; height: 68px; border-radius: 50%; background: linear-gradient(135deg, #1e3a8a, #2563eb); line-height: 68px; text-align: center; color: #ffffff; font-size: 26px; font-weight: 900; letter-spacing: 1px; margin-bottom: 12px; box-shadow: 0 4px 14px rgba(37,99,235,0.35);">
                    AG
                </div>
                """.trimIndent()
            }

            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="utf-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <style>
                        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f1f5f9; margin: 0; padding: 24px 12px; color: #1e293b; }
                        .container { max-width: 500px; margin: 0 auto; background: #ffffff; border-radius: 20px; padding: 32px 24px; border: 1px solid #e2e8f0; box-shadow: 0 10px 25px -5px rgba(0,0,0,0.06); text-align: center; }
                        .brand { font-size: 24px; font-weight: 800; color: #0f172a; margin-bottom: 4px; }
                        .subtitle { font-size: 14px; font-weight: 600; color: #64748b; margin-bottom: 24px; }
                        .card-content { background: #f8fafc; border-radius: 14px; padding: 22px 18px; margin: 20px 0; border: 1px solid #e2e8f0; text-align: left; }
                        .greeting { font-size: 15px; font-weight: 600; color: #334155; margin-bottom: 8px; }
                        .desc { font-size: 14px; color: #64748b; line-height: 1.6; margin: 0 0 16px 0; }
                        .otp-box { background: #eff6ff; border: 2px dashed #3b82f6; border-radius: 12px; padding: 18px; text-align: center; margin: 20px 0; }
                        .otp-code { font-size: 38px; font-weight: 900; color: #1d4ed8; letter-spacing: 8px; font-family: 'Courier New', Courier, monospace; margin-bottom: 12px; user-select: all; -webkit-user-select: all; }
                        .copy-pill { display: inline-block; padding: 8px 20px; background-color: #2563eb; color: #ffffff !important; border-radius: 30px; font-size: 13px; font-weight: 700; text-decoration: none; box-shadow: 0 2px 6px rgba(37,99,235,0.3); }
                        .warning { font-size: 13px; color: #dc2626; margin-top: 16px; line-height: 1.5; }
                        .footer { margin-top: 28px; text-align: center; font-size: 12px; color: #94a3b8; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        $logoHtml
                        <div class="brand">Advance Gaming</div>
                        <div class="subtitle">পাসওয়ার্ড রিসেট ভেরিফিকেশন কোড</div>
                        
                        <div class="card-content">
                            <div class="greeting">প্রিয় $recipientName,</div>
                            <div class="desc">আপনার Advance Gaming অ্যাকাউন্টের পাসওয়ার্ড রিসেট করার জন্য একটি অনুরোধ পাওয়া গেছে। আপনার ৬ ডিজিটের গোপন ওটিপি (OTP) কোডটি নিচে দেওয়া হলো:</div>
                            
                            <div class="otp-box">
                                <div class="otp-code">$englishOtp</div>
                                <div>
                                    <span class="copy-pill">📋 Copy Code: $englishOtp</span>
                                </div>
                            </div>
                            
                            <div class="warning">
                                ⏳ এই কোডটি আগামী <strong>৫ মিনিট</strong> কার্যকর থাকবে। আপনার ওটিপি কোডটি কারো সাথে শেয়ার করবেন না। আপনি যদি এই অনুরোধ না করে থাকেন, তবে এই ইমেইলটি এড়িয়ে চলুন।
                            </div>
                        </div>
                        
                        <div class="footer">
                            &copy; 2026 Advance Gaming Platform. All rights reserved.
                        </div>
                    </div>
                </body>
                </html>
            """.trimIndent()

            val payload = JSONObject().apply {
                put("sender", JSONObject().apply {
                    put("name", senderName)
                    put("email", senderEmail)
                })
                put("to", JSONArray().apply {
                    put(JSONObject().apply {
                        put("email", recipientEmail)
                        put("name", recipientName.ifBlank { "Player" })
                    })
                })
                put("subject", "Advance Gaming - পাসওয়ার্ড রিসেট কোড: $englishOtp")
                put("htmlContent", html)
            }

            val url = URL("https://api.brevo.com/v3/smtp/email")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("accept", "application/json")
            conn.setRequestProperty("api-key", apiKey)
            conn.setRequestProperty("content-type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 15000

            OutputStreamWriter(conn.outputStream).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                Log.d("BrevoEmailService", "OTP email sent successfully to $recipientEmail")
                Unit
            } else {
                val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                Log.e("BrevoEmailService", "Brevo API Error ($responseCode): $errorBody")
                throw IllegalStateException("ইমেইল পাঠাতে ব্যর্থ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।")
            }
        }
    }
}
