package com.example.ourdraft.platform

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengelola login Google opsional & backup/restore ke Google Drive (appDataFolder).
 * Login bersifat opsional: user tetap dapat menggunakan o'Noter secara lokal tanpa login.
 */
object GoogleDriveBackupManager {

    private const val BACKUP_FILE_NAME = "onoter_backup.json"
    private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    @Suppress("DEPRECATION")
    fun createSignInClient(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    @Suppress("DEPRECATION")
    fun getSignedInEmail(context: Context): String? =
        GoogleSignIn.getLastSignedInAccount(context)?.email

    @Suppress("DEPRECATION")
    fun getSignedInAccount(context: Context): Account? =
        GoogleSignIn.getLastSignedInAccount(context)?.account

    suspend fun fetchAccessToken(context: Context, account: Account): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                GoogleAuthUtil.getToken(context, account, "oauth2:$DRIVE_APPDATA_SCOPE")
            }
        }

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
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("HTTP ${conn.responseCode} $errText")
                }
            }
        }

    suspend fun downloadBackup(accessToken: String): Result<String?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileId = findBackupFileId(accessToken) ?: return@runCatching null
                val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                if (conn.responseCode !in 200..299) {
                    error("HTTP ${conn.responseCode}")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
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
