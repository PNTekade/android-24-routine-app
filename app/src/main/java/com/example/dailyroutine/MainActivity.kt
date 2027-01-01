package com.example.dailyroutine

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val driveSync = DriveSyncManager()
    private var accessToken: String? = null

    private val driveScope = Scope("https://www.googleapis.com/auth/drive.appdata")

    private val authLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val authResult = Identity.getAuthorizationClient(this)
                .getAuthorizationResultFromIntent(result.data)
            accessToken = authResult.accessToken
            syncFromDriveToWebView()
        } else {
            notifySyncStatus("Local Only")
            Toast.makeText(this, "Google Drive sign-in canceled", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    authorizeGoogleDrive()
                }
            }
            addJavascriptInterface(DriveJsBridge(), "AndroidDriveBridge")
            loadUrl("file:///android_asset/daily_routine_24h_schedule.html")
        }

        setContentView(webView)
    }

    private fun authorizeGoogleDrive() {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(driveScope))
            .build()

        Identity.getAuthorizationClient(this)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    result.pendingIntent?.let { pendingIntent ->
                        authLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                    }
                } else {
                    accessToken = result.accessToken
                    syncFromDriveToWebView()
                }
            }
            .addOnFailureListener {
                notifySyncStatus("Local Only")
            }
    }

    private fun syncFromDriveToWebView() {
        val token = accessToken ?: return
        lifecycleScope.launch {
            val json = driveSync.loadScheduleJson(token)
            if (json != null) {
                val escaped = JSONObject.quote(json)
                webView.evaluateJavascript(
                    "window.onDriveDataLoaded && window.onDriveDataLoaded($escaped);",
                    null
                )
            } else {
                notifySyncStatus("Drive Ready")
            }
        }
    }

    private fun notifySyncStatus(status: String) {
        val escaped = JSONObject.quote(status)
        runOnUiThread {
            webView.evaluateJavascript(
                "window.onDriveSyncStatus && window.onDriveSyncStatus($escaped);",
                null
            )
        }
    }

    inner class DriveJsBridge {
        @JavascriptInterface
        fun saveToDrive(jsonState: String) {
            val token = accessToken ?: run {
                notifySyncStatus("Saved Locally")
                return
            }
            lifecycleScope.launch {
                val ok = driveSync.saveScheduleJson(token, jsonState)
                notifySyncStatus(if (ok) "Drive Synced" else "Drive Sync Failed")
            }
        }

        @JavascriptInterface
        fun requestSync() {
            runOnUiThread { authorizeGoogleDrive() }
        }
    }
}
