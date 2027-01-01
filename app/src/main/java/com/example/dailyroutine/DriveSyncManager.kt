package com.example.dailyroutine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder

class DriveSyncManager {
    private val client = OkHttpClient()
    private val fileName = "daily_routine_state.json"

    suspend fun loadScheduleJson(accessToken: String): String? = withContext(Dispatchers.IO) {
        val fileId = findFileId(accessToken) ?: return@withContext null
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        }
    }

    suspend fun saveScheduleJson(accessToken: String, jsonContent: String): Boolean = withContext(Dispatchers.IO) {
        val existingFileId = findFileId(accessToken)
        if (existingFileId != null) {
            updateFile(accessToken, existingFileId, jsonContent)
        } else {
            createFile(accessToken, jsonContent)
        }
    }

    private fun findFileId(accessToken: String): String? {
        val query = "name='$fileName' and trashed=false"
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=${
            URLEncoder.encode(query, "UTF-8")
        }&fields=files(id,name)"

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val files = JSONObject(body).optJSONArray("files") ?: return null
            return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
        }
    }

    private fun createFile(accessToken: String, jsonContent: String): Boolean {
        val boundary = "routine_sync_boundary"
        val metadata = """{"name":"$fileName","parents":["appDataFolder"]}"""
        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append("$metadata\r\n")
            append("--$boundary\r\n")
            append("Content-Type: application/json\r\n\r\n")
            append("$jsonContent\r\n")
            append("--$boundary--")
        }

        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
            .build()

        return client.newCall(request).execute().use { it.isSuccessful }
    }

    private fun updateFile(accessToken: String, fileId: String, jsonContent: String): Boolean {
        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media")
            .header("Authorization", "Bearer $accessToken")
            .patch(jsonContent.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        return client.newCall(request).execute().use { it.isSuccessful }
    }
}
