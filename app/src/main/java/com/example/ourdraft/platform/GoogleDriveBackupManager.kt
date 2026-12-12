package com.example.ourdraft.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengelola backup opsional ke Google Drive (appDataFolder).
 * Login bersifat opsional: user tetap dapat menggunakan o'Noter secara lokal tanpa login.
 */
object GoogleDriveBackupManager {

    private const val BACKUP_FILE_NAME = "onoter_backup.json"

    suspend fun uploadBackup(accessToken: String, backupJson: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existingId = findBackupFileId(accessToken)
                val boundary = "onoter_drive_boundary"
                val metadata = if (existingId != null) {
                    """{"name":"$BACKUP_FILE_NAME"}"""
                } else {
                    """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"]}"""
                }

                val endpoint = if (existingId != null) {
                    "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=multipart"
                } else {
                    "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
                }

                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = if (existingId != null) "PATCH" else "POST"
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write("--$boundary\r\n")
                    writer.write("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    writer.write("$metadata\r\n")
                    writer.write("--$boundary\r\n")
                    writer.write("Content-Type: application/json\r\n\r\n")
                    writer.write("$backupJson\r\n")
                    writer.write("--$boundary--")
                }

                if (conn.responseCode !in 200..299) {
                    error("Google Drive upload failed: HTTP ${conn.responseCode}")
                }
            }
        }

    private fun findBackupFileId(accessToken: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'$BACKUP_FILE_NAME'&fields=files(id)"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        if (conn.responseCode !in 200..299) return null
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val match = Regex(""""id"\s*:\s*"([^"]+)"""").find(body)
        return match?.groupValues?.get(1)
    }
}
