package com.example.notifybridge

import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("notifybridge", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,48,32,24) }
        val heading = TextView(this).apply { text = "NotifyBridge — Pair your phone"; textSize = 22f }
        val code = EditText(this).apply { hint = "Enter 6-digit pairing code"; inputType = 2 }
        val pair = Button(this).apply { text = "Pair with dashboard" }
        val access = Button(this).apply { text = "Enable Notification Access" }
        val status = TextView(this).apply { text = if (prefs.contains("deviceToken")) "Device paired" else "Not paired yet" }
        layout.addView(heading); layout.addView(code); layout.addView(pair); layout.addView(access); layout.addView(status)
        setContentView(layout)
        pair.setOnClickListener {
            val value = code.text.toString().trim()
            if (value.length != 6) { Toast.makeText(this, "Enter the 6-digit code", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            thread {
                try {
                    val conn = (URL(ApiConfig.BASE_URL + "api/pair/claim").openConnection() as HttpURLConnection)
                    conn.requestMethod = "POST"; conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.connectTimeout = 10000; conn.readTimeout = 10000
                    conn.outputStream.use { it.write(JSONObject().put("code", value).toString().toByteArray()) }
                    val body = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream).bufferedReader().readText()
                    if (conn.responseCode in 200..299) {
                        val token = JSONObject(body).getString("deviceToken")
                        prefs.edit().putString("deviceToken", token).apply()
                        runOnUiThread { status.text = "Paired successfully"; Toast.makeText(this, "Phone paired", Toast.LENGTH_LONG).show() }
                    } else runOnUiThread { Toast.makeText(this, "Pairing failed: $body", Toast.LENGTH_LONG).show() }
                    conn.disconnect()
                } catch (e: Exception) { runOnUiThread { Toast.makeText(this, "Connection error: ${e.message}", Toast.LENGTH_LONG).show() } }
            }
        }
        access.setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }
}