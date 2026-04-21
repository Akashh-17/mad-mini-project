package com.example.smart_internship.ui.student

import android.content.Context

object LocalResumeStore {
    private const val PREFS = "student_resume_local"

    private fun keyUri(uid: String) = "resume_uri_$uid"
    private fun keyName(uid: String) = "resume_name_$uid"

    fun save(context: Context, uid: String, uri: String, fileName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(keyUri(uid), uri)
            .putString(keyName(uid), fileName)
            .apply()
    }

    fun getUri(context: Context, uid: String): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(keyUri(uid), null)
    }

    fun getFileName(context: Context, uid: String): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(keyName(uid), null)
    }
}

