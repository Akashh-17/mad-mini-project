package com.example.smart_internship.data.storage

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.smart_internship.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

class SupabaseStorageService(
    private val client: OkHttpClient = OkHttpClient()
) {
    data class UploadResult(
        val resumeName: String,
        val resumePath: String,
        val resumeUrl: String
    )

    suspend fun uploadResumePdf(
        contentResolver: ContentResolver,
        uid: String,
        fileUri: Uri
    ): UploadResult = withContext(Dispatchers.IO) {
        val originalName = readFileName(contentResolver, fileUri) ?: "resume.pdf"
        val safeName = sanitizeFileName(originalName)
        val remotePath = "${SupabaseConfig.RESUME_FOLDER}/$uid/${System.currentTimeMillis()}_$safeName"
        val uploadUrl = "${BuildConfig.SUPABASE_URL}/storage/v1/object/${SupabaseConfig.RESUME_BUCKET}/$remotePath"

        val bytes = contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
            ?: error("Unable to read selected file")

        val request = Request.Builder()
            .url(uploadUrl)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${BuildConfig.SUPABASE_PUBLISHABLE_KEY}")
            .addHeader("x-upsert", "true")
            .post(bytes.toRequestBody("application/pdf".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val body = response.body?.string().orEmpty()
                error("Supabase upload failed (${response.code}): $body")
            }
        }

        val publicUrl = "${BuildConfig.SUPABASE_URL}/storage/v1/object/public/${SupabaseConfig.RESUME_BUCKET}/$remotePath"

        UploadResult(
            resumeName = originalName,
            resumePath = remotePath,
            resumeUrl = publicUrl
        )
    }

    private fun readFileName(contentResolver: ContentResolver, uri: Uri): String? {
        return contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    private fun sanitizeFileName(fileName: String): String {
        val normalized = fileName.trim().replace(" ", "_")
        val safe = normalized.replace(Regex("[^A-Za-z0-9._-]"), "")
        val hasPdf = safe.lowercase(Locale.ROOT).endsWith(".pdf")
        return if (hasPdf) safe else "$safe.pdf"
    }
}




