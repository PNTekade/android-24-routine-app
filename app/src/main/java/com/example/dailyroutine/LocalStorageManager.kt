package com.example.dailyroutine

import android.content.Context
import java.io.File

class LocalStorageManager(private val context: Context) {
    private val dataFile: File
        get() = File(context.filesDir, "daily_routine_state.json")

    fun save(jsonData: String): Boolean {
        return try {
            dataFile.writeText(jsonData, Charsets.UTF_8)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun load(): String {
        return try {
            if (dataFile.exists()) dataFile.readText(Charsets.UTF_8) else "{}"
        } catch (e: Exception) {
            e.printStackTrace()
            "{}"
        }
    }
}
