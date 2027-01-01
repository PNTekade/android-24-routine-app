package com.example.dailyroutine

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var localStorage: LocalStorageManager
    private var pendingBackupJson: String = "{}"

    // Request legacy external storage access on Android 9 and below
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Storage Access Framework handles Android 10+ natively */ }

    // Native Android Storage Access Framework: Save backup directly to Google Drive or Device Storage
    private val createBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingBackupJson.toByteArray(Charsets.UTF_8))
                }
                notifyStatus("Backup Saved")
                Toast.makeText(this, "Backup saved successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                notifyStatus("Backup Failed")
                Toast.makeText(this, "Failed to save backup: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Native Android Storage Access Framework: Restore backup from Google Drive or Device Storage
    private val openBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val restoredJson = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!restoredJson.isNullOrBlank()) {
                    localStorage.save(restoredJson)
                    val escaped = JSONObject.quote(restoredJson)
                    webView.evaluateJavascript(
                        "window.onBackupRestored && window.onBackupRestored($escaped);",
                        null
                    )
                    Toast.makeText(this, "Schedule restored!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                notifyStatus("Restore Failed")
                Toast.makeText(this, "Failed to restore backup: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        localStorage = LocalStorageManager(this)
        requestLegacyStoragePermissionIfNeeded()

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            webViewClient = WebViewClient()
            addJavascriptInterface(StorageJsBridge(), "AndroidStorageBridge")
            loadUrl("file:///android_asset/daily_routine_24h_schedule.html")
        }

        // Prevent status bar overlap
        ViewCompat.setOnApplyWindowInsetsListener(webView) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        setContentView(webView)
    }

    private fun requestLegacyStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val needed = arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ).filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (needed.isNotEmpty()) {
                permissionLauncher.launch(needed.toTypedArray())
            }
        }
    }

    private fun notifyStatus(status: String) {
        val escaped = JSONObject.quote(status)
        runOnUiThread {
            webView.evaluateJavascript(
                "window.onStorageStatus && window.onStorageStatus($escaped);",
                null
            )
        }
    }

    inner class StorageJsBridge {
        @JavascriptInterface
        fun saveLocalData(jsonState: String): Boolean {
            return localStorage.save(jsonState)
        }

        @JavascriptInterface
        fun loadLocalData(): String {
            return localStorage.load()
        }

        @JavascriptInterface
        fun exportBackup(jsonState: String) {
            pendingBackupJson = jsonState
            runOnUiThread {
                createBackupLauncher.launch("daily_routine_backup.json")
            }
        }

        @JavascriptInterface
        fun importBackup() {
            runOnUiThread {
                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        }
    }
}
