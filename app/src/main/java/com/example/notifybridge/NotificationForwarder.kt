package com.example.notifybridge

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class NotificationForwarder : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val token = getSharedPreferences("notifybridge", MODE_PRIVATE).getString("deviceToken", null) ?: return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        // Skip empty notifications. Add an explicit package allowlist/denylist before production use.
        if (title.isBlank() && text.isBlank()) return
        val appName = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) { sbn.packageName }
        val payload = JSONObject()
            .put("appName", appName)
            .put("packageName", sbn.packageName)
            .put("title", title)
            .put("text", text)
            .put("postedAt", sbn.postTime)
        thread {
            try {
                val conn = URL(ApiConfig.BASE_URL + "api/notifications").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"; conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.connectTimeout = 10000; conn.readTimeout = 10000
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                conn.inputStream.close(); conn.disconnect()
            } catch (e: Exception) { Log.e("NotifyBridge", "Forward failed", e) }
        }
    }
}