package com.rishi.habits.admin

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import com.rishi.habits.AdminHook

// Debug only. Runs before Application.onCreate, so the hook is set before any clock read.
class AdminInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val prefs = context!!.getSharedPreferences("admin", Context.MODE_PRIVATE)
        AdminHook.tools = DebugAdminTools(prefs)
        return true
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0
}
