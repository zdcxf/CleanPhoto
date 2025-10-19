package com.cleanphoto.mediastore

import android.content.Context
import android.net.Uri

class DefaultExistsChecker(private val context: Context) : DeleteRequestManager.ExistsChecker {
    override fun exists(uri: Uri): Boolean {
        return context.contentResolver.itemExists(uri)
    }
}
